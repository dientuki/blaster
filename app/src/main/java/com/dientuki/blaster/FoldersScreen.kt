package com.dientuki.blaster

import android.net.Uri
import android.provider.DocumentsContract
import androidx.annotation.StringRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Spec 002, REQ-19 REQ-35 REQ-36 REQ-37 REQ-39
@Composable
fun FoldersScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val saved by app.libraryFolders.folders.collectAsStateWithLifecycle(initialValue = null)
    val counts = songCounts(app)

    val scope = rememberCoroutineScope()
    val notices = remember { SnackbarHostState() }
    var removing by remember { mutableStateOf<Folder?>(null) }
    val pickFolder = rememberFolderPicker(app, notices)

    Box(Modifier.fillMaxSize()) {
        FolderList(
            saved = saved,
            counts = counts,
            onBack = onBack,
            onAdd = { pickFolder(null) },
            onRestore = { pickFolder(documentOf(it.uri)) },
            onRemove = { removing = it },
        )
        SnackbarHost(notices, Modifier.align(Alignment.BottomCenter))
    }
    removing?.let { folder ->
        RemoveDialog(
            folder = folder,
            onConfirm = {
                removing = null
                scope.launch { withContext(NonCancellable) { app.libraryFolders.remove(folder) } }
            },
            onCancel = { removing = null },
        )
    }
}

// Spec 002, REQ-36 REQ-39
@Composable
fun rememberFolderPicker(app: BlasterApplication, notices: SnackbarHostState): (Uri?) -> Unit {
    val scope = rememberCoroutineScope()
    var refusal by remember { mutableStateOf<Refusal?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) scope.launch { refusal = withContext(NonCancellable) { app.libraryFolders.add(uri) } }
    }
    val notice = refusal?.let { refused ->
        stringResource(refused.message, refused.folder?.let { nameOf(it) }.orEmpty())
    }
    LaunchedEffect(notice) {
        if (notice != null) {
            notices.showSnackbar(notice)
            refusal = null
        }
    }
    return { picker.launch(it) }
}

// Spec 006, REQ-12
@Composable
private fun songCounts(app: BlasterApplication): Map<String, Int> {
    val saved by remember { app.libraryDao.songCounts() }.collectAsStateWithLifecycle(emptyList())
    val scanned by app.scanner.scanned.collectAsStateWithLifecycle()
    return scanned.associateWith { 0 } + saved.associate { it.folder to it.files }
}

@Composable
private fun RemoveDialog(folder: Folder, onConfirm: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.folder_remove_title, nameOf(folder.path))) },
        text = { Text(stringResource(R.string.folder_remove_text)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.folder_remove_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.folder_remove_cancel)) }
        },
    )
}

@Composable
private fun FolderList(
    saved: List<Folder>?,
    counts: Map<String, Int>,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onRestore: (Folder) -> Unit,
    onRemove: (Folder) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.folders_title), onBack)
        val folders = saved ?: return@Column
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (folders.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.folders_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(folders, key = { it.uri.toString() }) { folder ->
                FolderCard(folder, counts[folder.uri.toString()], onRestore = { onRestore(folder) }, onRemove = { onRemove(folder) })
            }
            item {
                Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Icon(painterResource(R.drawable.ic_add), contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.folder_add))
                }
            }
        }
    }
}

@Composable
private fun locationOf(path: FolderPath): String = stringResource(locationName(path))

@StringRes
fun locationName(path: FolderPath): Int =
    if (path.volume == "primary") R.string.location_internal else R.string.location_sd_card

private fun documentOf(tree: Uri): Uri =
    DocumentsContract.buildDocumentUri(tree.authority, DocumentsContract.getTreeDocumentId(tree))

@Composable
private fun nameOf(path: FolderPath): String = path.path.ifEmpty { locationOf(path) }

@Composable
private fun FolderCard(folder: Folder, songs: Int?, onRestore: () -> Unit, onRemove: () -> Unit) {
    val location = locationOf(folder.path)
    val name = nameOf(folder.path)
    val connected = folder.state == FolderState.Connected
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val stateColor = if (connected) LocalConnectedColor.current else secondary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(enabled = folder.state == FolderState.AccessLost, onClick = onRestore)
            .padding(start = 14.dp, top = 12.dp, end = 4.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (connected || songs != null) {
                        location + stringResource(R.string.detail_separator)
                    } else {
                        location
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = secondary,
                )
                if (songs != null) {
                    Text(
                        text = pluralStringResource(R.plurals.song_count, songs, songs),
                        style = MaterialTheme.typography.bodySmall,
                        color = secondary,
                    )
                } else if (connected) {
                    CountPlaceholder()
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(8.dp)
                        .then(
                            if (connected) {
                                Modifier.background(stateColor, CircleShape)
                            } else {
                                Modifier.border(1.dp, stateColor, CircleShape)
                            },
                        ),
                )
                Text(
                    text = stringResource(
                        when (folder.state) {
                            FolderState.Connected -> R.string.folder_connected
                            FolderState.Unavailable -> R.string.folder_unavailable
                            FolderState.AccessLost -> R.string.folder_access_lost
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = stateColor,
                )
            }
        }
        IconAction(
            icon = R.drawable.ic_remove,
            description = stringResource(R.string.action_remove_folder, name),
            tint = secondary,
            onClick = onRemove,
        )
    }
}

// Spec 002, REQ-35
@Composable
private fun CountPlaceholder() {
    val opacity = rememberInfiniteTransition(label = "count").animateFloat(
        initialValue = 0.15f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse),
        label = "count",
    )
    val spoken = stringResource(R.string.song_count_unknown)
    Box(
        Modifier
            .size(width = 64.dp, height = 10.dp)
            .semantics { contentDescription = spoken }
            .graphicsLayer { alpha = opacity.value }
            .background(MaterialTheme.colorScheme.onSurfaceVariant, RoundedCornerShape(5.dp)),
    )
}
