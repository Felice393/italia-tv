package com.italiatv.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Background = Color(0xFF0B1220)
val Panel = Color(0xFF131C2E)
val Accent = Color(0xFF3D8BFF)
val Green = Color(0xFF009246)
val Red = Color(0xFFCE2B37)

@Composable
fun ItaliaTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = darkColorScheme(
        primary = Accent, onPrimary = Color.White, background = Background, surface = Background,
    ),
    content = content,
)
