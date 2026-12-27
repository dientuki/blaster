// Defends against a text that closes the app, or shows in English, only when the phone is in Spanish.
package com.dientuki.blaster

import android.app.Application
import android.content.res.Configuration
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.w3c.dom.Element

private val PLACEHOLDER = Regex("%(\\d+\\$)?[-,0-9]*[sd]")

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class TranslationTest {
    private val app get() = RuntimeEnvironment.getApplication()

    @Test
    fun `every text that is translated is in both languages`() {
        val english = texts("values")
        val spanish = texts("values-es")

        assertEquals(english.keys, spanish.keys)
    }

    @Test
    fun `every text has the same placeholders in both languages, each form of a plural included`() {
        val english = texts("values")

        texts("values-es").forEach { (name, forms) ->
            val expected = placeholders(english.getValue(name).last())
            forms.forEach { assertEquals(name, expected, placeholders(it)) }
        }
    }

    // Spec 030, AC-8
    @Test
    fun `counts one and two songs in Spanish of Argentina`() {
        assertEquals(listOf("1 canción", "2 canciones"), listOf(1, 2).map(::songsInArgentina))
    }

    // Spec 030, REQ-6 AC-8
    @Test
    fun `counts a million songs in Spanish of Argentina`() {
        assertEquals("1.000.000 de canciones", songsInArgentina(1_000_000))
    }

    private fun songsInArgentina(count: Int): String =
        inLanguage("es-AR").resources.getQuantityString(R.plurals.song_count, count, count)

    // Spec 030, NFR-2
    @Test
    fun `knows the unknown and the various artists in every language`() {
        assertEquals(
            setOf("Unknown artist", "Artista desconocido"),
            app.inEveryLanguage(R.string.unknown_artist),
        )
        assertEquals(
            setOf("Various artists", "Varios artistas"),
            app.inEveryLanguage(R.string.various_artists),
        )
    }

    private fun inLanguage(tag: String) = app.createConfigurationContext(
        Configuration(app.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) },
    )

    private fun placeholders(text: String): List<String> = PLACEHOLDER.findAll(text).map { it.value }.sorted().toList()

    private fun texts(folder: String): Map<String, List<String>> {
        val file = File("src/main/res/$folder/strings.xml")
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement.childNodes
        return (0 until nodes.length)
            .mapNotNull { nodes.item(it) as? Element }
            .filter { it.getAttribute("translatable") != "false" }
            .associate { element ->
                val items = element.getElementsByTagName("item")
                val forms = if (items.length == 0) {
                    listOf(element.textContent)
                } else {
                    (0 until items.length).map { items.item(it).textContent }
                }
                element.getAttribute("name") to forms
            }
    }
}
