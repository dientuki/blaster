package com.dientuki.blaster

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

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
            SettingsRow(
                R.drawable.ic_rescan,
                stringResource(R.string.settings_rescan),
                stringResource(R.string.mock_last_scan),
            )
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
    ListRow(title, subtitle, onClick = onClick) {
        Box(
            modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.surfaceContainer, CircleShape),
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
