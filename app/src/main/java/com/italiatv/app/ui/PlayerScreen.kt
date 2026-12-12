package com.italiatv.app.ui

import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.ui.PlayerView
import com.italiatv.app.database.ChannelEntity
import com.italiatv.app.database.ChannelRepository
import com.italiatv.app.player.LivePlayer
import com.italiatv.app.player.PlayerState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(
    repository: ChannelRepository,
    channel: ChannelEntity,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    val activity = LocalContext.current as ComponentActivity
    var state by remember { mutableStateOf(PlayerState.LOADING) }
    var controls by remember { mutableStateOf(true) }
    var fullscreen by remember { mutableStateOf(false) }
    val player = remember { LivePlayer(activity.applicationContext) { state = it } }
    val audio = remember { activity.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val focus = remember { FocusRequester() }

    fun volume(direction: Int) =
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)

    LaunchedEffect(channel.id) { player.play(repository.streams(channel.id)) }

    DisposableEffect(Unit) {
        var stopped = false
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) { stopped = true; player.stop() }
            if (event == Lifecycle.Event.ON_START && stopped) { stopped = false; player.retry() }
        }
        activity.lifecycle.addObserver(observer)
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity.lifecycle.removeObserver(observer)
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                .show(WindowInsetsCompat.Type.systemBars())
            player.release()
        }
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

    LaunchedEffect(controls) { if (controls) focus.requestFocus() }

    BackHandler {
        if (fullscreen) { fullscreen = false; controls = true } else onClose()
    }

    Box(
        Modifier.fillMaxSize().background(Color.Black).clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { controls = !controls },
    ) {
        AndroidView(
            factory = { PlayerView(it).apply { useController = false; this.player = player.exo } },
            modifier = Modifier.fillMaxSize(),
        )
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            if (state == PlayerState.LOADING) CircularProgressIndicator()
            if (state == PlayerState.UNAVAILABLE) {
                Text("Segnale non disponibile", color = Color.White, style = MaterialTheme.typography.titleLarge)
                Button(onClick = { player.retry() }) { Text("Riprova") }
            }
        }
        if (controls) {
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0xCC000000))
                    .safeDrawingPadding().padding(12.dp),
            ) {
                Text(
                    listOfNotNull(channel.number?.toString(), channel.name).joinToString("  "),
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onClose) { Text("Canali") }
                    Button(onClick = onPrevious) { Text("Precedente") }
                    Button(onClick = { player.togglePause() }, modifier = Modifier.focusRequester(focus)) {
                        Text(if (state == PlayerState.PAUSED) "Play" else "Pausa")
                    }
                    Button(onClick = onNext) { Text("Successivo") }
                    Button(onClick = { volume(AudioManager.ADJUST_LOWER) }) { Text("Vol -") }
                    Button(onClick = { volume(AudioManager.ADJUST_RAISE) }) { Text("Vol +") }
                    Button(onClick = { fullscreen = !fullscreen; controls = !fullscreen }) {
                        Text(if (fullscreen) "Esci da schermo intero" else "Schermo intero")
                    }
                }
            }
        }
    }
}
