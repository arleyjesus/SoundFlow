package com.example.comarleyaetheraudio.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

enum class PrismaStyle(val label: String, val detail: String) {
    FLOW("Flow", "Carátula inmersiva y reflejos de cristal"),
    HIFI("Hi-Fi", "Disco central y tipografía editorial"),
    STUDIO("Studio", "Ficha técnica y acceso a la cola"),
    ORIGINAL("Original", "Portada clásica y controles familiares")
}

/** Geometry and brushes are cached by size. The artwork supplies tint, never text color. */
fun Modifier.prismaLight(dark: Boolean, accent: Color, style: PrismaStyle) = drawWithCache {
    if (size.isEmpty()) return@drawWithCache onDrawBehind {}
    val w = size.width
    val h = size.height
    val unit = minOf(w, h * 0.77f)
    val cyan = Color(0xff55e5ff)
    val violet = Color(0xff9c7aff)
    val gold = Color(0xffffb465)
    val clear = Color.Transparent
    val white = Color.White
    val base = if (dark) Color(0xff070e1d) else Color(0xffedf5ff)
    val depth = if (dark) Color(0xff193e5b) else Color(0xffaecce5)
    val ambient = Brush.linearGradient(listOf(base, lerp(base, accent, if (dark) .10f else .055f),
        depth, base), Offset(0f, unit*.3f), Offset(w*1.2f, unit*-.12f))
    val glow = Brush.radialGradient(listOf(accent.copy(alpha = if (dark) .16f else .12f), clear),
        Offset(w*.19f,h*.7f),unit*.93f)
    val falloff = Brush.verticalGradient(listOf(clear, if (dark) Color(0xff080c16) else Color(0xfff8faff)),
        unit*.34f, h)
    val x = w - unit * if (style == PrismaStyle.STUDIO) .46f else .39f
    val y = unit * if (style == PrismaStyle.HIFI) .42f else .54f
    val a = Offset(x, y)
    val b = Offset(w - unit*.078f, -unit*.084f)
    val c = Offset(w + unit*.176f, y - unit*.018f)
    val d = Offset(x + unit*.11f, y + unit*.043f)
    val e = Offset(w + unit*.06f, -unit*.13f)
    fun facet(p: Offset, q: Offset, r: Offset, s: Offset? = null) = Path().apply {
        val points = listOfNotNull(p, q, r, s)
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x,it.y) }
        close()
    }
    val front = facet(a,b,c)
    val side = facet(a,d,e,b)
    val foot = facet(a,c,Offset(c.x,d.y),d)
    val shine = Brush.linearGradient(listOf(cyan.copy(.38f), white.copy(.06f), white.copy(.32f),
        clear, accent.copy(.21f)), a, Offset(w,y*.7f))
    val spectrum = Brush.linearGradient(listOf(cyan,white,violet,white,gold,cyan), a,b)
    val horizon = Brush.horizontalGradient(listOf(clear,cyan.copy(.22f),white.copy(.8f),gold,cyan), w*.35f,w)
    val gleam = Brush.radialGradient(listOf(white.copy(.48f),cyan.copy(.21f),clear), a,unit*.13f)
    val ray = facet(Offset(w*.12f,y+unit*.12f),Offset(w,y*.7f),Offset(w,y*.75f))
    val reflection = facet(d, Offset(w*.82f,h),Offset(w*1.17f,h))
    onDrawBehind {
        drawRect(ambient)
        drawRect(glow)
        drawPath(reflection, shine, alpha = .38f)
        drawPath(ray, horizon, alpha = .24f)
        drawPath(front, shine, alpha = .53f)
        drawPath(side, shine, alpha = .72f)
        drawPath(foot, horizon, alpha = .4f)
        drawPath(front, spectrum, alpha = .39f, style = Stroke(1.2.dp.toPx()))
        drawPath(side, spectrum, alpha = .24f, style = Stroke(.6.dp.toPx()))
        drawLine(horizon,Offset(w*.32f,y*1.03f),c,.85.dp.toPx())
        drawRect(gleam)
        drawRect(falloff)
    }
}
