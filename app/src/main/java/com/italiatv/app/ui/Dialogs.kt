package com.italiatv.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp

@Composable
fun MenuDialog(
    version: String,
    onNumber: () -> Unit,
    onGuide: () -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Menu") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onNumber, Modifier.fillMaxWidth().focusRequester(focus)) { Text("Vai al numero") }
                Button(onGuide, Modifier.fillMaxWidth()) { Text("Guida TV") }
                Button(onRefresh, Modifier.fillMaxWidth()) { Text("Aggiorna liste e guida") }
                Text("ITALIA TV $version", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Chiudi") } },
    )
}

/** Tastierino per i telecomandi senza numeri. */
@Composable
fun NumberDialog(onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    var digits by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Canale: ${digits.ifEmpty { "_" }}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("Canc", "0", "OK"))
                    .forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            row.forEach { key ->
                                Button(
                                    onClick = {
                                        when (key) {
                                            "Canc" -> digits = digits.dropLast(1)
                                            "OK" -> digits.toIntOrNull()?.let(onConfirm)
                                            else -> if (digits.length < 3) digits += key
                                        }
                                    },
                                    modifier = Modifier.width(86.dp)
                                        .then(if (key == "1") Modifier.focusRequester(focus) else Modifier),
                                ) { Text(key) }
                            }
                        }
                    }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Annulla") } },
    )
}
