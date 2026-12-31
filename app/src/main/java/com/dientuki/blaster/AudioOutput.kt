package com.dientuki.blaster

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal val bluetoothAskedKey = booleanPreferencesKey("bluetooth_asked")

// Spec 045, REQ-9
fun outputIcon(kind: OutputKind, look: BluetoothLook) = when (kind) {
    OutputKind.Speaker, OutputKind.Other -> R.drawable.ic_output_speaker
    OutputKind.Wired -> R.drawable.ic_output_headphones
    OutputKind.Usb -> R.drawable.ic_output_usb
    OutputKind.Bluetooth -> when (look) {
        BluetoothLook.Headphones -> R.drawable.ic_output_headphones
        BluetoothLook.Loudspeaker -> R.drawable.ic_output_loudspeaker
        BluetoothLook.Car -> R.drawable.ic_output_car
        BluetoothLook.Unknown -> R.drawable.ic_output_bluetooth
    }
}

@Composable
private fun nameOf(output: SoundOutput): String = output.name ?: stringResource(output.kind.text)

// Spec 002, REQ-86
// Spec 045, REQ-1 REQ-2 REQ-4 REQ-7 REQ-10
@Composable
fun OutputButton(nowPlaying: NowPlaying?, asks: Boolean) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val state by app.output.collectAsStateWithLifecycle()
    var open by rememberSaveable { mutableStateOf(false) }
    val asked by remember { app.settings.data.map { it[bluetoothAskedKey] == true } }.collectAsStateWithLifecycle(initialValue = true)
    val scope = rememberCoroutineScope()
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { app.readOutputsAgain() }
    IconAction(
        icon = outputIcon(state.used.kind, state.lookOf(state.used)),
        description = stringResource(R.string.output_spoken, nameOf(state.used)),
        enabled = nowPlaying != null && state.canChoose,
    ) {
        open = true
        if (asks && asksBluetoothPermission(Build.VERSION.SDK_INT, app.connectedOutputs.allowed, asked, state)) {
            scope.launch { app.settings.edit { it[bluetoothAskedKey] = true } }
            ask.launch(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }
    LaunchedEffect(state.canChoose) { if (!state.canChoose) open = false }
    if (open && state.canChoose) {
        OutputSheet(state, { app.outputChoice.value = it }) { open = false }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OutputSheet(state: OutputState, choose: (SoundOutput?) -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceContainer,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
        ) {
            Text(
                stringResource(R.string.output_title),
                modifier = Modifier.padding(bottom = 14.dp),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
            )
            OutputRow(
                icon = R.drawable.ic_output_automatic,
                name = stringResource(R.string.output_automatic),
                under = stringResource(R.string.output_automatic_now, nameOf(state.system)),
                chosen = state.choice == null,
            ) {
                choose(null)
                onDismiss()
            }
            state.outputs.forEach { output ->
                OutputRow(outputIcon(output.kind, state.lookOf(output)), nameOf(output), under = null, chosen = state.choice == output) {
                    choose(output)
                    onDismiss()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OutputRow(icon: Int, name: String, under: String?, chosen: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).semantics { selected = chosen },
        shape = RoundedCornerShape(16.dp),
        color = if (chosen) colors.primary.copy(alpha = 0.12f) else colors.onSurface.copy(alpha = 0.04f),
        contentColor = if (chosen) colors.primary else colors.onSurface,
        border = BorderStroke(1.dp, if (chosen) colors.primary.copy(alpha = 0.6f) else colors.onSurface.copy(alpha = 0.14f)),
    ) {
        Row(
            modifier = Modifier.heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(icon), contentDescription = null, Modifier.size(24.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text(name, fontSize = 16.sp)
                if (under != null) Text(under, color = colors.onSurfaceVariant, fontSize = 13.sp)
            }
        }
    }
}
