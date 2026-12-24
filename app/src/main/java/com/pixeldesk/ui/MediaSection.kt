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

/**
 * Bloco de mídia — interface visual para o que já está tocando no Spotify (via Web API),
 * nunca um player próprio. Não desenha nada se [media] não estiver disponível
 * (NO_MEDIA), então o dashboard volta à aparência normal sozinho — exceto pelos estados
 * LOADING/ERROR, tratados explicitamente para nunca deixar a tela "pela metade".
 *
 * 0.6 FIX: a capa agora é carregada por URL via Coil (cache/crossfade prontos da própria
 * biblioteca), não mais um Bitmap pré-processado — estabilidade em primeiro lugar, como
 * pedido; o tratamento pixel-art da artwork fica para uma versão futura.
 *
 * [compact] = true para o modo REPOUSO: só capa + título + artista + posição, sem
 * controles nem barra de progresso.
 */
@Composable
fun MediaSection(
    media: MediaPlaybackState,
    nowMillis: Long,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onOpenSource: () -> Unit,
    compact: Boolean = false,
    artworkSize: Dp = if (compact) 44.dp else 58.dp,
    modifier: Modifier = Modifier
) {
    when (media.status) {
        MediaPlaybackStatus.NO_MEDIA -> {
            if (!compact && media.message != null) {
                Text(media.message, modifier.clickable(onClick = onOpenSource),
                    color = PixelTextSecondary, textAlign = TextAlign.Center)
            }
            return
        }

        MediaPlaybackStatus.LOADING -> {
            if (compact) return
            Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("SPOTIFY", style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
                Spacer(Modifier.height(6.dp))
                Text("CARREGANDO...", style = MaterialTheme.typography.bodyLarge, color = PixelTextSecondary)
            }
            return
        }

        MediaPlaybackStatus.ERROR -> {
            if (compact) return
            Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("SPOTIFY", style = MaterialTheme.typography.labelSmall, color = PixelRed)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = media.message ?: "MÍDIA TEMPORARIAMENTE INDISPONÍVEL",
                    style = MaterialTheme.typography.bodyLarge,
                    color = PixelTextSecondary,
                    textAlign = TextAlign.Center
                )
            }
            return
        }

        MediaPlaybackStatus.PLAYING, MediaPlaybackStatus.PAUSED -> Unit
    }

    val position = computeLivePosition(media, nowMillis)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = !compact) { onOpenSource() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!compact) {
            Text(if (media.isPlaying) "SPOTIFY · TOCANDO" else "SPOTIFY · PAUSADO",
                style = MaterialTheme.typography.labelSmall, color = PixelAmber)
            Spacer(Modifier.height(6.dp))
        }
        MediaArtwork(artworkUrl = media.artworkUrl, size = artworkSize)

        Spacer(Modifier.height(if (compact) 6.dp else 12.dp))

        Text(
            text = media.title ?: "MÍDIA DESCONHECIDA",
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
            color = PixelTextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (!media.artist.isNullOrBlank()) {
            Text(
                text = media.artist,
                style = MaterialTheme.typography.labelSmall,
                color = PixelTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (!compact) {
            Spacer(Modifier.height(8.dp))
            MediaProgressBar(position = position, duration = media.durationMillis)

            Spacer(Modifier.height(8.dp))
            media.message?.let { Text(it, color = PixelRed) }
            Row {
                RetroTextAction(text = "◀◀", color = PixelTextSecondary, onClick = onPrevious)
                Spacer(Modifier.width(28.dp))
                RetroTextAction(
                    text = if (media.isPlaying) "Ⅱ" else "▶",
                    color = PixelAmber,
                    onClick = onPlayPause
                )
                Spacer(Modifier.width(28.dp))
                RetroTextAction(text = "▶▶", color = PixelTextSecondary, onClick = onNext)
            }
        } else {
            Spacer(Modifier.height(4.dp))
            Text(
                text = formatMediaTime(position),
                style = MaterialTheme.typography.labelSmall,
                color = PixelTextSecondary
            )
        }
    }
}

/** Uma única linha para o modo REPOUSO em paisagem: sem capa, sem controles. */
@Composable
fun MediaMiniLine(media: MediaPlaybackState, nowMillis: Long) {
    if (!media.isAvailable) return
    val position = computeLivePosition(media, nowMillis)

    Text(
        text = "${media.title ?: "MÍDIA DESCONHECIDA"} ${formatMediaTime(position)}",
        style = MaterialTheme.typography.bodyLarge,
        color = PixelTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun MediaProgressBar(position: Long, duration: Long, modifier: Modifier = Modifier) {
    val progress = if (duration > 0L) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f

    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        Text(formatMediaTime(position), style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
        Spacer(Modifier.width(10.dp))
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(4.dp)
        ) {
            drawRect(color = PixelBorder, size = size)
            drawRect(color = PixelAmber, size = Size(size.width * progress, size.height))
        }
        Spacer(Modifier.width(10.dp))
        Text(formatMediaTime(duration), style = MaterialTheme.typography.labelSmall, color = PixelTextSecondary)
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
    Canvas(modifier = modifier) {
        val cell = size.width / 8
        PLACEHOLDER_PATTERN.forEachIndexed { row, line ->
            line.forEachIndexed { col, char ->
                if (char == '1') {
                    drawRect(
                        color = PixelBorder,
                        topLeft = Offset(col * cell, row * cell),
                        size = Size(cell, cell)
                    )
                }
            }
        }
    }
}
