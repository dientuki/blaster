package com.dientuki.blaster

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

// Spec 002, REQ-61
// Spec 008, REQ-1 REQ-3 REQ-4 REQ-5
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(songs: List<Song>, onAdded: () -> Unit = {}, onDismiss: () -> Unit) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val playlists by app.playlists.all.collectAsState()
    var ticked by remember { mutableStateOf(emptySet<Long>()) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun send(newName: String?) {
        if (sending) return
        sending = true
        scope.launch {
            val saved = app.playlists.send(songs, ticked.toList(), newName).await()
            onDismiss()
            // Spec 046, REQ-9
            if (saved) onAdded()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            Option(R.drawable.ic_add, stringResource(R.string.playlist_new)) { creating = true }
            LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                items(playlists.orEmpty(), key = { it.id }) { playlist ->
                    val there = allIn(songs, playlist.paths)
                    PlaylistChoice(
                        playlist = playlist,
                        checked = there || playlist.id in ticked,
                        there = there,
                        onChange = { ticked = if (it) ticked + playlist.id else ticked - playlist.id },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(onClick = { send(newName = null) }, enabled = ticked.isNotEmpty() && !sending) {
                    Text(stringResource(R.string.playlist_add))
                }
            }
        }
    }

    if (creating) {
        NewPlaylistDialog(
            onCreate = {
                creating = false
                send(it)
            },
            onDismiss = { creating = false },
        )
    }
}

@Composable
private fun PlaylistChoice(playlist: Playlist, checked: Boolean, there: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, enabled = !there, role = Role.Checkbox, onValueChange = onChange)
            .heightIn(min = 56.dp)
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null, enabled = !there)
        val count = playlist.paths.size
        TwoLines(
            title = playlist.name,
            subtitle = if (there) {
                stringResource(R.string.playlist_already_there)
            } else {
                pluralStringResource(R.plurals.song_count, count, count)
            },
            modifier = Modifier.greyedWhen(there),
        )
    }
}

// Spec 008, REQ-1 REQ-2
@Composable
fun NewPlaylistDialog(
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
    title: String = stringResource(R.string.playlist_new),
) {
    NameDialog(
        title = title,
        confirm = stringResource(R.string.playlist_create),
        onConfirm = onCreate,
        onDismiss = onDismiss,
    )
}

// Spec 008, REQ-2 REQ-16
@Composable
fun RenamePlaylistDialog(ref: PlaylistRef, name: String, onRename: (String) -> Unit, onDismiss: () -> Unit) {
    NameDialog(
        title = stringResource(R.string.playlist_rename_title),
        confirm = stringResource(R.string.playlist_rename),
        onConfirm = onRename,
        onDismiss = onDismiss,
        renamed = ref,
        written = name,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NameDialog(
    title: String,
    confirm: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    renamed: PlaylistRef? = null,
    written: String = "",
) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val playlists by app.playlists.all.collectAsState()
    val smart by app.smartPlaylists.all.collectAsState()
    var name by rememberSaveable { mutableStateOf(written) }
    // Spec 042, REQ-1
    val others = playlists.orEmpty().filterNot { renamed == PlaylistRef(PlaylistKind.Manual, it.id) }.map { it.name } +
        smart.orEmpty().filterNot { renamed == PlaylistRef(PlaylistKind.Smart, it.id) }.map { it.name }
    val check = checkName(name, others, stringResource(R.string.playlist_favorites))
    val taken = check == NameCheck.Taken

    val field: @Composable (Modifier) -> Unit = { modifier ->
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = modifier,
            label = { Text(stringResource(R.string.playlist_name)) },
            singleLine = true,
            isError = taken,
            supportingText = if (taken) {
                { Text(stringResource(R.string.playlist_name_taken)) }
            } else {
                null
            },
        )
    }
    val accept: @Composable () -> Unit = {
        TextButton(onClick = { onConfirm(name) }, enabled = check == NameCheck.Fine) {
            Text(confirm)
        }
    }
    val cancel: @Composable () -> Unit = {
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.playlist_cancel)) }
    }

    // Spec 008, T019
    if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) {
        BasicAlertDialog(onDismissRequest = onDismiss) {
            Surface(
                shape = AlertDialogDefaults.shape,
                color = AlertDialogDefaults.containerColor,
                tonalElevation = AlertDialogDefaults.TonalElevation,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    field(Modifier.weight(1f))
                    cancel()
                    accept()
                }
            }
        }
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(title) },
            text = { field(Modifier) },
            confirmButton = accept,
            dismissButton = cancel,
        )
    }
}
