package com.dientuki.blaster

import android.os.SystemClock
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.io.Serializable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val NEW = "new"
private const val EDIT = "edit"
private const val GENRE = "genre"
private const val ARTIST = "artist"
private const val DECADE = "decade"
private const val EXAMPLE = "example"

// Spec 042, REQ-17
object RulesFor {
    const val new = NEW
    fun edit(id: Long) = "$EDIT:$id"
    fun genre(name: String) = "$GENRE:$name"
    fun artist(name: String) = "$ARTIST:$name"
    // Spec 047, REQ-14
    fun decade(key: String) = "$DECADE:$key"
    fun example(example: SmartExample) = "$EXAMPLE:${example.name}"
}

private data class Draft(val name: String, val spec: SmartSpec) : Serializable

private sealed interface Open {
    data object Things : Open
    data object Order : Open
    data object Songs : Open
}

private class Counted(val songs: List<Song>?)

// Spec 002, REQ-82
// Spec 042, REQ-1 REQ-7 NFR-1
@Composable
fun SmartRulesScreen(argument: String, onBack: () -> Unit, onSaved: (Long) -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as BlasterApplication
    val resources = LocalResources.current
    val smart by app.smartPlaylists.all.collectAsState()
    val manual by app.playlists.all.collectAsState()
    val kind = argument.substringBefore(':')
    val rest = argument.substringAfter(':', "")
    val editing = rest.toLongOrNull().takeIf { kind == EDIT }
    var opened by rememberSaveable { mutableStateOf<Draft?>(null) }
    var draft by rememberSaveable { mutableStateOf<Draft?>(null) }

    LaunchedEffect(smart) {
        if (opened != null) return@LaunchedEffect
        val start = when (kind) {
            EDIT -> {
                val all = smart ?: return@LaunchedEffect
                val saved = all.find { it.id == editing }
                if (saved == null) return@LaunchedEffect onBack()
                Draft(saved.name, saved.spec)
            }
            GENRE -> Draft(rest, SmartSpec(listOf(SmartRule(SmartThing.Genre, Comparison.AnyOf, names = listOf(rest)))))
            ARTIST -> Draft(rest, SmartSpec(listOf(SmartRule(SmartThing.Artist, Comparison.AnyOf, names = listOf(rest)))))
            DECADE -> Draft(decadeTitle(rest, resources), SmartSpec(decadeRules(rest)))
            EXAMPLE -> {
                val example = SmartExample.valueOf(rest)
                Draft(resources.getString(example.title), example.spec)
            }
            else -> Draft("", SmartSpec())
        }
        opened = start
        draft = start
    }

    val current = draft ?: return
    val changed = current != opened
    var asking by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf<Open?>(null) }
    var editedAt by rememberSaveable { mutableStateOf<Int?>(null) }
    var added by rememberSaveable { mutableStateOf<SmartThing?>(null) }
    val scope = rememberCoroutineScope()
    val leave = { if (changed) asking = true else onBack() }
    BackHandler(enabled = changed) { asking = true }

    val library = LocalLibrary.current
    val facts by remember { app.smartPlaylists.facts }.collectAsStateWithLifecycle(null)
    val counted by produceState<Counted?>(null, current.spec, facts) {
        val known = facts ?: return@produceState
        val spec = current.spec
        val started = SystemClock.elapsedRealtime()
        val songs = withContext(Dispatchers.Default) { songsMeeting(spec, known) }
        if (songs == null) app.smartPlaylists.heardNeeded()
        Log.i(PLAYBACK_LOG, "Smart rules: ${songs?.size} songs, ${SystemClock.elapsedRealtime() - started} ms")
        value = Counted(songs)
    }

    val others = manual.orEmpty().map { it.name } + smart.orEmpty().filterNot { it.id == editing }.map { it.name }
    val check = checkName(current.name, others, stringResource(R.string.playlist_favorites))
    val taken = check == NameCheck.Taken
    val spec = current.spec

    fun change(next: SmartSpec) {
        draft = current.copy(spec = next)
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(R.drawable.ic_close, stringResource(R.string.action_back), onClick = leave)
            Text(
                stringResource(if (editing == null) R.string.smart_new else R.string.smart_edit),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
            )
            Button(
                onClick = {
                    saving = true
                    scope.launch {
                        val id = app.smartPlaylists.save(editing, current.name, current.spec).await()
                        saving = false
                        if (id != null) onSaved(id)
                    }
                },
                enabled = !saving && check == NameCheck.Fine && spec.rules.isNotEmpty() && smart != null && manual != null,
            ) {
                Text(stringResource(R.string.smart_save))
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = current.name,
                onValueChange = { draft = current.copy(name = it) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.playlist_name)) },
                singleLine = true,
                isError = taken,
                supportingText = if (taken) {
                    { Text(stringResource(R.string.playlist_name_taken)) }
                } else {
                    null
                },
            )
            spec.rules.forEachIndexed { at, rule ->
                RuleCard(
                    rule,
                    onOpen = { editedAt = at },
                    onRemove = { change(spec.copy(rules = spec.rules.filterIndexed { place, _ -> place != at })) },
                )
            }
            if (spec.rules.isEmpty()) {
                EmptyText(R.string.smart_no_rules_text, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 20.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    .clickable { sheet = Open.Things },
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_add), null, Modifier.size(20.dp))
                Text(stringResource(R.string.smart_add_rule))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tile(R.string.smart_order, stringResource(spec.order.title), Modifier.weight(1f)) { sheet = Open.Order }
                Tile(
                    R.string.smart_limit,
                    if (spec.limit == 0) {
                        stringResource(R.string.smart_no_limit)
                    } else {
                        pluralStringResource(R.plurals.song_count, spec.limit, spec.limit)
                    },
                    Modifier.weight(1f),
                ) { sheet = Open.Order }
            }
        }
        CountBar(spec, counted) { sheet = Open.Songs }
    }

    when (sheet) {
        Open.Things -> ThingSheet(
            onChoose = {
                sheet = null
                added = it
            },
            onDismiss = { sheet = null },
        )
        Open.Order -> OrderSheet(
            spec.order,
            spec.limit,
            onChange = { order, limit -> change(spec.copy(order = order, limit = limit)) },
            onDismiss = { sheet = null },
        )
        Open.Songs -> SongsFound(counted?.songs.orEmpty()) { sheet = null }
        null -> {}
    }
    added?.let { thing ->
        RuleSheet(
            newRule(thing),
            library,
            app.unknownArtists,
            onDone = {
                added = null
                change(spec.copy(rules = spec.rules + it))
            },
            onDismiss = { added = null },
        )
    }
    editedAt?.let { at ->
        spec.rules.getOrNull(at)?.let { rule ->
            RuleSheet(
                rule,
                library,
                app.unknownArtists,
                onDone = { next ->
                    editedAt = null
                    change(spec.copy(rules = spec.rules.mapIndexed { place, old -> if (place == at) next else old }))
                },
                onDismiss = { editedAt = null },
            )
        }
    }

    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(stringResource(R.string.smart_discard_title)) },
            confirmButton = {
                TextButton(onClick = {
                    asking = false
                    onBack()
                }) { Text(stringResource(R.string.smart_discard)) }
            },
            dismissButton = {
                TextButton(onClick = { asking = false }) { Text(stringResource(R.string.smart_keep_editing)) }
            },
        )
    }
}

@Composable
private fun RuleCard(rule: SmartRule, onOpen: () -> Unit, onRemove: () -> Unit) {
    val resources = LocalResources.current
    val error = MaterialTheme.colorScheme.error
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onOpen)
                .heightIn(min = 60.dp)
                .padding(start = 14.dp, top = 9.dp, bottom = 9.dp),
        ) {
            Text(
                stringResource(rule.thing.title),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(remember(rule, resources, error) { ruleWords(rule, resources, error) }, style = MaterialTheme.typography.bodyLarge)
        }
        IconAction(R.drawable.ic_close, stringResource(R.string.smart_remove_rule), onClick = onRemove)
    }
}

@Composable
private fun Tile(label: Int, value: String, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(stringResource(label), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

// Spec 042, REQ-7
@Composable
private fun CountBar(spec: SmartSpec, counted: Counted?, onOpen: () -> Unit) {
    val songs = counted?.songs
    val found = if (spec.rules.isEmpty()) 0 else songs?.size ?: 0
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = found > 0, onClick = onOpen)
            .height(52.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val text = when {
            spec.rules.isEmpty() -> buildAnnotatedString { append(stringResource(R.string.smart_no_rules)) }
            songs == null -> buildAnnotatedString {}
            else -> {
                val whole = pluralStringResource(R.plurals.smart_count, songs.size, songs.size)
                val number = songs.size.toString()
                val at = whole.indexOf(number)
                val style = SpanStyle(fontSize = 20.sp, color = MaterialTheme.colorScheme.secondary)
                buildAnnotatedString {
                    append(whole)
                    if (at >= 0) addStyle(style, at, at + number.length)
                }
            }
        }
        Text(text, Modifier.weight(1f))
        if (found > 0) Icon(painterResource(R.drawable.ic_expand_more), null, Modifier.size(20.dp).rotate(-90f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SongsFound(songs: List<Song>, onDismiss: () -> Unit) {
    // Spec 046, REQ-1 REQ-4
    val app = LocalContext.current.applicationContext as BlasterApplication
    val notices = remember { SnackbarHostState() }
    UndoNotice(app, notices)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                pluralStringResource(R.plurals.song_count, songs.size, songs.size),
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
                style = MaterialTheme.typography.titleLarge,
            )
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f, fill = false),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 12.dp),
            ) {
                items(songs, key = { it.path }) { song ->
                    SwipeRow(
                        onFavorite = favoriteSwipe(song),
                        surface = MaterialTheme.colorScheme.surfaceContainer,
                    ) { actions ->
                        ListRow(
                            title = song.title,
                            subtitle = joinedArtists(song),
                            greyed = !song.available,
                            actions = actions,
                            trailing = {
                                FavoriteMark(song)
                                Duration(song.seconds)
                            },
                        ) {
                            Cover(song.cover, Modifier.size(48.dp), greyed = !song.available)
                        }
                    }
                }
            }
            SnackbarHost(notices)
        }
    }
}
