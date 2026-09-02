package com.pixeldesk.media

import android.graphics.Bitmap

/**
 * Transforma a artwork original em uma versão pixelada/monocromática, no espírito
 * e-reader/dot-matrix do PixelDesk — sem destruir a imagem a ponto de ficar
 * irreconhecível (requisito: "a capa deve continuar reconhecível").
 *
 * Processamento leve, pensado para o Galaxy A11: reduz para uma grade pequena primeiro
 * (isso já faz a média de cor por bloco, sem nenhum loop custoso), aplica um dithering
 * ordenado (matriz de Bayer 4x4, técnica clássica e barata) e pinta o resultado com as
 * duas cores do sistema. Roda uma única vez por artwork nova — quem chama ([MediaRepository])
 * decide quando invocar, nunca por frame.
 */
object ArtworkProcessor {

    private const val GRID = 16

    // Paleta do sistema (mesmos valores de ui/theme/Color.kt) — duplicados aqui de
    // propósito para este objeto não depender de código de UI/Compose.
    private const val LIGHT_PIXEL = 0xFFD7D7C8.toInt() // PixelTextPrimary
    private const val DARK_PIXEL = 0xFF111313.toInt()  // PixelBackground

    // Matriz de Bayer 4x4 clássica, normalizada para 0..1.
    private val BAYER_4X4: Array<DoubleArray> = arrayOf(
        doubleArrayOf(0.0, 8.0, 2.0, 10.0),
        doubleArrayOf(12.0, 4.0, 14.0, 6.0),
        doubleArrayOf(3.0, 11.0, 1.0, 9.0),
        doubleArrayOf(15.0, 7.0, 13.0, 5.0)
    ).map { row -> row.map { (it + 0.5) / 16.0 }.toDoubleArray() }.toTypedArray()

    fun process(source: Bitmap): Bitmap {
        val small = Bitmap.createScaledBitmap(source, GRID, GRID, true)
        val output = Bitmap.createBitmap(GRID, GRID, Bitmap.Config.ARGB_8888)

        for (y in 0 until GRID) {
            for (x in 0 until GRID) {
                val pixel = small.getPixel(x, y)
                val gray = grayscale(pixel)
                val threshold = BAYER_4X4[y % 4][x % 4]
                output.setPixel(x, y, if (gray > threshold) LIGHT_PIXEL else DARK_PIXEL)
            }
        }

        if (small !== source) small.recycle()
        return output
    }

    private fun grayscale(pixel: Int): Double {
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        return (r * 0.299 + g * 0.587 + b * 0.114) / 255.0
    }
}
