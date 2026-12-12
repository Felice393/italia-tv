package com.italiatv.app.player

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.italiatv.app.database.StreamEntity

enum class PlayerState { LOADING, PLAYING, PAUSED, UNAVAILABLE }

/** Riproduce un solo canale alla volta, con riconnessione automatica e flussi di riserva. */
class LivePlayer(private val context: Context, private val onState: (PlayerState) -> Unit) : Player.Listener {
    /** Motivo dell'ultimo errore, da mostrare quando il canale non parte. */
    var lastError: String? = null
        private set

    val exo: ExoPlayer = ExoPlayer.Builder(context).build().apply {
        setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
            true,
        )
        setHandleAudioBecomingNoisy(true)
        addListener(this@LivePlayer)
    }

    private val handler = Handler(Looper.getMainLooper())
    private var streams = emptyList<StreamEntity>()
    private var policy = RetryPolicy(0)
    private val restart = Runnable { start() }
    private val working = context.getSharedPreferences("flussi", Context.MODE_PRIVATE)
    private var channelId = ""
    private var waiting = false
    private val deadline = Runnable {
        if (lastError == null) lastError = "tempo di attesa scaduto"
        stop()
        onState(PlayerState.UNAVAILABLE)
    }
    private val stalled = Runnable { lastError = "tempo di attesa scaduto"; fail() }

    fun play(id: String, newStreams: List<StreamEntity>) {
        channelId = id
        // Il flusso che ha funzionato l'ultima volta si prova per primo.
        val last = working.getString(id, null)
        streams = newStreams.sortedBy { if (it.url == last) 0 else 1 }
        policy = RetryPolicy(streams.size)
        retry()
    }

    /** Ricomincia dal primo flusso (pulsante Riprova e ritorno nell'app). */
    fun retry() {
        handler.removeCallbacksAndMessages(null)
        waiting = false
        policy.reset()
        lastError = null
        arm()
        start()
    }

    fun togglePause() {
        if (exo.playWhenReady) {
            exo.pause()
        } else {
            // In diretta si riprende dal momento attuale.
            exo.seekToDefaultPosition()
            exo.prepare()
            exo.play()
        }
    }

    /** Limite complessivo: dopo questo tempo senza video si smette di girare a vuoto. */
    private fun arm() {
        if (!waiting) {
            waiting = true
            handler.postDelayed(deadline, DEADLINE_MS)
        }
    }

    private fun disarm() {
        waiting = false
        handler.removeCallbacks(deadline)
    }

    fun stop() {
        waiting = false
        handler.removeCallbacksAndMessages(null)
        exo.stop()
    }

    fun release() {
        handler.removeCallbacksAndMessages(null)
        exo.release()
    }

    private fun start() {
        handler.removeCallbacks(stalled)
        exo.stop()
        exo.clearMediaItems()
        val stream = streams.getOrNull(policy.stream) ?: run {
            lastError = "nessun flusso nella playlist"
            disarm()
            return onState(PlayerState.UNAVAILABLE)
        }
        onState(PlayerState.LOADING)
        arm()

        val http = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(10_000)
        stream.userAgent?.let { http.setUserAgent(it) }
        stream.referrer?.let { http.setDefaultRequestProperties(mapOf("Referer" to it)) }

        val source = DefaultMediaSourceFactory(DefaultDataSource.Factory(context, http))
            .createMediaSource(MediaItem.Builder().setUri(stream.url).setMimeType(mimeType(stream.url)).build())
        exo.setMediaSource(source)
        exo.prepare()
        exo.playWhenReady = true
        handler.postDelayed(stalled, STALL_MS)
    }

    private fun fail(hopeless: Boolean = false) {
        handler.removeCallbacks(restart)
        handler.removeCallbacks(stalled)
        exo.stop()
        if (policy.next(hopeless)) {
            arm()
            onState(PlayerState.LOADING)
            handler.postDelayed(restart, 500)
        } else {
            disarm()
            onState(PlayerState.UNAVAILABLE)
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
            exo.seekToDefaultPosition()
            exo.prepare()
        } else {
            val http = error.cause as? HttpDataSource.InvalidResponseCodeException
            lastError = http?.let { "errore del server HTTP ${it.responseCode}" } ?: error.errorCodeName
            // Con un rifiuto del server (4xx) si passa subito al flusso successivo.
            fail(hopeless = http != null && http.responseCode in 400..499)
        }
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        handler.removeCallbacks(stalled)
        when (playbackState) {
            Player.STATE_BUFFERING -> {
                onState(PlayerState.LOADING)
                handler.postDelayed(stalled, STALL_MS)
            }
            Player.STATE_READY -> {
                disarm()
                streams.getOrNull(policy.stream)?.let { working.edit().putString(channelId, it.url).apply() }
                policy.succeeded()
                onState(if (exo.playWhenReady) PlayerState.PLAYING else PlayerState.PAUSED)
            }
            // Una diretta non finisce: se succede, ci si ricollega.
            Player.STATE_ENDED -> fail()
            Player.STATE_IDLE -> Unit
        }
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        if (exo.playbackState == Player.STATE_READY) {
            onState(if (playWhenReady) PlayerState.PLAYING else PlayerState.PAUSED)
        }
    }

    private fun mimeType(url: String): String? {
        val path = url.substringBefore('?').lowercase()
        return when {
            path.endsWith(".mpd") -> MimeTypes.APPLICATION_MPD
            listOf(".mp4", ".ts", ".mkv", ".mp3", ".aac").any(path::endsWith) -> null
            // Molti indirizzi in diretta non hanno estensione: quasi sempre sono HLS.
            else -> MimeTypes.APPLICATION_M3U8
        }
    }

    private companion object {
        const val STALL_MS = 12_000L
        const val DEADLINE_MS = 30_000L
    }
}
