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
import com.pixeldesk.ui.theme.PixelAmber
import com.pixeldesk.ui.theme.PixelTextPrimary
import com.pixeldesk.ui.theme.PixelTextSecondary

/**
 * Slider "de blocos" (████████░░░), desenhado manualmente em um Canvas em vez de usar
 * o Slider padrão do Material 3 — que tem uma aparência moderna/arredondada incompatível
 * com a estética de display retrô pedida para a 0.2.
 */
@Composable
fun RetroSlider(
    label: String,
    valuePercentText: String,
    progress: Float,
    onProgressChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    blockCount: Int = 20
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PixelTextSecondary
        )

        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            val activeColor = PixelAmber
            val trackColor = PixelBorder
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            onProgressChange((down.position.x / size.width).coerceIn(0f, 1f))
                            drag(down.id) { change ->
                                onProgressChange((change.position.x / size.width).coerceIn(0f, 1f))
                                change.consume()
                            }
                        }
                    }
            ) {
                val blockWidth = size.width / blockCount
                val filledBlocks = (progress * blockCount).toInt().coerceIn(0, blockCount)

                for (i in 0 until blockCount) {
                    val filled = i < filledBlocks
                    drawRect(
                        color = if (filled) activeColor else trackColor,
                        topLeft = Offset(i * blockWidth + 1.5f, 0f),
                        size = Size((blockWidth - 3f).coerceAtLeast(1f), size.height)
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            Text(
                text = valuePercentText,
                style = MaterialTheme.typography.bodyLarge,
                color = PixelTextPrimary,
                modifier = Modifier.width(48.dp)
            )
        }
    }
}
