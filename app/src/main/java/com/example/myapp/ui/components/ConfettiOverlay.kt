package com.example.myapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.LocalAnimationsEnabled
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private enum class OrigamiConfettiShape {
    STAR,
    TRIANGLE,
    PAPER_SLIP
}

private data class ConfettiPiece(
    val startXFraction: Float,
    val startYOffset: Float,
    val speedPerSec: Float,
    val sizeDp: Float,
    val driftDp: Float,
    val driftPhase: Float,
    val rotationDegPerSec: Float,
    val tumbleRadPerSec: Float,
    val frontColor: Color,
    val shape: OrigamiConfettiShape
)

@Composable
fun ConfettiOverlay(
    modifier: Modifier = Modifier,
    particleCount: Int = 52,
    durationSeconds: Float = 6.5f
) {
    if (!LocalAnimationsEnabled.current) return

    val palette = remember {
        listOf(
            CraftedPalette.PeachPaper,
            CraftedPalette.SkyPaper,
            CraftedPalette.ButterTape,
            CraftedPalette.MintFelt,
            CraftedPalette.LavenderPaper,
            CraftedPalette.TerracottaHero
        )
    }

    val pieces = remember(particleCount) {
        val rnd = Random(108)
        val shapes = OrigamiConfettiShape.entries
        List(particleCount) {
            ConfettiPiece(
                startXFraction = rnd.nextFloat(),
                startYOffset = -0.1f - rnd.nextFloat() * 0.7f,
                speedPerSec = 0.20f + rnd.nextFloat() * 0.22f,
                sizeDp = 7f + rnd.nextFloat() * 6f,
                driftDp = 14f + rnd.nextFloat() * 24f,
                driftPhase = rnd.nextFloat() * 6.28f,
                rotationDegPerSec = (rnd.nextFloat() - 0.5f) * 190f,
                tumbleRadPerSec = 2.2f + rnd.nextFloat() * 3.0f,
                frontColor = palette[rnd.nextInt(palette.size)],
                shape = shapes[rnd.nextInt(shapes.size)]
            )
        }
    }

    var elapsedSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var startNanos = -1L
        while (elapsedSec < durationSeconds) {
            withFrameNanos { frameNanos ->
                if (startNanos < 0L) startNanos = frameNanos
                elapsedSec = (frameNanos - startNanos) / 1_000_000_000f
            }
        }
    }

    if (elapsedSec >= durationSeconds) return

    val reusablePath = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val globalFade = if (elapsedSec > durationSeconds - 1.2f) {
            ((durationSeconds - elapsedSec) / 1.2f).coerceIn(0f, 1f)
        } else {
            1f
        }

        pieces.forEach { piece ->
            val yFraction = piece.startYOffset + elapsedSec * piece.speedPerSec
            if (yFraction < -0.05f || yFraction > 1.05f) return@forEach
            val y = yFraction * h
            val driftPx = piece.driftDp * density
            val sizePx = piece.sizeDp * density
            val x = piece.startXFraction * w + sin(elapsedSec * 2.3f + piece.driftPhase) * driftPx
            val edgeFade = if (yFraction > 0.85f) ((1.05f - yFraction) / 0.2f).coerceIn(0f, 1f) else 1f
            val alpha = (0.94f * edgeFade * globalFade).coerceIn(0f, 1f)
            val angle = elapsedSec * piece.rotationDegPerSec

            // Double-sided 3D paper tumble: front shows colored paper, back shows warm cream reverse
            val flipCos = cos(elapsedSec * piece.tumbleRadPerSec + piece.driftPhase)
            val activeColor = if (flipCos >= 0f) piece.frontColor else CraftedPalette.PaperFoldBack
            val scaleXFactor = abs(flipCos).coerceAtLeast(0.22f)

            rotate(degrees = angle, pivot = Offset(x, y)) {
                scale(scaleX = scaleXFactor, scaleY = 1f, pivot = Offset(x, y)) {
                    reusablePath.reset()
                    when (piece.shape) {
                        OrigamiConfettiShape.TRIANGLE -> {
                            reusablePath.moveTo(x, y - sizePx * 0.55f)
                            reusablePath.lineTo(x + sizePx * 0.52f, y + sizePx * 0.45f)
                            reusablePath.lineTo(x - sizePx * 0.52f, y + sizePx * 0.45f)
                            reusablePath.close()
                        }
                        OrigamiConfettiShape.STAR -> {
                            val outer = sizePx * 0.58f
                            val inner = sizePx * 0.26f
                            for (i in 0 until 10) {
                                val rad = Math.toRadians((i * 36 - 90).toDouble())
                                val r = if (i % 2 == 0) outer else inner
                                val px = x + (r * cos(rad)).toFloat()
                                val py = y + (r * sin(rad)).toFloat()
                                if (i == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
                            }
                            reusablePath.close()
                        }
                        OrigamiConfettiShape.PAPER_SLIP -> {
                            reusablePath.moveTo(x - sizePx * 0.5f, y - sizePx * 0.32f)
                            reusablePath.lineTo(x + sizePx * 0.5f, y - sizePx * 0.22f)
                            reusablePath.lineTo(x + sizePx * 0.42f, y + sizePx * 0.32f)
                            reusablePath.lineTo(x - sizePx * 0.48f, y + sizePx * 0.24f)
                            reusablePath.close()
                        }
                    }
                    drawPath(reusablePath, activeColor.copy(alpha = alpha))
                }
            }
        }
    }
}
