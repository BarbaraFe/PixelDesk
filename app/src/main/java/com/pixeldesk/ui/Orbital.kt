package com.pixeldesk.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.pixeldesk.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

/** Minute marker orbits once per hour. Render only when the minute changes. */
@Composable
internal fun OrbitPlate(time: String) {
    val line = PixelTextSecondary
    val ink = PixelTextPrimary
    val accent = PixelAmber
    val angle = (time.takeLast(2).toIntOrNull() ?: 0) * Math.PI / 30 - Math.PI / 2
    Canvas(Modifier.fillMaxSize()) {
        val u = 1.dp.toPx()
        val w = size.width
        val h = size.height
        val radius = w * .455f
        val ry = h * .33f
        val step = 14 * u
        for (i in 1..(w / step).toInt()) for (j in 1..(h / step).toInt())
            drawCircle(line.copy(alpha = .28f), u * .52f, Offset(i * step, j * step))
        rotate(-12f) {
            for (scale in listOf(.68f, .83f, 1f)) {
                val r = radius * scale
                val y = ry * scale
                drawOval(line.copy(alpha = if (scale == 1f) .4f else .23f),
                    center - Offset(r, y), Size(2*r, 2*y), style = Stroke(.7f*u))
            }
            val dot = center + Offset(radius * cos(angle).toFloat(), ry * sin(angle).toFloat())
            drawCircle(accent.copy(alpha = .16f), 7*u, dot)
            drawCircle(accent, 3*u, dot)
            drawCircle(ink, 1.7f*u, center + Offset(-radius * .83f, 0f))
        }
        for (x in listOf(0f,w)) for (y in listOf(0f,h)) {
            drawLine(line, Offset(x,y), Offset(if (x == 0f) 9*u else w-9*u,y), 1.5f*u)
            drawLine(line, Offset(x,y), Offset(x, if (y == 0f) 9*u else h-9*u), 1.5f*u)
        }
    }
}

@Composable
internal fun Segments(value: Float, modifier: Modifier, count: Int) {
    val accent = PixelAmber
    val muted = PixelBorder
    Canvas(modifier) {
        val pitch = size.width / count
        repeat(count) { index ->
            drawRect(if (index + 1 <= count * value) accent else muted, Offset(index * pitch, 0f),
                Size(pitch * .74f, size.height))
        }
    }
}
