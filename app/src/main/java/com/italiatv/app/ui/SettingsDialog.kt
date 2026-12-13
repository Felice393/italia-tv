package com.italiatv.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.italiatv.app.settings.Settings
import com.italiatv.app.settings.UpdateFrequency

@Composable
fun SettingsDialog(
    settings: Settings,
    version: String,
    channelStatus: String,
    guideStatus: String,
    busy: Boolean,
    onStartOnLast: (Boolean) -> Unit,
    onUpdateHours: (Int) -> Unit,
    onUpdateChannels: () -> Unit,
    onUpdateGuide: () -> Unit,
    onDismiss: () -> Unit,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Impostazioni") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ onStartOnLast(!settings.startOnLast) }, Modifier.fillMaxWidth().focusRequester(focus)) {
                    Text("Avvio sull'ultimo canale: ${if (settings.startOnLast) "Sì" else "No"}")
                }
                Button({ onUpdateHours(UpdateFrequency.next(settings.updateHours)) }, Modifier.fillMaxWidth()) {
                    Text("Aggiornamento automatico: ${UpdateFrequency.label(settings.updateHours)}")
                }
                Button(onUpdateChannels, Modifier.fillMaxWidth(), enabled = !busy) { Text("Aggiorna liste canali") }
                Text(channelStatus, style = MaterialTheme.typography.bodySmall)
                Button(onUpdateGuide, Modifier.fillMaxWidth(), enabled = !busy) { Text("Aggiorna guida TV") }
                Text(guideStatus, style = MaterialTheme.typography.bodySmall)
                Text(
                    "ITALIA TV $version\nPlayer per la TV in diretta. I canali arrivano da liste IPTV pubblicate " +
                        "da terzi: l'app non ospita alcuna trasmissione.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Chiudi") } },
    )
}
