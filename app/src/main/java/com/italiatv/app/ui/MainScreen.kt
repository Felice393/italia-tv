package com.italiatv.app.ui

import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.italiatv.app.database.ChannelRepository
import com.italiatv.app.player.LivePlayer
import com.italiatv.app.player.PlayerState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.IOException
import java.text.DateFormat
import java.util.Date

/** Elenco a sinistra e player a destra in orizzontale; player sopra ed elenco sotto in verticale. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainScreen(repository: ChannelRepository) {
    val activity = LocalContext.current as ComponentActivity
    val channels by repository.channels.collectAsState(initial = emptyList())
    val categories by repository.categories.collectAsState(initial = emptyList())
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var playing by rememberSaveable { mutableStateOf<String?>(null) }
    var fullscreen by rememberSaveable { mutableStateOf(false) }
    var controls by remember { mutableStateOf(true) }
    var state by remember { mutableStateOf<PlayerState?>(null) }
    var status by remember { mutableStateOf("Caricamento...") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()
    val focus = remember { FocusRequester() }
    val player = remember { LivePlayer(activity.applicationContext) { state = it } }
    val audio = remember { activity.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    val visible = channels.filter { category == null || "|$category|" in it.categories }
    val current = channels.firstOrNull { it.id == playing }

    fun describe() = repository.lastUpdated()?.let {
        "Aggiornata: " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it))
    } ?: "Nessuna playlist salvata"

    suspend fun refresh() {
        busy = true
        status = "Scaricamento..."
        status = try {
            val failed = repository.refresh()
            if (failed.isEmpty()) describe() else "${describe()} (non raggiunta: ${failed.joinToString()})"
        } catch (e: IOException) {
            "Aggiornamento non riuscito: ${e.message}. ${describe()}"
        }
        busy = false
    }

    fun zap(step: Int) {
        val zapping = if (visible.any { it.id == playing }) visible else channels
        val index = zapping.indexOfFirst { it.id == playing }
        if (index >= 0) playing = zapping[(index + step).mod(zapping.size)].id
    }

    fun volume(direction: Int) =
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)

    LaunchedEffect(Unit) {
        repository.rebuild()
        status = describe()
        val age = System.currentTimeMillis() - (repository.lastUpdated() ?: 0L)
        if (age > 24 * 60 * 60 * 1000L || !repository.hasAllSources()) refresh()
    }

    LaunchedEffect(playing) { playing?.let { player.play(it, repository.streams(it)) } }

    DisposableEffect(Unit) {
        var stopped = false
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) { stopped = true; player.stop() }
            if (event == Lifecycle.Event.ON_START && stopped) {
                stopped = false
                if (state != null) player.retry()
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose {
            activity.lifecycle.removeObserver(observer)
            player.release()
        }
    }

    val active = state == PlayerState.PLAYING || state == PlayerState.LOADING
    LaunchedEffect(active) {
        if (active) activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    LaunchedEffect(fullscreen) {
        activity.requestedOrientation =
            if (fullscreen) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val bars = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (fullscreen) bars.hide(WindowInsetsCompat.Type.systemBars())
        else bars.show(WindowInsetsCompat.Type.systemBars())
    }

    LaunchedEffect(fullscreen, controls, playing) {
        if (fullscreen && controls) {
            focus.requestFocus()
            delay(8_000)
            controls = false
        }
    }

    BackHandler(fullscreen) { fullscreen = false }

    val playerState by rememberUpdatedState(state)
    val video = remember {
        movableContentOf { modifier: Modifier ->
            VideoPanel(player, playerState, {
                if (fullscreen) controls = !controls
                else if (playing != null) { fullscreen = true; controls = true }
            }, modifier)
        }
    }

    val title = current?.let { listOfNotNull(it.number?.toString(), it.name).joinToString("  ") }

    val buttons: @Composable () -> Unit = {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { zap(-1) }) { Text("CH -") }
            Button(onClick = { player.togglePause() }, modifier = Modifier.focusRequester(focus)) {
                Text(if (state == PlayerState.PAUSED) "Play" else "Pausa")
            }
            Button(onClick = { zap(1) }) { Text("CH +") }
            if (fullscreen) {
                Button(onClick = { volume(AudioManager.ADJUST_LOWER) }) { Text("Vol -") }
                Button(onClick = { volume(AudioManager.ADJUST_RAISE) }) { Text("Vol +") }
            }
            Button(onClick = { fullscreen = !fullscreen; controls = true }) {
                Text(if (fullscreen) "Elenco canali" else "Schermo intero")
            }
        }
    }

    val header: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ITALIA TV", style = MaterialTheme.typography.headlineSmall)
                Row {
                    listOf(Green, Color.White, Red).forEach {
                        Spacer(Modifier.size(width = 22.dp, height = 4.dp).background(it))
                    }
                }
                Text(status, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Button(onClick = { scope.launch { refresh() } }, enabled = !busy) { Text("Aggiorna") }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterChip(category == null, { category = null }, { Text("Tutti i canali") }) }
            items(categories, key = { it.id }) {
                FilterChip(category == it.id, { category = it.id }, { Text(it.name) })
            }
        }
    }

    val channelList: @Composable (Modifier) -> Unit = { modifier ->
        ChannelList(visible, playing, list, {
            if (playing == it.id && state != PlayerState.UNAVAILABLE) fullscreen = true else playing = it.id
        }, modifier)
    }

    val info: @Composable () -> Unit = {
        if (title != null) {
            Text(title, Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.titleLarge)
            buttons()
        }
    }

    ItaliaTheme {
        Surface(Modifier.fillMaxSize(), color = Background) {
            if (fullscreen) {
                Box(Modifier.fillMaxSize()) {
                    video(Modifier.fillMaxSize())
                    if (controls) {
                        Column(
                            Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0xCC000000))
                                .safeDrawingPadding().padding(12.dp),
                        ) {
                            Text(title.orEmpty(), color = Color.White, style = MaterialTheme.typography.headlineSmall)
                            buttons()
                        }
                    }
                }
            } else {
                BoxWithConstraints(Modifier.safeDrawingPadding()) {
                    if (maxWidth > maxHeight) {
                        Row(Modifier.padding(12.dp)) {
                            Column(Modifier.weight(0.42f)) {
                                header()
                                channelList(Modifier.fillMaxSize())
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(0.58f)) {
                                video(Modifier.fillMaxWidth().weight(1f))
                                info()
                            }
                        }
                    } else {
                        Column {
                            video(Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                            Column(Modifier.padding(horizontal = 12.dp)) {
                                info()
                                Spacer(Modifier.height(4.dp))
                                header()
                                channelList(Modifier.fillMaxSize())
                            }
                        }
                    }
                }
            }
        }
    }
}
