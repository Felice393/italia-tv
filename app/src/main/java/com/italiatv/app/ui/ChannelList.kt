package com.italiatv.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.italiatv.app.database.ChannelEntity

@Composable
fun ChannelList(
    channels: List<ChannelEntity>,
    playing: String?,
    state: LazyListState,
    onSelect: (ChannelEntity) -> Unit,
    modifier: Modifier = Modifier,
    focusId: String? = null,
    focusRequester: FocusRequester? = null,
    onAir: Map<String, String> = emptyMap(),
) {
    LazyColumn(modifier, state = state, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items(channels, key = { it.id }) { channel ->
            var focused by remember { mutableStateOf(false) }
            val shape = RoundedCornerShape(10.dp)
            Row(
                Modifier.fillMaxWidth()
                    .then(
                        if (channel.id == focusId && focusRequester != null) Modifier.focusRequester(focusRequester)
                        else Modifier,
                    )
                    .onFocusChanged { focused = it.isFocused }
                    .background(if (channel.id == playing) Accent.copy(alpha = 0.35f) else Panel, shape)
                    .border(2.dp, if (focused) Color.White else Color.Transparent, shape)
                    .clickable { onSelect(channel) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(channel.number?.toString() ?: "-", Modifier.width(44.dp),
                    style = MaterialTheme.typography.titleLarge)
                // Senza logo nella playlist resta l'iniziale del canale.
                Box(Modifier.size(width = 56.dp, height = 36.dp), contentAlignment = Alignment.Center) {
                    if (channel.logo == null) Text(channel.name.take(1), style = MaterialTheme.typography.titleLarge)
                    else AsyncImage(model = channel.logo, contentDescription = null)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(channel.name, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium)
                    onAir[channel.id]?.let {
                        Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall, color = Color.LightGray)
                    }
                    if (channel.streamCount == 0) {
                        Text("Segnale non disponibile", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    }
                }
            }
        }
    }
}
