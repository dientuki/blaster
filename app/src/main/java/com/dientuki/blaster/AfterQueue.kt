package com.dientuki.blaster

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player

enum class AfterQueue(@param:DrawableRes val icon: Int, @param:StringRes val label: Int) {
    Stop(R.drawable.ic_stop, R.string.after_stop),
    Album(R.drawable.ic_after_queue, R.string.after_album),
    Similar(R.drawable.ic_similar, R.string.after_similar),
    RandomAlbum(R.drawable.ic_random_album, R.string.after_random_album),
    Repeat(R.drawable.ic_repeat, R.string.after_repeat),
}

// Spec 002, REQ-30
// Spec 009, REQ-6 REQ-7
@Composable
fun AfterQueueMenu(canShuffle: Boolean, radioOn: Boolean, player: Player?, enabled: Boolean) {
    val radio = LocalRadio.current
    val app = LocalContext.current.applicationContext as BlasterApplication
    val chosen by app.afterQueue.collectAsState()
    val shown = when {
        radioOn -> AfterQueue.Similar
        chosen == AfterQueue.RandomAlbum && !canShuffle -> AfterQueue.Stop
        else -> chosen
    }
    var open by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    Box {
        IconAction(
            icon = shown.icon,
            description = stringResource(R.string.action_after_queue),
            size = 44.dp,
            tint = if (shown == AfterQueue.Stop) colors.onSurfaceVariant else colors.primary,
            enabled = enabled,
        ) {
            open = true
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Text(
                text = stringResource(R.string.action_after_queue),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            AfterQueue.entries.forEach { option ->
                val tint = if (option == shown) colors.primary else colors.onSurface
                val enabled = option != AfterQueue.RandomAlbum || canShuffle
                DropdownMenuItem(
                    text = { Text(stringResource(option.label)) },
                    leadingIcon = { Icon(painterResource(option.icon), contentDescription = null, Modifier.size(20.dp)) },
                    enabled = enabled,
                    colors = if (enabled) {
                        MenuDefaults.itemColors(textColor = tint, leadingIconColor = tint)
                    } else {
                        MenuDefaults.itemColors()
                    },
                    onClick = {
                        if (option == AfterQueue.Similar) {
                            radio.similar()
                        } else {
                            player?.stopRadio()
                            app.afterQueue.value = option
                        }
                        open = false
                    },
                )
            }
        }
    }
}
