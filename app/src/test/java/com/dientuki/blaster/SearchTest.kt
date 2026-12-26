/*
 * Defends against music that is on the phone and is not found, with no error anywhere: a name with an
 * accent, punctuation or only symbols that no typed text reaches, a text that matches everything, and
 * results that lose the order of the list they come from.
 */
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class SearchTest {
    private fun found(typed: String, vararg names: String): List<String> =
        names.toList().matching(queryOf(typed), { it }, ::searchable)

    @Test
    fun nothingIsSearchedBeforeTwoCharacters() {
        listOf("", " ", "u", " u ", "u.", "a !!", "!").forEach { assertNull(it, queryOf(it)) }
        assertEquals(listOf("U2"), found("u2", "U2", "Muse"))
    }

    @Test
    fun caseAndAccentsDoNotMatter() {
        assertEquals(listOf("Árbol"), found("arbol", "Árbol", "Arco"))
        assertEquals(listOf("arbol"), found("ÁRBOL", "arbol", "Arco"))
    }

    @Test
    fun spacesAndPunctuationDoNotMatter() {
        listOf("acdc", "ac dc", "ac/dc").forEach { assertEquals(it, listOf("AC/DC"), found(it, "AC/DC", "Accept")) }
        assertEquals(listOf("Don't"), found("dont", "Don't", "Done"))
    }

    @Test
    fun theMiddleOfAWordIsFound() {
        assertEquals(listOf("Enter Sandman"), found("man", "Enter Sandman", "Enter"))
    }

    @Test
    fun allTheWordsAreNeededInAnyOrder() {
        assertEquals(listOf("Enter Sandman"), found("sand ent", "Enter Sandman", "Enter Night"))
        assertEquals(listOf("Rock On"), found("rock -", "Rock On", "Roll"))
    }

    @Test
    fun textWithOnlySymbolsIsLookedForAsWritten() {
        assertEquals(listOf("!!!"), found("!!!", "!!!", "Wham!"))
        listOf("%%", "\"\"", "**").forEach { assertEquals(it, emptyList<String>(), found(it, "Muse", "AC/DC", "Wham!")) }
    }

    @Test
    fun otherScriptsAndWideLettersAreFound() {
        assertEquals(listOf("宇多田ヒカル"), found("ヒカル", "宇多田ヒカル", "椎名林檎"))
        assertEquals(listOf("ＡＢＣ"), found("abc", "ＡＢＣ", "DEF"))
    }

    @Test
    fun whatIsFoundKeepsItsOrderAndNoQueryKeepsTheList() {
        val names = listOf("Zeta rock", "Alpha rock", "Pop", "Mid rock")
        assertEquals(listOf("Zeta rock", "Alpha rock", "Mid rock"), names.matching(queryOf("rock"), { it }, ::searchable))
        assertSame(names, names.matching(null, { it }, ::searchable))
    }

    @Test
    fun aHeadingWithNothingFoundGoesAway() {
        val sections: Sections<String> = listOf("A" to listOf("Abba", "Air"), "M" to listOf("Muse"))
        assertEquals(listOf("A" to listOf("Abba")), sections.entriesMatching(queryOf("bb"), { it }, ::searchable))
    }
}
