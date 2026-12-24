package com.example.myapp.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.PearlDisplayFont

@Composable
fun WashiTapeBadge(
    text: String,
    modifier: Modifier = Modifier,
    tapeColor: Color = CraftedPalette.ButterTape,
    inkColor: Color = CraftedPalette.InkPrimary,
    tiltDegrees: Float = -1.4f,
    fontSize: TextUnit = 14.sp
) {
    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = tiltDegrees }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val toothDepth = 3.dp.toPx()
                val teethCount = 4
                val stepY = h / teethCount

                val tapePath = Path().apply {
                    moveTo(toothDepth, 0f)
                    lineTo(w - toothDepth, 0f)
                    for (i in 0 until teethCount) {
                        val yMid = i * stepY + stepY * 0.5f
                        val yNext = (i + 1) * stepY
                        lineTo(w, yMid)
                        lineTo(w - toothDepth, yNext)
                    }
                    lineTo(toothDepth, h)
                    for (i in teethCount downTo 1) {
                        val yMid = (i - 1) * stepY + stepY * 0.5f
                        val yPrev = (i - 1) * stepY
                        lineTo(0f, yMid)
                        lineTo(toothDepth, yPrev)
                    }
                    close()
                }

                onDrawBehind {
                    translate(left = 0.5.dp.toPx(), top = 1.8.dp.toPx()) {
                        drawPath(tapePath, CraftedPalette.UmberShadow.copy(alpha = 0.12f))
                    }
                    drawPath(tapePath, tapeColor.copy(alpha = 0.90f))

                    val stripeSpacing = 9.dp.toPx()
                    var x = -h
                    while (x < w + h) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.24f),
                            start = Offset(x.coerceIn(toothDepth, w - toothDepth), 2f),
                            end = Offset((x + h * 0.6f).coerceIn(toothDepth, w - toothDepth), h - 2f),
                            strokeWidth = 1.5.dp.toPx()
                        )
                        x += stripeSpacing
                    }
                }
            }
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = PearlDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            color = inkColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
