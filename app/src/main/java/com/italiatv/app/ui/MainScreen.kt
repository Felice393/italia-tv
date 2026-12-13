package com.italiatv.app.ui

import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.AudioManager
import android.view.WindowManager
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.italiatv.app.BuildConfig
import com.italiatv.app.MainActivity
import com.italiatv.app.database.ChannelRepository
import com.italiatv.app.epg.EpgRepository
import com.italiatv.app.player.LivePlayer
import com.italiatv.app.player.PlayerState
import com.italiatv.app.playlist.PlaylistUpdateWorker
import com.italiatv.app.settings.Settings
import com.italiatv.app.settings.SettingsStore
import com.italiatv.app.remote.RemoteAction
import com.italiatv.app.remote.RemoteKeys
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.IOException
import java.text.DateFormat
import java.util.Date

/** Elenco a sinistra e player a destra in orizzontale; player sopra ed elenco sotto in verticale. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainScreen(repository: ChannelRepository) {
    val activity = LocalContext.current as MainActivity
    val isTv = LocalConfiguration.current.uiMode and Configuration.UI_MODE_TYPE_MASK ==
        Configuration.UI_MODE_TYPE_TELEVISION
    var menu by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    val store = remember { SettingsStore(activity.applicationContext) }
    val settings by store.settings.collectAsState(initial = Settings())
    var keypad by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf<String?>(null) }
    val rowFocus = remember { FocusRequester() }
    var guide by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    val epg = remember { EpgRepository(activity.applicationContext) }
    val programmes by remember { epg.programmesFrom(System.currentTimeMillis()) }
        .collectAsState(initial = emptyList())
    val byChannel = remember(programmes) { programmes.groupBy { it.channelId } }
    LaunchedEffect(Unit) { while (true) { delay(30_000); now = System.currentTimeMillis() } }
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

    fun describeGuide() = epg.lastUpdated()?.let {
        "Guida aggiornata: " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it))
    } ?: "Guida non ancora scaricata"

    var guideStatus by remember { mutableStateOf(describeGuide()) }

    suspend fun refreshGuide() {
        try {
            epg.refresh()
            guideStatus = describeGuide()
        } catch (e: IOException) {
            notice = "Guida TV non aggiornata: ${e.message}"
            guideStatus = "Guida non aggiornata: ${e.message}"
        }
    }

    suspend fun refresh() {
        busy = true
        status = "Scaricamento..."
        status = try {
            val failed = repository.refresh()
            refreshGuide()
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

    fun tune(number: Int) {
        val matches = channels.filter { it.number == number }
        val target = matches.firstOrNull { it.streamCount > 0 } ?: matches.firstOrNull()
        if (target == null) notice = "Canale $number non presente"
        else {
            category = null
            playing = target.id
            controls = true
        }
    }

    // Numeri digitati da telecomandi o tastiere che li hanno: si cambia dopo una breve pausa.
    LaunchedEffect(typed) {
        if (typed.isNotEmpty()) {
            delay(1_800)
            typed.toIntOrNull()?.let(::tune)
            typed = ""
        }
    }

    LaunchedEffect(notice) { if (notice != null) { delay(3_000); notice = null } }

    val onKey by rememberUpdatedState { key: Int ->
        when (val action = RemoteKeys.action(key, fullscreen, controls)) {
            null -> false
            is RemoteAction.Zap -> {
                if (playing == null) playing = visible.firstOrNull()?.id else zap(action.step)
                controls = true
                true
            }
            is RemoteAction.Digit -> { if (typed.length < 3) typed += action.value; true }
            RemoteAction.PlayPause -> { player.togglePause(); true }
            RemoteAction.Menu -> { menu = true; true }
            RemoteAction.Guide -> { if (playing != null) guide = true; true }
            RemoteAction.ShowControls -> { controls = true; true }
            RemoteAction.ShowList -> { fullscreen = false; true }
        }
    }

    DisposableEffect(Unit) {
        activity.onRemoteKey = { onKey(it) }
        onDispose { activity.onRemoteKey = null }
    }

    // Sulla TV la selezione torna sempre sul canale in onda.
    LaunchedEffect(fullscreen, playing, channels.isNotEmpty()) {
        if (isTv && !fullscreen && channels.isNotEmpty()) {
            val index = visible.indexOfFirst { it.id == playing }.coerceAtLeast(0)
            list.scrollToItem(index)
            delay(100)
            runCatching { rowFocus.requestFocus() }
        }
    }

    LaunchedEffect(Unit) {
        val saved = store.current()
        PlaylistUpdateWorker.schedule(activity.applicationContext, saved.updateHours)
        repository.rebuild()
        status = describe()
        if (saved.startOnLast && playing == null) playing = saved.lastChannel
        val age = System.currentTimeMillis() - (repository.lastUpdated() ?: 0L)
        val hours = saved.updateHours
        // Al primo avvio o con una lista nuova si scarica sempre, anche in modalita' manuale.
        if (!repository.hasAllSources() || repository.lastUpdated() == null ||
            (hours > 0 && age > hours * 60 * 60 * 1000L)
        ) refresh()
        else if (hours > 0 && epg.isStale()) refreshGuide()
    }

    LaunchedEffect(playing) {
        playing?.let {
            player.play(it, repository.streams(it))
            store.setLastChannel(it)
        }
    }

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
        // Sempre in orizzontale: elenco a sinistra e anteprima a destra anche sul telefono.
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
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

    // Indietro: dallo schermo intero torna all'elenco; dall'elenco esce solo premendo due volte.
    var lastBack by remember { mutableStateOf(0L) }
    BackHandler {
        val now = System.currentTimeMillis()
        when {
            fullscreen -> fullscreen = false
            now - lastBack < 3_000 -> activity.finish()
            else -> {
                lastBack = now
                notice = "Premi di nuovo Indietro per uscire"
            }
        }
    }

    val playerState by rememberUpdatedState(state)
    val video = remember {
        movableContentOf { modifier: Modifier ->
            VideoPanel(player, playerState, {
                if (fullscreen) controls = !controls
                else if (playing != null) { fullscreen = true; controls = true }
            }, if (fullscreen) modifier else modifier.focusHighlight())
        }
    }

    val title = current?.let { listOfNotNull(it.number?.toString(), it.name).joinToString("  ") }

    val buttons: @Composable () -> Unit = {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TvButton(onClick = { zap(-1) }) { Text("CH -") }
            TvButton(onClick = { player.togglePause() }, modifier = Modifier.focusRequester(focus)) {
                Text(if (state == PlayerState.PAUSED) "Play" else "Pausa")
            }
            TvButton(onClick = { zap(1) }) { Text("CH +") }
            if (fullscreen) {
                TvButton(onClick = { volume(AudioManager.ADJUST_LOWER) }) { Text("Vol -") }
                TvButton(onClick = { volume(AudioManager.ADJUST_RAISE) }) { Text("Vol +") }
            }
            TvButton(onClick = { keypad = true }) { Text("Numero") }
            TvButton(onClick = { guide = true }) { Text("Guida") }
            TvButton(onClick = { fullscreen = !fullscreen; controls = true }) {
                Text(if (fullscreen) "Elenco canali" else "Schermo intero")
            }
        }
    }

    val short = LocalConfiguration.current.screenHeightDp < 480

    val header: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ITALIA TV", style = MaterialTheme.typography.headlineSmall)
                if (!short) Row {
                    listOf(Green, Color.White, Red).forEach {
                        Spacer(Modifier.size(width = 22.dp, height = 4.dp).background(it))
                    }
                }
                if (!short || busy) Text(status, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            TvButton(onClick = { settingsOpen = true }) { Text("Impostazioni") }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterChip(category == null, { category = null }, { Text("Tutti i canali") }, Modifier.focusHighlight()) }
            items(categories, key = { it.id }) {
                FilterChip(category == it.id, { category = it.id }, { Text(it.name) }, Modifier.focusHighlight())
            }
        }
    }

    val channelList: @Composable (Modifier) -> Unit = { modifier ->
        ChannelList(visible, playing, list, {
            if (playing == it.id && state != PlayerState.UNAVAILABLE) fullscreen = true else playing = it.id
        }, modifier, visible.firstOrNull { it.id == playing }?.id ?: visible.firstOrNull()?.id, rowFocus,
            byChannel.mapNotNull { (id, list) ->
                list.firstOrNull { now >= it.start && now < it.stop }?.let { id to it.title }
            }.toMap())
    }

    val info: @Composable () -> Unit = {
        if (title != null) {
            Text(title, Modifier.padding(vertical = 4.dp), style = MaterialTheme.typography.titleLarge)
            NowNext(byChannel[playing].orEmpty(), now)
            buttons()
        }
    }

    ItaliaTheme {
        if (menu) {
            MenuDialog(
                version = BuildConfig.VERSION_NAME,
                onNumber = { menu = false; keypad = true },
                onGuide = { menu = false; if (playing != null) guide = true else notice = "Scegli prima un canale" },
                onSettings = { menu = false; settingsOpen = true },
                onDismiss = { menu = false },
            )
        }
        if (settingsOpen) {
            SettingsDialog(
                settings = settings,
                version = BuildConfig.VERSION_NAME,
                channelStatus = status,
                guideStatus = guideStatus,
                busy = busy,
                onStartOnLast = { scope.launch { store.setStartOnLast(it) } },
                onUpdateHours = {
                    scope.launch {
                        store.setUpdateHours(it)
                        PlaylistUpdateWorker.schedule(activity.applicationContext, it)
                    }
                },
                onUpdateChannels = { scope.launch { refresh() } },
                onUpdateGuide = {
                    scope.launch {
                        busy = true
                        guideStatus = "Scaricamento guida..."
                        refreshGuide()
                        busy = false
                    }
                },
                onDismiss = { settingsOpen = false },
            )
        }
        if (guide) GuideDialog(title.orEmpty(), byChannel[playing].orEmpty().filter { it.stop > now }) { guide = false }
        if (keypad) NumberDialog(onConfirm = { keypad = false; tune(it) }, onDismiss = { keypad = false })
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
                            NowNext(byChannel[playing].orEmpty(), now)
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
        val message = typed.ifEmpty { notice }
        if (message != null) {
            Box(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp), contentAlignment = Alignment.TopEnd) {
                Text(
                    message, Modifier.background(Color(0xDD000000)).padding(16.dp),
                    color = Color.White, style = MaterialTheme.typography.headlineMedium,
                )
            }
        }
    }
}
