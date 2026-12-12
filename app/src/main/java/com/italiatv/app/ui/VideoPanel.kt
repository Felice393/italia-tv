package com.italiatv.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import com.italiatv.app.player.LivePlayer
import com.italiatv.app.player.PlayerState

@Composable
fun VideoPanel(player: LivePlayer, state: PlayerState?, onTap: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.background(Color.Black).clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onTap,
        ),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { PlayerView(it).apply { useController = false; this.player = player.exo } },
            modifier = Modifier.fillMaxSize(),
        )
        when (state) {
            null -> Text("Scegli un canale", color = Color.White)
            PlayerState.LOADING -> CircularProgressIndicator()
            PlayerState.UNAVAILABLE -> Column(
                Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Segnale non disponibile", color = Color.White, style = MaterialTheme.typography.titleLarge)
                Text("Motivo: ${player.lastError}", color = Color.LightGray, textAlign = TextAlign.Center)
                Button(onClick = { player.retry() }) { Text("Riprova") }
            }
            else -> Unit
        }
    }
}
