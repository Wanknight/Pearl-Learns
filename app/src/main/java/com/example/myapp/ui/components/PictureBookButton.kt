package com.example.myapp.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.LocalAnimationsEnabled
import com.example.myapp.ui.theme.PearlDisplayFont

private val CachedFeltStitchDash = PathEffect.dashPathEffect(floatArrayOf(11f, 6f), 0f)

enum class ButtonSize(
    val minHeight: Dp,
    val minWidth: Dp,
    val fontSize: androidx.compose.ui.unit.TextUnit,
    val cornerRadius: Dp,
    val horizontalPadding: Dp
) {
    LARGE(
        minHeight = 76.dp,
        minWidth = 260.dp,
        fontSize = 24.sp,
        cornerRadius = 38.dp,
        horizontalPadding = 24.dp
    ),
    MEDIUM(
        minHeight = 60.dp,
        minWidth = 140.dp,
        fontSize = 19.sp,
        cornerRadius = 30.dp,
        horizontalPadding = 16.dp
    ),
    SMALL(
        minHeight = 52.dp,
        minWidth = 112.dp,
        fontSize = 16.sp,
        cornerRadius = 26.dp,
        horizontalPadding = 12.dp
    )
}

@Composable
fun PictureBookButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconPainter: Painter? = null,
    bgColor: Color = PictureBookUiConstants.PRIMARY_COLOR,
    size: ButtonSize = ButtonSize.MEDIUM,
    enabled: Boolean = true,
    playDefaultSound: Boolean = true
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val animationsEnabled = LocalAnimationsEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressFraction by animateFloatAsState(
        targetValue = if (isPressed && enabled && animationsEnabled) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = 560f
        ),
        label = "felt_button_press"
    )

    val surfaceColor = if (enabled) bgColor else lerp(bgColor, CraftedPalette.PaperFoldBack, 0.45f)
    val lipColor = lerp(surfaceColor, CraftedPalette.InkPrimary, 0.24f)
    val contentColor = if (surfaceColor.luminance() < 0.20f) {
        CraftedPalette.InkOnHero
    } else {
        PictureBookUiConstants.TEXT_COLOR
    }

    Box(
        modifier = modifier
            .defaultMinSize(
                minWidth = size.minWidth,
                minHeight = size.minHeight
            )
            .graphicsLayer {
                scaleX = 1f + pressFraction * 0.014f
                scaleY = 1f - pressFraction * 0.026f
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (playDefaultSound) {
                        SoundEffectManager.playTap(context)
                    }
                    onClick()
                }
            )
            .drawBehind {
                drawFeltButtonLayers(
                    surfaceColor = surfaceColor,
                    lipColor = lipColor,
                    stitchColor = contentColor.copy(alpha = 0.42f),
                    pressFraction = pressFraction,
                    cornerRadius = size.cornerRadius
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .graphicsLayer {
                    translationY = pressFraction * 3.dp.toPx()
                }
                .padding(horizontal = size.horizontalPadding, vertical = 10.dp)
        ) {
            iconPainter?.let {
                Icon(
                    painter = it,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                    tint = contentColor
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                fontSize = size.fontSize,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                fontFamily = PearlDisplayFont,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun DrawScope.drawFeltButtonLayers(
    surfaceColor: Color,
    lipColor: Color,
    stitchColor: Color,
    pressFraction: Float,
    cornerRadius: Dp
) {
    val lipPx = 4.dp.toPx()
    val pressDownPx = pressFraction * 3.dp.toPx()
    val bodyHeight = (size.height - lipPx).coerceAtLeast(0f)
    val radius = cornerRadius.toPx()
    val stitchInset = 4.5.dp.toPx()

    drawRoundRect(
        color = CraftedPalette.UmberShadow.copy(alpha = 0.14f * (1f - pressFraction * 0.5f)),
        topLeft = Offset(0f, lipPx + 2.dp.toPx()),
        size = Size(size.width, bodyHeight),
        cornerRadius = CornerRadius(radius),
        style = Fill
    )

    drawRoundRect(
        color = lipColor,
        topLeft = Offset(0f, lipPx),
        size = Size(size.width, bodyHeight),
        cornerRadius = CornerRadius(radius),
        style = Fill
    )

    drawRoundRect(
        color = surfaceColor,
        topLeft = Offset(0f, pressDownPx),
        size = Size(size.width, bodyHeight),
        cornerRadius = CornerRadius(radius),
        style = Fill
    )

    drawRoundRect(
        color = stitchColor,
        topLeft = Offset(stitchInset, pressDownPx + stitchInset),
        size = Size(
            (size.width - stitchInset * 2f).coerceAtLeast(0f),
            (bodyHeight - stitchInset * 2f).coerceAtLeast(0f)
        ),
        cornerRadius = CornerRadius((radius - stitchInset).coerceAtLeast(4f)),
        style = Stroke(
            width = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = CachedFeltStitchDash
        )
    )
}
