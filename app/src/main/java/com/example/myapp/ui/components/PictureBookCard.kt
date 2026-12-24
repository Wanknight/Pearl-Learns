package com.example.myapp.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.LocalAnimationsEnabled
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont

enum class CardSize(
    val minHeight: Dp,
    val cornerRadius: Dp,
    val contentPadding: Dp,
    val dogEarSize: Dp
) {
    LARGE(
        minHeight = 120.dp,
        cornerRadius = 24.dp,
        contentPadding = 20.dp,
        dogEarSize = 18.dp
    ),
    MEDIUM(
        minHeight = 88.dp,
        cornerRadius = 20.dp,
        contentPadding = 16.dp,
        dogEarSize = 15.dp
    ),
    SMALL(
        minHeight = 72.dp,
        cornerRadius = 16.dp,
        contentPadding = 12.dp,
        dogEarSize = 12.dp
    )
}

@Composable
fun PictureBookBaseCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    size: CardSize = CardSize.MEDIUM,
    paperColor: Color = PictureBookUiConstants.CARD_SURFACE,
    showDogEar: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val animationsEnabled = LocalAnimationsEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressOffset by animateFloatAsState(
        targetValue = if (isPressed && onClick != null && animationsEnabled) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "origami_card_press"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = size.minHeight)
            .graphicsLayer {
                translationY = pressOffset * 2.dp.toPx()
                val s = 1f - pressOffset * 0.015f
                scaleX = s
                scaleY = s
            }
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = {
                            SoundEffectManager.playFlip(context)
                            onClick()
                        }
                    )
                } else {
                    Modifier
                }
            )
            .drawWithCache {
                val r = size.cornerRadius.toPx()
                val fold = if (showDogEar) size.dogEarSize.toPx() else 0f
                val lip = 2.5.dp.toPx()
                val stitchInset = 5.5.dp.toPx()
                val dash = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 4.5.dp.toPx()), 0f)
                val w = this.size.width
                val h = this.size.height

                val sheetPath = buildOrigamiSheetPath(w, h, r, fold)
                val flapPath = Path().apply {
                    if (fold > 0f) {
                        moveTo(w - fold, 0f)
                        lineTo(w - fold, fold - 1.dp.toPx())
                        quadraticBezierTo(w - fold, fold, w - fold + 1.dp.toPx(), fold)
                        lineTo(w, fold)
                        close()
                    }
                }

                onDrawWithContent {
                    translate(left = 1.dp.toPx(), top = 3.5.dp.toPx()) {
                        drawPath(sheetPath, CraftedPalette.UmberShadow.copy(alpha = 0.11f))
                    }
                    translate(left = 0f, top = lip) {
                        drawPath(sheetPath, CraftedPalette.PaperFoldBack)
                    }
                    drawPath(sheetPath, paperColor)

                    drawContent()

                    val stitchWidth = (w - stitchInset * 2f - fold * 0.35f).coerceAtLeast(0f)
                    val stitchHeight = (h - stitchInset * 2f).coerceAtLeast(0f)
                    drawRoundRect(
                        color = PictureBookUiConstants.STROKE_COLOR.copy(alpha = 0.42f),
                        topLeft = Offset(stitchInset, stitchInset),
                        size = Size(stitchWidth, stitchHeight),
                        cornerRadius = CornerRadius((r - stitchInset).coerceAtLeast(4f)),
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = dash
                        )
                    )

                    if (fold > 0f) {
                        translate(left = -1.5.dp.toPx(), top = 2.dp.toPx()) {
                            drawPath(flapPath, CraftedPalette.UmberShadow.copy(alpha = 0.15f))
                        }
                        drawPath(flapPath, CraftedPalette.PaperFoldBack)
                    }
                }
            }
            .padding(size.contentPadding),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

private fun buildOrigamiSheetPath(width: Float, height: Float, radius: Float, fold: Float): Path {
    val r = radius.coerceAtMost(minOf(width, height) / 2f)
    return Path().apply {
        moveTo(r, 0f)
        if (fold > 0f) {
            lineTo((width - fold).coerceAtLeast(r), 0f)
            lineTo(width, fold.coerceAtMost(height - r))
        } else {
            lineTo(width - r, 0f)
            arcTo(Rect(width - 2 * r, 0f, width, 2 * r), -90f, 90f, false)
        }
        lineTo(width, height - r)
        arcTo(Rect(width - 2 * r, height - 2 * r, width, height), 0f, 90f, false)
        lineTo(r, height)
        arcTo(Rect(0f, height - 2 * r, 2 * r, height), 90f, 90f, false)
        lineTo(0f, r)
        arcTo(Rect(0f, 0f, 2 * r, 2 * r), 180f, 90f, false)
        close()
    }
}

@Composable
fun PictureBookCard(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    subtitle: String? = null,
    size: CardSize = CardSize.MEDIUM,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    PictureBookBaseCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        size = size
    ) {
        Column(
            horizontalAlignment = Alignment.Start,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = title,
                fontSize = when (size) {
                    CardSize.LARGE -> 22.sp
                    CardSize.MEDIUM -> 20.sp
                    CardSize.SMALL -> 18.sp
                },
                fontWeight = FontWeight.Bold,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = PearlDisplayFont,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            subtitle?.let {
                Text(
                    text = it,
                    fontSize = when (size) {
                        CardSize.LARGE -> 17.sp
                        CardSize.MEDIUM -> 16.sp
                        CardSize.SMALL -> 14.sp
                    },
                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                    fontFamily = PearlBodyFont,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            content?.invoke(this)
        }
    }
}
