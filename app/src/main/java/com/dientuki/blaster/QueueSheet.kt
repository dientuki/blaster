package com.dientuki.blaster

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch

// Spec 044, REQ-4 REQ-11 NFR-4
// Spec 002, REQ-85
@Composable
fun QueueSheet(name: QueueName?, total: String, follows: Boolean, shown: Boolean, onDismiss: () -> Unit) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val editor by app.queueEditor.collectAsState()
    var naming by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    if (shown) {
        OptionsSheet(
            cover = null,
            pictured = false,
            title = queueTitle(name, LocalResources.current),
            subtitle = total,
            onDismiss = onDismiss,
        ) {
            Option(R.drawable.ic_queue_save, stringResource(R.string.queue_save)) {
                naming = true
                onDismiss()
            }
            Option(R.drawable.ic_queue_clear, stringResource(R.string.queue_clear), enabled = follows) {
                editor?.clear()
                onDismiss()
            }
        }
    }
    if (naming) {
        NewPlaylistDialog(
            onCreate = {
                naming = false
                scope.launch { editor?.save(it) }
            },
            onDismiss = { naming = false },
            title = stringResource(R.string.queue_save),
        )
    }
}
