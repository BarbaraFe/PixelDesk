package com.pixeldesk.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.pixeldesk.ui.theme.PixelAmber
import com.pixeldesk.ui.theme.PixelTextPrimary

// One five-bit row per scan line. All four digits share the same cell size.
private val digits = arrayOf(
    intArrayOf(14,17,19,21,25,17,14),
    intArrayOf(4,12,4,4,4,4,14),
    intArrayOf(14,17,1,2,4,8,31),
    intArrayOf(30,1,1,14,1,1,30),
    intArrayOf(2,6,10,18,31,2,2),
    intArrayOf(31,16,16,30,1,1,30),
    intArrayOf(14,16,16,30,17,17,14),
    intArrayOf(31,1,2,4,8,8,8),
    intArrayOf(14,17,17,14,17,17,14),
    intArrayOf(14,17,17,15,1,1,14)
)

@Composable
internal fun PixelClock(time: String, modifier: Modifier = Modifier) {
    val accent = PixelAmber
    val ink = PixelTextPrimary
    Canvas(modifier.widthIn(max = 320.dp).fillMaxWidth().aspectRatio(25f / 7)
        .semantics { text = AnnotatedString(time) }) {
        val cell = minOf(size.width / 25, size.height / 7)
        val dot = Size(cell * .92f, cell * .92f)
        var x = 0
        for (c in time) {
            if (c == ':') {
                for (y in listOf(2, 4)) drawRect(accent, Offset(cell * x, cell * y), dot)
                x += 2
            } else {
                val rows = digits[c.digitToInt()]
                rows.forEachIndexed { y, bits ->
                    for (i in 0..4) if ((bits and (16 shr i)) != 0)
                        drawRect(ink, Offset((x + i) * cell, y * cell), dot)
                }
                x += 6
            }
        }
    }
}
