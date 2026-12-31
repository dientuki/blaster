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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.roundToInt

// Spec 002, REQ-20
@Composable
fun SettingsScreen(navigate: (Route, String) -> Unit) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val lockStyle by app.lockStyle.current.collectAsState()
    val crossfade by app.crossfade.current.collectAsState()
    val fades by app.fades.current.collectAsState()
    val mute by app.mute.current.collectAsState()
    val muteAccess by app.mute.access.collectAsState()
    LifecycleResumeEffect(Unit) {
        app.mute.look()
        onPauseOrDispose {}
    }
    val eyeCandy by app.eyeCandy.current.collectAsState()
    val errors = unreadableCount(app)
    val home by app.homeChoice.current.collectAsStateWithLifecycle()
    val tabs by app.libraryChoice.current.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.nav_settings))
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            SettingsHeading(R.string.settings_appearance)
            // Spec 023, REQ-4
            val sections = home?.shown?.size
            SettingsRow(
                R.drawable.ic_home,
                stringResource(R.string.settings_home_library),
                homeAndLibrary(sections, tabs?.shown?.size),
            ) { navigate(Route.HomeSettings, "") }
            SettingsRow(R.drawable.ic_lock, stringResource(R.string.settings_lock_screen), stringResource(lockStyle.label)) {
                navigate(Route.LockSettings, "")
            }
            SettingsRow(R.drawable.ic_comet, stringResource(R.string.settings_eye_candy), eyeCandySummary(eyeCandy)) {
                navigate(Route.EyeCandySettings, "")
            }
            SettingsHeading(R.string.settings_playback)
            SettingsRow(R.drawable.ic_crossfade, stringResource(R.string.settings_crossfade), crossfadeSummary(crossfade)) {
                navigate(Route.CrossfadeSettings, "")
            }
            SettingsRow(R.drawable.ic_fades, stringResource(R.string.settings_fades), fadesSummary(fades)) {
                navigate(Route.FadeSettings, "")
            }
            // Spec 050, REQ-1 REQ-2
            SettingsRow(R.drawable.ic_mute, stringResource(R.string.settings_mute), muteText(mute, muteAccess)) {
                navigate(Route.MuteSettings, "")
            }
            SettingsHeading(R.string.nav_library)
            SettingsRow(R.drawable.ic_folder, stringResource(R.string.folders_title)) { navigate(Route.Folders, "") }
            SettingsRow(R.drawable.ic_history, stringResource(R.string.settings_history)) { navigate(Route.History, "") }
            StatisticsRow { navigate(Route.Statistics, "") }
            RescanRow()
            SettingsRow(
                icon = R.drawable.ic_error,
                title = stringResource(R.string.settings_errors),
                subtitle = if (errors == 0) {
                    stringResource(R.string.errors_none)
                } else {
                    pluralStringResource(R.plurals.scan_unreadable, errors, errors)
                },
                modifier = Modifier.dimmedUnless(errors > 0),
                onClick = { navigate(Route.Errors, "") }.takeIf { errors > 0 },
            )
            SettingsRow(R.drawable.ic_export, stringResource(R.string.settings_backup), stringResource(R.string.export_summary)) {
                navigate(Route.Export, "")
            }
            SettingsRow(R.drawable.ic_info, stringResource(R.string.settings_about)) { navigate(Route.About, "") }
        }
    }
}

@Composable
private fun SettingsHeading(title: Int) {
    Text(
        text = stringResource(title),
        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.secondary,
    )
}

@Composable
private fun crossfadeSummary(choices: CrossfadeChoices): String = when {
    !choices.on -> stringResource(R.string.crossfade_off)
    choices.offForAlbums -> stringResource(R.string.crossfade_summary_albums, choices.seconds)
    else -> stringResource(R.string.crossfade_seconds, choices.seconds)
}

// Spec 050, REQ-2
@Composable
private fun muteText(chosen: Boolean?, access: Boolean): String? = when (muteSummary(chosen ?: return null, access)) {
    MuteSummary.Off -> stringResource(R.string.mute_off)
    MuteSummary.On -> stringResource(R.string.mute_on)
    MuteSummary.NoAccess -> stringResource(R.string.mute_no_access)
}

// Spec 002, REQ-20
@Composable
private fun fadesSummary(choices: FadeChoices): String {
    val count = choices.count
    return if (count == 0) stringResource(R.string.fades_off) else pluralStringResource(R.plurals.fades_on, count, count)
}

// Spec 037, REQ-11
@Composable
private fun eyeCandySummary(choices: EyeCandyChoices?): String? {
    val count = choices?.effectsOn ?: return null
    return if (count == 0) stringResource(R.string.eye_candy_off) else pluralStringResource(R.plurals.eye_candy_on, count, count)
}

// Spec 002, REQ-20
// Spec 043, REQ-8
@Composable
private fun StatisticsRow(onClick: () -> Unit) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val count = remember {
        val zone = ZoneId.systemDefault()
        val month = Period(Span.Month, YearMonth.now(zone))
        app.listens.count(month.from(zone), month.until(zone))
    }.collectAsStateWithLifecycle(null).value
    val heard = count?.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.stats_this_month, it, it) }

    SettingsRow(R.drawable.ic_statistics, stringResource(R.string.stats_title), heard, onClick = onClick)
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
fun CrossfadeSettingsScreen(onBack: () -> Unit) {
    val setting = (LocalContext.current.applicationContext as BlasterApplication).crossfade
    val choices by setting.current.collectAsState()

    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.settings_crossfade), onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp)) {
            SwitchRow(stringResource(R.string.crossfade_use), checked = choices.on, onChange = setting::turn)
            SecondsRow(
                name = stringResource(R.string.settings_crossfade_duration),
                range = CROSSFADE_SECONDS,
                seconds = choices.seconds,
                enabled = choices.on,
                onChosen = setting::last,
            )
            SwitchRow(
                title = stringResource(R.string.settings_crossfade_albums),
                subtitle = stringResource(R.string.crossfade_albums_text),
                checked = choices.offForAlbums,
                enabled = choices.on,
                onChange = setting::leaveAlbumsOut,
            )
        }
    }
}

// Spec 002, REQ-79
// Spec 040, REQ-10
@Composable
fun FadeSettingsScreen(onBack: () -> Unit) {
    val setting = (LocalContext.current.applicationContext as BlasterApplication).fades
    val choices by setting.current.collectAsState()

    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.settings_fades), onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp)) {
            SwitchRow(
                title = stringResource(R.string.fades_out),
                subtitle = stringResource(R.string.fades_out_text),
                checked = choices.fadeOut,
                onChange = setting::turnFadeOut,
            )
            SwitchRow(
                title = stringResource(R.string.fades_in),
                subtitle = stringResource(R.string.fades_in_text),
                checked = choices.fadeIn,
                onChange = setting::turnFadeIn,
            )
            SwitchRow(
                title = stringResource(R.string.fades_output),
                subtitle = stringResource(R.string.fades_output_text),
                checked = choices.onOutput,
                onChange = setting::turnOnOutput,
            )
        }
    }
}

// Spec 002, REQ-76
// Spec 037, REQ-7 REQ-11
@Composable
fun EyeCandyScreen(onBack: () -> Unit) {
    val setting = (LocalContext.current.applicationContext as BlasterApplication).eyeCandy
    val saved by setting.current.collectAsState()

    Column(Modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.settings_eye_candy), onBack)
        val choices = saved ?: return@Column
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp)) {
            SwitchRow(stringResource(R.string.eye_candy_use), checked = choices.on) { on -> setting.change { it.copy(on = on) } }
            SwitchRow(
                title = stringResource(R.string.eye_candy_saver),
                subtitle = stringResource(R.string.eye_candy_saver_text),
                checked = choices.saver,
                enabled = choices.on,
            ) { saver -> setting.change { it.copy(saver = saver) } }
            SwitchRow(
                title = stringResource(R.string.eye_candy_visualizer),
                subtitle = stringResource(R.string.eye_candy_visualizer_text),
                checked = choices.visualizer,
                enabled = choices.on,
            ) { visualizer -> setting.change { it.copy(visualizer = visualizer) } }
            SwitchRow(
                title = stringResource(R.string.eye_candy_comet),
                subtitle = stringResource(R.string.eye_candy_comet_text),
                checked = choices.comet,
                enabled = choices.on,
            ) { comet -> setting.change { it.copy(comet = comet) } }
            SecondsRow(
                name = stringResource(R.string.eye_candy_comet_rest),
                range = COMET_REST_SECONDS,
                seconds = choices.restSeconds,
                enabled = choices.on && choices.comet,
            ) { seconds -> setting.change { it.copy(restSeconds = seconds) } }
        }
    }
}

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    subtitle: String? = null,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp).dimmedUnless(enabled)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

// Spec 002, REQ-59 REQ-76
@Composable
private fun SecondsRow(name: String, range: IntRange, seconds: Int, enabled: Boolean, onChosen: (Int) -> Unit) {
    val slider = rememberSliderState(
        value = seconds.toFloat(),
        steps = range.count() - 2,
        trackRange = range.first.toFloat()..range.last.toFloat(),
    )
    LaunchedEffect(seconds) { slider.value = seconds.toFloat() }

    Column(Modifier.padding(vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().dimmedUnless(enabled), horizontalArrangement = Arrangement.SpaceBetween) {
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
            enabled = enabled,
        )
    }
}

private fun Modifier.dimmedUnless(enabled: Boolean) = alpha(if (enabled) 1f else 0.38f)

// Spec 002, REQ-20
@Composable
private fun scanText(app: BlasterApplication, status: ScanStatus): String = when (status) {
    ScanStatus.Searching -> stringResource(R.string.scan_searching)
    is ScanStatus.Reading -> stringResource(R.string.scan_progress, status.done, status.total)
    ScanStatus.Failed -> stringResource(R.string.scan_failed)
    ScanStatus.Idle -> lastScanText(app)
}

@Composable
private fun lastScanText(app: BlasterApplication): String {
    val last by app.scanner.lastScan.collectAsStateWithLifecycle(initialValue = null)
    val millis = last ?: return stringResource(R.string.scan_never)
    val format = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_ALL
    return stringResource(R.string.scan_last, DateUtils.formatDateTime(LocalContext.current, millis, format))
}

// Spec 002, REQ-20
@Composable
fun unreadableCount(app: BlasterApplication): Int {
    val counts = remember { app.libraryDao.unreadableCounts() }.collectAsStateWithLifecycle(emptyList()).value
    val connected = connectedFolders(app)
    return counts.filter { it.folder in connected }.sumOf { it.files }
}

// Spec 023, REQ-6
@Composable
fun connectedFolders(app: BlasterApplication): Set<String> {
    val folders = app.libraryFolders.folders.collectAsStateWithLifecycle(emptyList()).value
    return folders.filter { it.state == FolderState.Connected }.map { it.uri.toString() }.toSet()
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
            modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.surfaceContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

// Spec 049, REQ-1
@Composable
private fun homeAndLibrary(sections: Int?, tabs: Int?): String? {
    if (sections == null || tabs == null) return null
    return stringResource(
        R.string.settings_home_library_summary,
        pluralStringResource(R.plurals.home_sections_count, sections, sections),
        pluralStringResource(R.plurals.library_tabs_count, tabs, tabs),
    )
}
