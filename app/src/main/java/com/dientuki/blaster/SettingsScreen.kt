package com.dientuki.blaster

import android.text.format.DateUtils
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt

// Spec 002, REQ-20
@Composable
fun SettingsScreen(navigate: (Route, String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.nav_settings))
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettingsRow(R.drawable.ic_history, stringResource(R.string.settings_history)) {
                navigate(Route.History, "")
            }
            SettingsRow(R.drawable.ic_folder, stringResource(R.string.folders_title)) {
                navigate(Route.Folders, "")
            }
            LockStyleRow()
            CrossfadeRows()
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

// Spec 002, REQ-59
@Composable
private fun CrossfadeRows() {
    val setting = (LocalContext.current.applicationContext as BlasterApplication).crossfade
    val choices by setting.current.collectAsState()

    SettingsRow(
        icon = R.drawable.ic_crossfade,
        title = stringResource(R.string.settings_crossfade),
        modifier = Modifier.toggleable(value = choices.on, role = Role.Switch, onValueChange = setting::turn),
        trailing = { Switch(checked = choices.on, onCheckedChange = null) },
    )
    DurationRow(choices, setting::last)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = choices.offForAlbums,
                enabled = choices.on,
                role = Role.Switch,
                onValueChange = setting::leaveAlbumsOut,
            )
            .padding(start = UNDER_ICON),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.settings_crossfade_albums),
            modifier = Modifier.weight(1f).dimmedUnless(choices.on),
            style = MaterialTheme.typography.bodyLarge,
        )
        Switch(checked = choices.offForAlbums, onCheckedChange = null, enabled = choices.on)
    }
}

// Spec 002, REQ-59
@Composable
private fun DurationRow(choices: CrossfadeChoices, onChosen: (Int) -> Unit) {
    val slider = rememberSliderState(
        value = choices.seconds.toFloat(),
        steps = CROSSFADE_SECONDS.count() - 2,
        trackRange = CROSSFADE_SECONDS.first.toFloat()..CROSSFADE_SECONDS.last.toFloat(),
    )
    LaunchedEffect(choices.seconds) { slider.value = choices.seconds.toFloat() }
    val name = stringResource(R.string.settings_crossfade_duration)

    Column(Modifier.padding(start = UNDER_ICON)) {
        Row(Modifier.fillMaxWidth().dimmedUnless(choices.on), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(R.string.crossfade_seconds, slider.value.roundToInt()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            state = slider,
            onValueChange = { slider.value = it },
            onValueChangeFinished = { onChosen(slider.value.roundToInt()) },
            modifier = Modifier.semantics { contentDescription = name },
            enabled = choices.on,
        )
    }
}

private val UNDER_ICON = 62.dp

private fun Modifier.dimmedUnless(enabled: Boolean) = alpha(if (enabled) 1f else 0.38f)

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
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
    onClick: (() -> Unit)? = null,
) {
    ListRow(title, subtitle, modifier, subtitleLines = 2, onClick = onClick, trailing = trailing) {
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
