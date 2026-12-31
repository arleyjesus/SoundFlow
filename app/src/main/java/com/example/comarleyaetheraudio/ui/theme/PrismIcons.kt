package com.example.comarleyaetheraudio.ui.theme

import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.*
import androidx.compose.ui.unit.dp

/** 24 dp optical grid. Rounded 1.8 dp contours, filled transport silhouettes. */
object PrismIcons {
    private fun glyph(name: String, data: String, solid: Boolean = false) =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            val ink = SolidColor(Color.Black)
            addPath(PathParser().parsePathString(data).toNodes(),
                fill = if (solid) ink else null, stroke = ink, strokeLineWidth = if (solid) .6f else 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        }.build()
    val Home = glyph("Home", "M3 10Q3 9 4 8.3L10 3.8Q12 2.3 14 3.8L20 8.3Q21 9 21 10V18Q21 21 18 21H6Q3 21 3 18ZM9 16.5H15")
    val Library = glyph("Library", "M6.5 3H17.5M6 6.5H18Q21 6.5 21 9.5V18Q21 21 18 21H6Q3 21 3 18V9.5Q3 6.5 6 6.5ZM8.4 13.75A3.6 3.6 0 1 1 15.6 13.75A3.6 3.6 0 1 1 8.4 13.75")
    val Search = glyph("Search", "M16 16L21 21M18 10.5A7.5 7.5 0 1 1 3 10.5A7.5 7.5 0 1 1 18 10.5")
    val Profile = glyph("Profile", "M8 7.5A4 4 0 1 1 16 7.5A4 4 0 1 1 8 7.5M4.5 20C4.5 12.5 19.5 12.5 19.5 20")
    val Play = glyph("Play", "M6 5.5Q6 2.8 8.5 4.2L20 10.6Q22 12 20 13.4L8.5 19.8Q6 21.2 6 18.5Z", true)
    val Pause = glyph("Pause", "M5.5 5Q5.5 4 6.5 4H9Q10 4 10 5V19Q10 20 9 20H6.5Q5.5 20 5.5 19Z M14 5Q14 4 15 4H17.5Q18.5 4 18.5 5V19Q18.5 20 17.5 20H15Q14 20 14 19Z", true)
    val Next = glyph("Next", "M4 6Q4 4 6 5L15.5 11Q17 12 15.5 13L6 19Q4 20 4 18Z M18 6Q18 4 19.5 4Q21 4 21 6V18Q21 20 19.5 20Q18 20 18 18Z", true)
    val Prev = glyph("Prev", "M20 6Q20 4 18 5L8.5 11Q7 12 8.5 13L18 19Q20 20 20 18Z M6 6Q6 4 4.5 4Q3 4 3 6V18Q3 20 4.5 20Q6 20 6 18Z", true)
    val Queue = glyph("Queue", "M3 5H21M3 11H12M3 17H10M16 12L21 16L16 20Z")
    val Folder = glyph("Crate", "M3 6Q3 4 5 4H10L13 7H19Q21 7 21 9V18Q21 20 19 20H5Q3 20 3 18ZM3 10H21")
    val Mix = glyph("Mix", "M5 3V10M5 16V21M12 3V6M12 12V21M19 3V14M19 20V21M3 13H7M10 9H14M17 17H21")
    val Settings = glyph("Settings", "M12 2.5L14 4.5L17.5 4L18.3 7.2L21 9L20 12L21 15L18.3 16.8L17.5 20L14 19.5L12 21.5L10 19.5L6.5 20L5.7 16.8L3 15L4 12L3 9L5.7 7.2L6.5 4L10 4.5ZM8.5 12A3.5 3.5 0 1 1 15.5 12A3.5 3.5 0 1 1 8.5 12")
    val Album = glyph("Record", "M2 12A10 10 0 1 1 22 12A10 10 0 1 1 2 12M9.5 12A2.5 2.5 0 1 1 14.5 12A2.5 2.5 0 1 1 9.5 12M6 12Q6 7 11 6")
    val Artist = glyph("Mic", "M8 6A4 4 0 0 1 16 6V11A4 4 0 0 1 8 11ZM5 10Q5 18 12 18Q19 18 19 10M12 18V22M9 22H15")
    val Repeat = glyph("Loop", "M3 13V10Q3 6 7 6H20L17 3M20 6L17 9M21 11V14Q21 18 17 18H4L7 21M4 18L7 15")
    val Lyrics = glyph("Lyrics", "M6 3.5H18Q21 3.5 21 6.5V14Q21 17 18 17H13L7 21V17H6Q3 17 3 14V6.5Q3 3.5 6 3.5ZM7.5 8H16.5M7.5 12.5H13")
    val Shuffle = glyph("Shuffle", "M3 6H5C10 6 13 18 18 18H21M18 15L21 18L18 21M3 18H5Q7 18 9 15M15 9Q16.5 6 18 6H21M18 3L21 6L18 9")
    val Timer = glyph("Timer", "M9 2.5H15M12 6A7.5 7.5 0 1 1 12 21A7.5 7.5 0 1 1 12 6M12 13.5L15 10.5")
    val Info = glyph("Info", "M12 3A9 9 0 1 1 12 21A9 9 0 1 1 12 3M8 11V13M12 8V16M16 10V14")
}
