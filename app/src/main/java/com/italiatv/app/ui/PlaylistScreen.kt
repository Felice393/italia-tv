package com.italiatv.app.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.italiatv.app.playlist.PlaylistEntry
import com.italiatv.app.playlist.PlaylistRepository
import kotlinx.coroutines.launch
import java.io.IOException
import java.text.DateFormat
import java.util.Date

/** Schermata provvisoria della fase 2: mostra le voci scaricate, senza numerazione ne' player. */
@Composable
fun PlaylistScreen(repository: PlaylistRepository) {
    var entries by remember { mutableStateOf(emptyList<PlaylistEntry>()) }
    var status by remember { mutableStateOf("Caricamento...") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun describe() = repository.lastUpdated()?.let {
        "Aggiornata: " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it))
    } ?: "Nessuna playlist salvata"

    suspend fun refresh() {
        busy = true
        status = "Scaricamento..."
        status = try {
            repository.refresh()
            entries = repository.entries()
            describe()
        } catch (e: IOException) {
            "Aggiornamento non riuscito: ${e.message}. ${describe()}"
        }
        busy = false
    }

    LaunchedEffect(Unit) {
        entries = repository.entries()
        status = describe()
        val age = System.currentTimeMillis() - (repository.lastUpdated() ?: 0L)
        if (age > 24 * 60 * 60 * 1000L) refresh()
    }

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().padding(24.dp)) {
                Text("ITALIA TV", style = MaterialTheme.typography.headlineLarge)
                Text("Voci nella playlist: ${entries.size}")
                Text(status)
                Spacer(Modifier.height(8.dp))
                Button(onClick = { scope.launch { refresh() } }, enabled = !busy) { Text("Aggiorna playlist") }
                Spacer(Modifier.height(8.dp))
                LazyColumn {
                    items(entries, key = { it.url }) {
                        Text(it.name, Modifier.focusable().padding(vertical = 8.dp))
                    }
                }
            }
        }
    }
}
