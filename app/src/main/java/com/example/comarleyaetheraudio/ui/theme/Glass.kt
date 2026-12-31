package com.example.comarleyaetheraudio.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.dp

/** Body stays dense. The narrow edge alone receives the spectral highlight. */
@Composable
fun Modifier.glassPanel(shape: Shape = MaterialTheme.shapes.extraLarge, subtle: Boolean = false): Modifier {
    val a = LocalAppearance.current
    val c = MaterialTheme.colorScheme
    val layer = clip(shape)
    if (!a.glass) return layer.background(if (subtle) c.surfaceContainerLow else c.surface)
        .border(1.dp, c.outlineVariant.copy(.58f), shape)
    val light = if (a.isDarkMode) .38f else .84f
    val edge = Brush.linearGradient(listOf(Color.White.copy(light), Color(0xff6ed5ec).copy(.48f),
        c.outlineVariant.copy(.16f), c.primary.copy(.22f), Color.White.copy(light)))
    return layer.background(Brush.linearGradient(panelColors(c, a.isDarkMode, true, subtle)))
        .drawWithCache {
            val radius = maxOf(size.width * .75f, 1f)
            val shine = Brush.radialGradient(listOf(Color.White.copy(if (a.isDarkMode) .065f else .32f),
                Color.Transparent), Offset(size.width * .18f, -size.height * .3f), radius)
            val tint = Brush.radialGradient(listOf(c.primary.copy(if (subtle) .035f else .078f),
                Color.Transparent), Offset(size.width, size.height), radius)
            onDrawBehind { drawRect(shine); drawRect(tint) }
        }
        .border(if (subtle) .6.dp else 1.dp, edge, shape)
}
