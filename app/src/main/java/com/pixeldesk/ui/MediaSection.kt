package com.pixeldesk.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import com.pixeldesk.media.MediaPlaybackState
import com.pixeldesk.media.MediaPlaybackStatus
import com.pixeldesk.media.computeLivePosition
import com.pixeldesk.media.formatMediaTime
import com.pixeldesk.ui.theme.PixelAmber
import com.pixeldesk.ui.theme.PixelBorder
import com.pixeldesk.ui.theme.PixelRed
import com.pixeldesk.ui.theme.PixelTextPrimary
import com.pixeldesk.ui.theme.PixelTextSecondary

import androidx.compose.foundation.layout.*
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape

@Composable
internal fun MediaSection(
    media: MediaPlaybackState, nowMillis: Long,
    onPlayPause: () -> Unit, onNext: () -> Unit, onPrevious: () -> Unit,
    onOpenSource: () -> Unit, compact: Boolean, wide: Boolean
) {
    if (!media.isAvailable) {
        val message = media.message ?: if (media.status == MediaPlaybackStatus.LOADING)
            "CARREGANDO..." else "MÍDIA TEMPORARIAMENTE INDISPONÍVEL"
        Row(Modifier.fillMaxWidth().height(54.dp).clickable(enabled = !compact, onClick = onOpenSource),
            verticalAlignment = Alignment.CenterVertically) {
            Text(message, color = PixelTextSecondary, style = MaterialTheme.typography.bodyMedium,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        return
    }
    val position = computeLivePosition(media, nowMillis)
    val progress = (position.toFloat() / media.durationMillis.coerceAtLeast(1)).coerceIn(0f, 1f)
    val controls: @Composable () -> Unit = {
        if (!compact) {
            Action("◀◀", "Faixa anterior", onPrevious)
            Action(if (media.isPlaying) "Ⅱ" else "▶", if (media.isPlaying) "Pausar música" else "Retomar música", onPlayPause)
            Action("▶▶", "Próxima faixa", onNext)
        }
    }
    val bar: @Composable () -> Unit = {
        Row(Modifier.width(if (wide) 162.dp else 142.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            DeskText(formatMediaTime(position), points = 10, color = PixelTextSecondary)
            Segments(progress, Modifier.weight(1f).height(10.dp), 22)
            DeskText(formatMediaTime(media.durationMillis), points = 10, color = PixelTextSecondary)
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(76.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clickable(enabled = !compact, onClick = onOpenSource),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(6.dp))) { MediaArtwork(media.artworkUrl, 54.dp) }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    DeskText(if (media.isPlaying) "SPOTIFY  ·  TOCANDO" else "SPOTIFY  ·  PAUSADO", points = 10, color = PixelAmber)
                    DeskText(media.title ?: "MÍDIA DESCONHECIDA", points = 15)
                    DeskText(media.message ?: media.artist.orEmpty(), points = 12,
                        color = if (media.message == null) PixelTextSecondary else PixelRed)
                }
            }
            if (wide) {
                bar()
                Spacer(Modifier.width(8.dp))
                controls()
            }
        }
        if (!wide) Row(Modifier.fillMaxWidth().height(42.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center) {
            bar()
            Spacer(Modifier.weight(1f))
            controls()
        }
    }
}

// Dessatura a capa (ColorMatrix com saturação baixa) para ficar mais discreta/monocromática,
// sem processamento pesado — é um ColorFilter aplicado no desenho, não um recálculo de
// bitmap a cada frame. Mantém a estabilidade em primeiro lugar (a transformação pixel-art
// "de verdade" fica para uma versão futura, quando estiver madura, como pedido
// explicitamente nesta correção).
private val desaturateFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.15f) })

/**
 * Mostra a artwork carregada por URL via Coil — com cache e crossfade prontos da própria
 * biblioteca. Sem URL disponível, em carregamento, ou em caso de erro, cai no ícone
 * pixel art padrão do sistema (via `SubcomposeAsyncImage`, que permite compor de acordo
 * com o estado real do carregamento) — nunca deixa um espaço vazio ou quebrado na tela.
 */
@Composable
private fun MediaArtwork(artworkUrl: String?, size: Dp) {
    if (artworkUrl.isNullOrBlank()) {
        MediaPlaceholderIcon(modifier = Modifier.size(size))
        return
    }

    SubcomposeAsyncImage(
        model = artworkUrl,
        contentDescription = null,
        modifier = Modifier.size(size)
    ) {
        when (painter.state) {
            is AsyncImagePainter.State.Success -> Image(
                painter = painter,
                contentDescription = null,
                colorFilter = desaturateFilter,
                modifier = Modifier.size(size)
            )
            else -> MediaPlaceholderIcon(modifier = Modifier.size(size))
        }
    }
}

// Grade 8x8 lembrando uma nota musical estilizada — mesmo princípio do WeatherIcon:
// pixel art desenhada à mão, sem emoji, sem assets externos. Usada quando não há
// artwork disponível.
private val PLACEHOLDER_PATTERN = listOf(
    "00001100",
    "00001100",
    "00001100",
    "00001100",
    "00111100",
    "01111100",
    "11111000",
    "01110000"
)

@Composable
private fun MediaPlaceholderIcon(modifier: Modifier = Modifier) {
    val border = PixelBorder
    Canvas(modifier = modifier) {
        val cell = size.width / 8
        PLACEHOLDER_PATTERN.forEachIndexed { row, line ->
            line.forEachIndexed { col, char ->
                if (char == '1') {
                    drawRect(
                        color = border,
                        topLeft = Offset(col * cell, row * cell),
                        size = Size(cell, cell)
                    )
                }
            }
        }
    }
}
