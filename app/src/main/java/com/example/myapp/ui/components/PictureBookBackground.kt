package com.example.myapp.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.random.Random

@Composable
fun PictureBookBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                // 绘制米黄色背景
                drawRect(color = PictureBookUiConstants.PAPER_BACKGROUND)
                // 绘制手绘纸纹（轻微杂色+纹理）
                drawPaperTexture()
            }
    ) {
        // 内容层
        content()
    }
}

// 绘制手绘纸纹的扩展函数
private fun DrawScope.drawPaperTexture() {
    val canvasWidth = size.width
    val canvasHeight = size.height
    // 随机杂色点模拟纸纹
    repeat(5000) {
        val x = Random.nextFloat() * canvasWidth
        val y = Random.nextFloat() * canvasHeight
        val alpha = Random.nextFloat() * 0.05f // 极低透明度，模拟纸纹
        drawCircle(
            color = PictureBookUiConstants.STROKE_COLOR.copy(alpha = alpha),
            radius = 1f,
            center = Offset(x, y)
        )
    }
}