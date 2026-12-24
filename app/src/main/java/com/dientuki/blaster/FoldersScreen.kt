package com.dientuki.blaster

import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

// Spec 002, REQ-19 REQ-21
@Composable
fun FoldersScreen(onBack: () -> Unit) {
    val folders = LocalLibrary.current.folders

    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.folders_title), onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(folders) { FolderCard(it) }
            item {
                Button(onClick = {}, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Icon(painterResource(R.drawable.ic_add), contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.folder_add))
                }
            }
        }
    }
}

@Composable
private fun FolderCard(folder: Folder) {
    val songs = pluralStringResource(R.plurals.song_count, folder.songCount, folder.songCount)
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val stateColor = if (folder.connected) ConnectedGreen else secondary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(14.dp))
            .padding(start = 14.dp, top = 12.dp, end = 4.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(folder.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = folder.location + stringResource(R.string.detail_separator) + songs,
                style = MaterialTheme.typography.bodySmall,
                color = secondary,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(8.dp).background(stateColor, CircleShape))
                Text(
                    text = stringResource(
                        if (folder.connected) R.string.folder_connected else R.string.folder_unavailable,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = stateColor,
                )
            }
        }
        IconAction(
            icon = R.drawable.ic_remove,
            description = stringResource(R.string.action_remove_folder, folder.name),
            tint = secondary,
        )
    }
}
