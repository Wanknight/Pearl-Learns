package com.example.myapp.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun PictureBookButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconPainter: Painter? = null, // 可选：绘本风插画图标
    bgColor: Color = PictureBookUiConstants.PRIMARY_COLOR
) {
    val isPressed = remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed.value) 0.95f else 1f,
        animationSpec = tween(
            durationMillis = PictureBookUiConstants.ANIM_DURATION.toInt(),
            easing = LinearEasing
        )
    )

    Box(
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minHeight = PictureBookUiConstants.BUTTON_MIN_SIZE)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .drawBehind {
                // 绘制按钮背景（带笔触轮廓）
                drawPictureBookButton(bgColor, isPressed.value)
            },
        contentAlignment = Alignment.Center
    ) {
        // 按钮内容（图标+文字）
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            iconPainter?.let {
                Icon(
                    painter = it,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = PictureBookUiConstants.TEXT_COLOR
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                fontSize = PictureBookUiConstants.TEXT_MIN_SIZE,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = FontFamily.Cursive,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
    }
}

// 绘制绘本按钮的扩展函数
private fun DrawScope.drawPictureBookButton(bgColor: Color, isPressed: Boolean) {
    val rect = Rect(Offset.Zero, size)
    // 绘制按钮填充（哑光质感）
    drawRoundRect(
        color = if (isPressed) bgColor.copy(alpha = 0.8f) else bgColor,
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = CornerRadius(PictureBookUiConstants.CARD_CORNER_RADIUS.toPx()),
        style = Fill
    )
    // 绘制手绘笔触轮廓（不规则感）
    drawRoundRect(
        color = PictureBookUiConstants.STROKE_COLOR,
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = CornerRadius(PictureBookUiConstants.CARD_CORNER_RADIUS.toPx()),
        style = Stroke(
            width = PictureBookUiConstants.STROKE_WIDTH.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 5f), 0f) // 手绘虚线笔触
        )
    )
}
