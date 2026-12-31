package com.example.comarleyaetheraudio.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Choose the higher-contrast text color for these opaque theme surfaces. */
fun contrastingContent(background: Color): Color =
    if ((background.luminance() + 0.05f) / 0.05f >= 1.05f / (background.luminance() + 0.05f))
        Color.Black else Color.White

/** Preserve the album hue where possible, otherwise move toward the accessible theme color. */
internal fun playerAccent(art: Color, background: Color, fallback: Color): Color {
    val bg = background.luminance()
    for (step in 0..10) {
        val candidate = androidx.compose.ui.graphics.lerp(art, fallback, step / 10f)
        val l = candidate.luminance()
        if ((maxOf(bg, l) + .05f) / (minOf(bg, l) + .05f) >= 4.5f) return candidate
    }
    return contrastingContent(background)
}

fun soundFlowColorScheme(theme: AppTheme, dark: Boolean): ColorScheme {
    val colors = getThemeColors(theme, dark)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = colors.primary,
        onPrimary = contrastingContent(colors.primary),
        primaryContainer = colors.primaryContainer,
        onPrimaryContainer = contrastingContent(colors.primaryContainer),
        secondary = colors.primary,
        onSecondary = contrastingContent(colors.primary),
        secondaryContainer = colors.surfaceVariant,
        onSecondaryContainer = contrastingContent(colors.surfaceVariant),
        tertiary = colors.primary,
        onTertiary = contrastingContent(colors.primary),
        tertiaryContainer = colors.primaryContainer,
        onTertiaryContainer = contrastingContent(colors.primaryContainer),
        background = colors.background,
        onBackground = contrastingContent(colors.background),
        surface = colors.surface,
        onSurface = contrastingContent(colors.surface),
        surfaceVariant = colors.surfaceVariant,
        onSurfaceVariant = if (dark) Color(0xFFC2C2CC) else Color(0xFF53535F),
        outline = if (dark) Color(0xFF777781) else Color(0xFF757580),
        outlineVariant = if (dark) Color(0xFF34343B) else Color(0xFFDADAE3),
        surfaceTint = colors.primary,
        surfaceBright = colors.surfaceVariant,
        surfaceDim = colors.background,
        surfaceContainerLowest = colors.background,
        surfaceContainerLow = colors.surface,
        surfaceContainer = colors.surface,
        surfaceContainerHigh = colors.surfaceVariant,
        surfaceContainerHighest = colors.surfaceVariant
    )
}

@Composable
fun ComarleyjesusaetheraudioTheme(
    darkTheme: Boolean,
    appTheme: AppTheme = AppTheme.PRINCIPAL,
    content: @Composable () -> Unit
) {
    val scheme = remember(appTheme, darkTheme) { soundFlowColorScheme(appTheme, darkTheme) }
    val quality = remember(darkTheme) {
        if (darkTheme) SoundFlowColors(androidx.compose.ui.graphics.Color(0xFFFFD700), androidx.compose.ui.graphics.Color(0xFF1A1400))
        else SoundFlowColors(androidx.compose.ui.graphics.Color(0xFFB8860B), contrastingContent(androidx.compose.ui.graphics.Color(0xFFB8860B)))
    }
    MaterialTheme(colorScheme = scheme, typography = Typography,
        shapes = SoundFlowShapes,
        content = { CompositionLocalProvider(LocalContentColor provides scheme.onBackground, LocalSoundFlowColors provides quality) { content() } })
}
