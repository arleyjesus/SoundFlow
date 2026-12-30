package com.example.comarleyaetheraudio.ui.theme

import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.*
import androidx.compose.ui.unit.dp

/** A single 24-unit stroke grid, with a pulse cut into the home and library glyphs. */
object PrismIcons {
    private fun glyph(name: String, data: String, solid: Boolean = false) =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            val ink = SolidColor(Color.Black)
            addPath(PathParser().parsePathString(data).toNodes(),
                fill = if (solid) ink else null, stroke = ink, strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        }.build()
    val Home = glyph("PulseHome", "M3 11L12 3L21 11V18Q21 21 18 21H6Q3 21 3 18ZM7 15H9L11 11L13 17L15 14H17")
    val Library = glyph("Shelves", "M3 5V20M7 3V20M11 7V20M15 5L21 19L18 20L12 6Z")
    val Search = glyph("Lens", "M16 16L21 21M18 10.5A7.5 7.5 0 1 1 3 10.5A7.5 7.5 0 1 1 18 10.5M7 11Q7 7.5 10 7")
    val Profile = glyph("Listener", "M8 8A4 4 0 1 0 16 8A4 4 0 1 0 8 8M3 20Q4 15 12 15Q20 15 21 20ZM4 9Q4 2 12 2Q20 2 20 9V11M4 9V11")
    val Play = glyph("FacetPlay", "M6 5Q6 2 9 4L20 11Q21.5 12 20 13L9 20Q6 22 6 19Z", true)
    val Pause = glyph("FacetPause", "M6 5L9.5 4V19L6 20ZM14.5 5L18 4V19L14.5 20Z", true)
    val Next = glyph("CueNext", "M5 6L15 12L5 18ZM19 5V19", true)
    val Prev = glyph("CuePrev", "M19 6L9 12L19 18ZM5 5V19", true)
    val Queue = glyph("Sequence", "M3 5H21M3 11H14M3 17H10M15 14L21 17.5L15 21Z")
    val Mark = glyph("SoundFlow", "M2 12H5L7 8L10 17L12 5L15 13L17 9L19 12H22M7 19Q12 24 17 18M7 5Q12 0 17 5")
}
