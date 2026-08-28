package com.pixeldesk.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.pixeldesk.ui.theme.PixelBorder
import com.pixeldesk.ui.theme.PixelGreen
import com.pixeldesk.ui.theme.PixelTextPrimary
import com.pixeldesk.ui.theme.PixelTextSecondary

@Composable
fun RetroSlider(label: String, valuePercentText: String, progress: Float, onProgressChange: (Float) -> Unit, modifier: Modifier = Modifier, blockCount: Int = 20) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.weight(1f).height(22.dp).pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    onProgressChange((down.position.x / size.width).coerceIn(0f, 1f))
                    drag(down.id) { change ->
                        onProgressChange((change.position.x / size.width).coerceIn(0f, 1f))
                        change.consume()
                    }
                }
            }) {
                val blockWidth = size.width / blockCount
                val filledBlocks = (progress * blockCount).toInt().coerceIn(0, blockCount)
                for (i in 0 until blockCount) {
                    drawRect(if (i < filledBlocks) PixelGreen else PixelBorder, Offset(i * blockWidth + 1.5f, 0f), Size((blockWidth - 3f).coerceAtLeast(1f), size.height))
                }
            }
            Spacer(Modifier.width(14.dp))
            Text(valuePercentText, style = MaterialTheme.typography.bodyLarge, color = PixelTextPrimary, modifier = Modifier.width(48.dp))
        }
    }
}
