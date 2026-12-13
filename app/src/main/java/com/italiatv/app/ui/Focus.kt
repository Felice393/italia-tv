package com.italiatv.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** Giallo acceso: deve vedersi bene dal divano. */
private val FocusColor = Color(0xFFFFD600)

/** Bordo giallo attorno all'elemento selezionato col telecomando. */
fun Modifier.focusHighlight(shape: Shape = RoundedCornerShape(8.dp)): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    onFocusChanged { focused = it.hasFocus }
        .then(if (focused) Modifier.border(3.dp, FocusColor, shape) else Modifier)
}

/** Pulsante che da selezionato diventa giallo con testo nero. */
@Composable
fun TvButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    Button(
        onClick = onClick,
        modifier = modifier.onFocusChanged { focused = it.isFocused },
        enabled = enabled,
        colors = if (focused) ButtonDefaults.buttonColors(containerColor = FocusColor, contentColor = Color.Black)
        else ButtonDefaults.buttonColors(),
        border = if (focused) BorderStroke(3.dp, Color.White) else null,
        content = content,
    )
}

@Composable
fun TvTextButton(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    var focused by remember { mutableStateOf(false) }
    TextButton(
        onClick = onClick,
        modifier = Modifier.onFocusChanged { focused = it.isFocused },
        colors = if (focused) ButtonDefaults.textButtonColors(containerColor = FocusColor, contentColor = Color.Black)
        else ButtonDefaults.textButtonColors(),
        content = content,
    )
}
