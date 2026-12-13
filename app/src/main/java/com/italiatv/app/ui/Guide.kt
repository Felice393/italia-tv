package com.italiatv.app.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.italiatv.app.database.ProgrammeEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun hour(time: Long) = SimpleDateFormat("HH:mm", Locale.ITALY).format(Date(time))

/** Programma in onda con avanzamento e programma successivo; non mostra nulla se la guida non li ha. */
@Composable
fun NowNext(programmes: List<ProgrammeEntity>, now: Long) {
    val current = programmes.firstOrNull { now >= it.start && now < it.stop }
    val next = programmes.firstOrNull { it.start > now }
    Column(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        if (current != null) {
            Text("${hour(current.start)} - ${hour(current.stop)}  ${current.title}",
                color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            LinearProgressIndicator(
                progress = { (now - current.start).toFloat() / (current.stop - current.start) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).height(4.dp),
            )
        }
        if (next != null) {
            Text("Dopo, ${hour(next.start)}: ${next.title}", color = Color.LightGray, maxLines = 1,
                overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun GuideDialog(title: String, programmes: List<ProgrammeEntity>, onDismiss: () -> Unit) {
    val day = SimpleDateFormat("EEE d, HH:mm", Locale.ITALY)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            if (programmes.isEmpty()) Text("Guida non disponibile per questo canale.")
            else LazyColumn {
                items(programmes, key = { it.start }) {
                    Column(Modifier.fillMaxWidth().focusable().padding(vertical = 6.dp)) {
                        Text(day.format(Date(it.start)), style = MaterialTheme.typography.bodySmall)
                        Text(it.title, style = MaterialTheme.typography.titleSmall)
                        it.description?.let { text ->
                            Spacer(Modifier.height(2.dp))
                            Text(text, maxLines = 3, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Chiudi") } },
    )
}
