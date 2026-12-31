package com.example.comarleyaetheraudio.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** SoundFlow line icons: shared geometry, cached vectors, no bitmap or network assets. */
object SoundFlowIcons {
    private fun glyph(name: String, filled: Boolean = false, draw: PathBuilder.() -> Unit) = ImageVector.Builder(
        name, 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = if (filled) SolidColor(Color.Black) else null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) { draw() }
    }.build()
    val Home get() = PrismIcons.Home
    val Library get() = PrismIcons.Library
    val Search get() = PrismIcons.Search
    val Profile get() = PrismIcons.Profile
    val Play get() = PrismIcons.Play
    val Pause get() = PrismIcons.Pause
    val Next get() = PrismIcons.Next
    val Previous get() = PrismIcons.Prev
    val Shuffle get() = PrismIcons.Shuffle
    val Lyrics get() = PrismIcons.Lyrics
    val Timer get() = PrismIcons.Timer
    val Favorite by lazy { glyph("FlowFavorite") {
        moveTo(12f,21f); curveTo(9f,18f,2f,13f,2f,8f); curveTo(2f,2f,9f,1f,12f,7f)
        curveTo(15f,1f,22f,2f,22f,8f); curveTo(22f,13f,15f,18f,12f,21f); close()
    } }
    val FavoriteSelected by lazy { glyph("FlowFavoriteSelected", filled = true) {
        moveTo(12f,21f); curveTo(9f,18f,2f,13f,2f,8f); curveTo(2f,2f,9f,1f,12f,7f)
        curveTo(15f,1f,22f,2f,22f,8f); curveTo(22f,13f,15f,18f,12f,21f); close()
    } }
    val Info get() = PrismIcons.Info
    val Edit by lazy { glyph("FlowEdit") {
        moveTo(4f,15f); lineTo(15f,4f); lineTo(20f,9f); lineTo(9f,20f); lineTo(3f,21f); close()
        moveTo(12f,7f); lineTo(17f,12f); moveTo(14f,21f); lineTo(21f,21f)
    } }
    val Music by lazy { glyph("FlowMusic") {
        moveTo(10f,17f); lineTo(10f,5f); lineTo(21f,3f); lineTo(21f,15f)
        moveTo(10f,17f); curveTo(10f,23f,2f,23f,2f,18f); curveTo(2f,14f,10f,13f,10f,17f)
        moveTo(21f,15f); curveTo(21f,21f,13f,21f,13f,16f); curveTo(13f,12f,21f,11f,21f,15f)
    } }
    val SmartDJ by lazy { glyph("FlowSmartDJ") {
        moveTo(3f,12f); lineTo(3f,17f); moveTo(7f,7f); lineTo(7f,20f)
        moveTo(11f,10f); lineTo(11f,18f); moveTo(15f,13f); lineTo(15f,17f)
        moveTo(18f,2f); lineTo(19.5f,6.5f); lineTo(23f,8f); lineTo(19.5f,9.5f)
        lineTo(18f,14f); lineTo(16.5f,9.5f); lineTo(13f,8f); lineTo(16.5f,6.5f); close()
    } }
    val Rewind by lazy { glyph("FlowRewind") {
        moveTo(10f,5f); lineTo(3f,12f); lineTo(10f,19f)
        moveTo(20f,5f); lineTo(13f,12f); lineTo(20f,19f)
    } }
    val Forward by lazy { glyph("FlowForward") {
        moveTo(4f,5f); lineTo(11f,12f); lineTo(4f,19f)
        moveTo(14f,5f); lineTo(21f,12f); lineTo(14f,19f)
    } }
    val More by lazy { glyph("FlowMore") {
        moveTo(5f,12f); lineTo(5.1f,12f); moveTo(12f,12f); lineTo(12.1f,12f); moveTo(19f,12f); lineTo(19.1f,12f)
    } }
    val Back by lazy { glyph("FlowBack") {
        moveTo(11f,4f); lineTo(3f,12f); lineTo(11f,20f); moveTo(3f,12f); lineTo(21f,12f)
    } }
    val Playlist get() = PrismIcons.Queue
}
