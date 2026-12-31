package com.dientuki.blaster

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch

@Composable
private fun SettingsPage(title: Int, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(title), onBack)
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            content = content,
        )
    }
}

@Composable
private fun Note(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(vertical = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private enum class ChoicePage(val title: Int) { Home(R.string.nav_home), Library(R.string.nav_library) }

// Spec 002, REQ-20
// Spec 023, REQ-1 REQ-2 REQ-3
// Spec 049, REQ-2 REQ-3 REQ-4 REQ-7
@Composable
fun HomeSettingsScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val sections by app.homeChoice.current.collectAsStateWithLifecycle()
    val tabs by app.libraryChoice.current.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf(ChoicePage.Home) }

    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.settings_home_library), onBack)
        Tabs(ChoicePage.entries, page, title = ChoicePage::title) { page = it }
        key(page) {
            when (page) {
                ChoicePage.Home -> sections?.let {
                    ShownList(it, app.homeChoice::change, HomeSection::title, HomeSection::text, R.string.home_drag_hint)
                }
                ChoicePage.Library -> tabs?.let {
                    ShownList(it, app.libraryChoice::change, Tab::title, { null }, R.string.library_drag_hint)
                }
            }
        }
    }
}

@Composable
private fun <T : Enum<T>> ShownList(
    choice: ShownOrder<T>,
    change: ((ShownOrder<T>) -> ShownOrder<T>) -> Unit,
    titleOf: (T) -> Int,
    textOf: (T) -> Int?,
    hint: Int,
) {
    var order by remember(choice.order) { mutableStateOf(choice.order.map { it.name }) }
    val list = rememberLazyListState()
    val reorder = rememberReorder(
        list = list,
        indexOf = { order.indexOf(it) },
        onMove = { key, to -> if (to in order.indices) order = moved(order, key, to) },
        onDrop = {
            val dropped = order
            change { it.ordered(dropped) }
        },
    )

    LazyColumn(state = list, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
        items(order, key = { it }) { name ->
            val entry = choice.entries.first { it.name == name }
            val title = stringResource(titleOf(entry))
            Row(
                modifier = reorderable(reorder, name)
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .background(MaterialTheme.colorScheme.background),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.size(40.dp).reorderHandle(reorder, name), contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(R.drawable.ic_drag),
                        contentDescription = stringResource(R.string.playlist_move_song, title),
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.bodyLarge)
                    // Spec 042, REQ-26
                    textOf(entry)?.let {
                        Text(
                            stringResource(it),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = entry !in choice.off,
                    onCheckedChange = { on -> change { it.turned(entry, on) } },
                    enabled = choice.canTurnOff(entry),
                )
            }
        }
        item(key = "hint") { Note(stringResource(hint)) }
    }
}

// Spec 002, REQ-33
@Composable
fun LockSettingsScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val chosen by app.lockStyle.current.collectAsState()
    val nowPlaying by app.nowPlaying.collectAsState()
    // Spec 031, REQ-2 REQ-3
    val context = LocalContext.current
    var blocked by remember { mutableStateOf(lacksNotifications(context)) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        blocked = lacksNotifications(context)
    }
    LifecycleResumeEffect(Unit) {
        blocked = lacksNotifications(context)
        onPauseOrDispose {}
    }

    SettingsPage(R.string.settings_lock_screen, onBack) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf(LockStyle.System, LockStyle.Blaster).forEach { style ->
                val selected = style == chosen
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .selectable(selected, role = Role.RadioButton) {
                            app.lockStyle.choose(style)
                            if (style == LockStyle.Blaster && lacksNotifications(context)) {
                                ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val frame = Modifier
                        .width(160.dp)
                        .aspectRatio(390f / 844f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(
                            2.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(18.dp),
                        )
                    if (style == LockStyle.Blaster) {
                        BlasterPreview(nowPlaying?.song, frame)
                    } else {
                        SystemPreview(nowPlaying?.song, frame)
                    }
                    Text(stringResource(style.label), style = MaterialTheme.typography.bodyLarge)
                    RadioButton(selected = selected, onClick = null)
                }
            }
        }
        if (chosen == LockStyle.Blaster && blocked) {
            BlockedNotice(stringResource(R.string.lock_blocked)) {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            }
        }
    }
}

@Composable
private fun BlockedNotice(text: String, onOpen: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onOpen) {
            Text(stringResource(R.string.lock_open_settings))
        }
    }
}

// Spec 002, REQ-93
// Spec 050, REQ-1 REQ-3 REQ-4 NFR-4
@Composable
fun MuteSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val mute = (context.applicationContext as BlasterApplication).mute
    val chosen by mute.current.collectAsState()
    val access by mute.access.collectAsState()
    LifecycleResumeEffect(Unit) {
        mute.look()
        onPauseOrDispose {}
    }

    SettingsPage(R.string.settings_mute, onBack) {
        val on = chosen ?: return@SettingsPage
        SwitchRow(
            title = stringResource(R.string.mute_use),
            subtitle = stringResource(R.string.mute_use_text),
            checked = on,
        ) { turned ->
            mute.choose(turned)
            if (turned && !access) openPolicyAccess(context)
        }
        Note(stringResource(R.string.mute_text))
        when {
            access -> Unit
            on -> BlockedNotice(stringResource(R.string.mute_blocked)) { openPolicyAccess(context) }
            else -> Note(stringResource(R.string.mute_ask))
        }
    }
}

private fun openPolicyAccess(context: Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
    } catch (error: ActivityNotFoundException) {
        Log.w(PLAYBACK_LOG, "Mute: no screen for the access", error)
    }
}

// Spec 002, REQ-20 NFR-5
@Composable
private fun BlasterPreview(song: Song?, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(modifier.background(lockBackground())) {
        Ambilight(song?.cover)
        Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 30.dp)) {
            AsyncImage(
                model = song?.cover,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)),
                fallback = painterResource(R.drawable.cover_missing),
                contentScale = ContentScale.Crop,
            )
            Text(song?.title.orEmpty(), Modifier.padding(top = 8.dp), colors.onBackground, fontSize = 11.sp, maxLines = 1)
            Spacer(Modifier.weight(1f))
            Box(Modifier.fillMaxWidth().height(2.dp).background(colors.secondary))
            Controls(colors.onBackground)
        }
    }
}

@Composable
private fun SystemPreview(song: Song?, modifier: Modifier) {
    Column(
        modifier = modifier.background(Color(0xFF2B3346)).padding(horizontal = 10.dp, vertical = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.preview_time), color = Color(0xFFE2E6EE), fontSize = 38.sp)
        Spacer(Modifier.weight(1f))
        Column(Modifier.fillMaxWidth().background(Color(0xFF12161D), RoundedCornerShape(14.dp)).padding(10.dp)) {
            Text(song?.title.orEmpty(), color = Color(0xFFE2E6EE), fontSize = 11.sp, maxLines = 1)
            Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(2.dp).background(Color(0xFFE53935)))
            Controls(Color(0xFFE2E6EE))
        }
    }
}

@Composable
private fun Controls(tint: Color) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        listOf(R.drawable.ic_previous, R.drawable.ic_pause, R.drawable.ic_next).forEach {
            Icon(painterResource(it), contentDescription = null, Modifier.size(16.dp), tint)
        }
    }
}

// Spec 002, REQ-20
@Composable
fun ErrorsScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val unread by remember { app.libraryDao.unreadableFiles() }.collectAsStateWithLifecycle(emptyList())
    // Spec 023, REQ-6
    val connected = connectedFolders(app)
    val files = unread.filter { it.folder in connected }

    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.settings_errors), onBack)
        LazyColumn(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
            items(files, key = { it.folder + it.path }) { file ->
                val path = file.path.substringAfter(':')
                ListRow(path.substringAfterLast('/'), path.substringBeforeLast('/', ""), subtitleLines = 2) {
                    Icon(
                        painterResource(R.drawable.ic_error),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

// Spec 002, REQ-20
@Composable
fun ExportScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val favorites by app.favorites.paths.collectAsState()
    val playlists by app.playlists.all.collectAsState()
    val library by app.library.collectAsState()
    val smart by app.smartPlaylists.all.collectAsState()
    val songs = favorites.orEmpty().size
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var making by remember { mutableStateOf(false) }
    val anything = songs > 0 || playlists.orEmpty().isNotEmpty() || smart.orEmpty().isNotEmpty()

    // Spec 035, REQ-1 REQ-2 REQ-3 NFR-4
    val importing by app.copyImport.running.collectAsState()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) app.copyImport.start { app.contentResolver.openInputStream(uri) }
    }

    SettingsPage(R.string.settings_backup, onBack) {
        Note(stringResource(R.string.export_text))
        Count(stringResource(R.string.playlist_favorites), pluralStringResource(R.plurals.song_count, songs, songs))
        Count(stringResource(R.string.nav_playlists), (playlists.orEmpty().size + smart.orEmpty().size).toString())
        // Spec 024, REQ-6
        Button(
            onClick = {
                val saved = favorites ?: return@Button
                val lists = playlists ?: return@Button
                val known = library ?: return@Button
                val rules = smart ?: return@Button
                making = true
                scope.launch {
                    if (!shareCopy(context, saved, lists, known, rules)) app.notices.send(Notice.ExportFailed)
                    making = false
                }
            },
            enabled = anything && favorites != null && playlists != null && smart != null && library != null && !making,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp).height(48.dp),
        ) {
            Text(stringResource(R.string.settings_export))
        }
        Note(stringResource(R.string.import_text))
        Button(
            onClick = { pick.launch(arrayOf("*/*")) },
            enabled = favorites != null && playlists != null && library != null && !importing,
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Text(stringResource(R.string.settings_import))
        }
    }
}

// Spec 002, REQ-20
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val library = LocalLibrary.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }

    SettingsPage(R.string.settings_about, onBack) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AppIcon(96.dp)
            Text(stringResource(R.string.app_name), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Note(stringResource(R.string.about_version, version))
        }
        Heading(R.string.about_your_library)
        Count(stringResource(R.string.about_songs), "%,d".format(library.tracks.size))
        Count(stringResource(R.string.tab_albums), "%,d".format(library.albums.size))
        Count(stringResource(R.string.tab_artists), "%,d".format(library.artists.size))
        Count(stringResource(R.string.tab_genres), "%,d".format(library.genres.size))
        Heading(R.string.about_app)
        Count(stringResource(R.string.about_plays), stringResource(R.string.about_formats))
        Count(stringResource(R.string.about_license), stringResource(R.string.about_license_name))
        Count(stringResource(R.string.about_source), stringResource(R.string.about_source_url))
    }
}

@Composable
private fun Heading(title: Int) {
    Text(
        text = stringResource(title),
        modifier = Modifier.padding(top = 10.dp),
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.secondary,
    )
}

@Composable
private fun Count(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
