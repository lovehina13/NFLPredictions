package com.lovehina13.nflpredictions.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object C {
    val Bg = Color(0xFF0E1117)
    val Card = Color(0xFF171C26)
    val Border = Color(0xFF242C3B)
    val Text = Color(0xFFE8ECF3)
    val TextSoft = Color(0xFFC3CCDA)
    val Muted = Color(0xFF9AA6B8)
    val Blue = Color(0xFF4C8DFF)
    val BlueSoft = Color(0xFF7FB0FF)
    val BlueRow = Color(0xFF1E2A44)
    val Green = Color(0xFF2FBF71)
    val Red = Color(0xFFFF6B6B)
    val Espn = Color(0xFFF2B134)
    val Fpi = Color(0xFFF472B6)
    val Ia = Color(0xFFA78BFA)
    val Dark = Color(0xFF10131A)
    val TabBar = Color(0xFF0B0E13)
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = C.Blue,
            onPrimary = Color(0xFF06101F),
            background = C.Bg,
            onBackground = C.Text,
            surface = C.Card,
            onSurface = C.Text,
        ),
        content = content,
    )
}
