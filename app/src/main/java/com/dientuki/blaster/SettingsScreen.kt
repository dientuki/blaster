package com.dientuki.blaster

import android.text.format.DateUtils
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

// Spec 002, REQ-20
@Composable
fun SettingsScreen(navigate: (Route, String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.nav_settings))
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettingsRow(R.drawable.ic_history, stringResource(R.string.settings_history)) {
                navigate(Route.History, "")
            }
            SettingsRow(R.drawable.ic_folder, stringResource(R.string.folders_title)) {
                navigate(Route.Folders, "")
            }
            LockStyleRow()
            RescanRow()
        }
    }
}

// Spec 006, REQ-1 REQ-9
@Composable
private fun RescanRow() {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val status by app.scanner.status.collectAsStateWithLifecycle()

    SettingsRow(R.drawable.ic_rescan, stringResource(R.string.settings_rescan), scanText(app, status)) {
        app.scanner.request()
    }
}

// Spec 002, REQ-20
@Composable
private fun scanText(app: BlasterApplication, status: ScanStatus): String = when (status) {
    ScanStatus.Searching -> stringResource(R.string.scan_searching)
    is ScanStatus.Reading -> stringResource(R.string.scan_progress, status.done, status.total)
    ScanStatus.Failed -> withUnreadable(app, stringResource(R.string.scan_failed))
    ScanStatus.Idle -> withUnreadable(app, lastScanText(app))
}

@Composable
private fun lastScanText(app: BlasterApplication): String {
    val last by app.scanner.lastScan.collectAsStateWithLifecycle(initialValue = null)
    val millis = last ?: return stringResource(R.string.scan_never)
    val format = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_ALL
    return stringResource(R.string.scan_last, DateUtils.formatDateTime(LocalContext.current, millis, format))
}

@Composable
private fun withUnreadable(app: BlasterApplication, text: String): String {
    val counts = remember { app.libraryDao.unreadableCounts() }.collectAsStateWithLifecycle(emptyList()).value
    val folders = app.libraryFolders.folders.collectAsStateWithLifecycle(emptyList()).value
    val connected = folders.filter { it.state == FolderState.Connected }.map { it.uri.toString() }
    val files = counts.filter { it.folder in connected }.sumOf { it.files }
    if (files == 0) return text
    return text + stringResource(R.string.detail_separator) +
        pluralStringResource(R.plurals.scan_unreadable, files, files)
}

// Spec 002, REQ-33
@Composable
private fun LockStyleRow() {
    val setting = (LocalContext.current.applicationContext as BlasterApplication).lockStyle
    val chosen by setting.current.collectAsState()
    var open by remember { mutableStateOf(false) }

    Box {
        SettingsRow(R.drawable.ic_lock, stringResource(R.string.settings_lock_screen), stringResource(chosen.label)) {
            open = true
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            LockStyle.entries.forEach { style ->
                val colors = MaterialTheme.colorScheme
                val tint = if (style == chosen) colors.primary else colors.onSurface
                DropdownMenuItem(
                    text = { Text(stringResource(style.label)) },
                    colors = MenuDefaults.itemColors(textColor = tint),
                    onClick = {
                        setting.choose(style)
                        open = false
                    },
                )
            }
        }
    }
}

@Composable
private fun SettingsRow(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
) {
    ListRow(title, subtitle, subtitleLines = 2, onClick = onClick) {
        Box(
            modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.surfaceContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}
