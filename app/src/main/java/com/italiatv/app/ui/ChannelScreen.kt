package com.italiatv.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.italiatv.app.database.ChannelRepository
import kotlinx.coroutines.launch
import java.io.IOException
import java.text.DateFormat
import java.util.Date

/** Schermata provvisoria della fase 4: elenco canali; toccandone uno si apre il player. */
@Composable
fun ChannelScreen(repository: ChannelRepository) {
    val channels by repository.channels.collectAsState(initial = emptyList())
    val categories by repository.categories.collectAsState(initial = emptyList())
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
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
            describe()
        } catch (e: IOException) {
            "Aggiornamento non riuscito: ${e.message}. ${describe()}"
        }
        busy = false
    }

    LaunchedEffect(Unit) {
        repository.rebuild()
        status = describe()
        val age = System.currentTimeMillis() - (repository.lastUpdated() ?: 0L)
        if (age > 24 * 60 * 60 * 1000L) refresh()
    }

    val visible = channels.filter { selected == null || "|$selected|" in it.categories }

    var playing by rememberSaveable { mutableStateOf<String?>(null) }
    val current = channels.firstOrNull { it.id == playing }
    val list = rememberLazyListState()

    fun zap(step: Int) {
        val zapping = if (visible.any { it.id == playing }) visible else channels
        val index = zapping.indexOfFirst { it.id == playing }
        if (index >= 0) playing = zapping[(index + step).mod(zapping.size)].id
    }

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            if (current != null) {
                PlayerScreen(repository, current, { zap(-1) }, { zap(1) }, { playing = null })
            } else Column(Modifier.safeDrawingPadding().padding(16.dp)) {
                Text("ITALIA TV", style = MaterialTheme.typography.headlineMedium)
                Text(status)
                Button(onClick = { scope.launch { refresh() } }, enabled = !busy) { Text("Aggiorna") }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterChip(selected == null, { selected = null }, { Text("Tutti i canali") }) }
                    items(categories, key = { it.id }) { category ->
                        FilterChip(selected == category.id, { selected = category.id }, { Text(category.name) })
                    }
                }
                LazyColumn(state = list) {
                    items(visible, key = { it.id }) { channel ->
                        Row(Modifier.fillMaxWidth().clickable { playing = channel.id }.padding(vertical = 10.dp)) {
                            Text(channel.number?.toString() ?: "-", Modifier.width(48.dp),
                                style = MaterialTheme.typography.titleLarge)
                            Column {
                                Text(channel.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (channel.streamCount == 0) "Segnale non disponibile"
                                    else "Flussi in playlist: ${channel.streamCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
