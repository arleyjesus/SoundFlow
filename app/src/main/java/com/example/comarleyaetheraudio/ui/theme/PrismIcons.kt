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
    val Mark = glyph("SoundFlow", "M20 4H10C4 4 2 10 7 13L10 14L13 11L9 9Q8 8 10 8H17ZM4 20H14C20 20 22 14 17 11L14 10L11 13L15 15Q16 16 14 16H7Z", true)
    val Folder = glyph("Crate", "M3 6Q3 4 5 4H10L13 7H19Q21 7 21 9V18Q21 20 19 20H5Q3 20 3 18ZM3 10H21")
    val Mix = glyph("Mix", "M4 3V13M4 17V21M12 3V6M12 10V21M20 3V12M20 16V21M2 15H6M10 8H14M18 14H22")
    val Settings = glyph("Dial", "M12 2L20 6V17L12 22L4 17V6ZM8 12A4 4 0 1 0 16 12A4 4 0 1 0 8 12")
    val Album = glyph("Record", "M2 12A10 10 0 1 1 22 12A10 10 0 1 1 2 12M9.5 12A2.5 2.5 0 1 1 14.5 12A2.5 2.5 0 1 1 9.5 12M6 12Q6 7 11 6")
    val Artist = glyph("Mic", "M8 6A4 4 0 0 1 16 6V11A4 4 0 0 1 8 11ZM5 10Q5 18 12 18Q19 18 19 10M12 18V22M9 22H15")
    val Repeat = glyph("Loop", "M3 13V10Q3 6 7 6H20L17 3M20 6L17 9M21 11V14Q21 18 17 18H4L7 21M4 18L7 15")
}
