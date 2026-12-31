package com.example.myapp.farm

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.myapp.ui.theme.CraftedPalette
import kotlin.math.cos
import kotlin.math.sin

/**
 * 可复用纸偶剧场特效（纯 Canvas，0 KB 资产开销）：
 * 1. LeafPuffOverlay：拍/点草丛时飞出 6 片手工剪纸小绿叶；
 * 2. PondRippleOverlay：小鸭扑通跳进池塘时荡开柔和纸感蓝白水波纹；
 * 3. SparklePopOverlay：答对/互动弹出的彩纸星星颗粒。
 */
@Composable
fun LeafPuffOverlay(
    trigger: Int,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger <= 0) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 620, easing = EaseOutCubic))
    }
    val p = progress.value
    if (trigger <= 0 || p <= 0f || p >= 1f) return
    val leafPath = remember { Path() }
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height * 0.45f
        val spread = size.minDimension * 0.52f
        val angles = listOf(-145.0, -110.0, -70.0, -35.0, 20.0, 160.0)
        angles.forEachIndexed { idx, deg ->
            val rad = Math.toRadians(deg)
            val dist = spread * p * (0.75f + (idx % 2) * 0.25f)
            val x = cx + (cos(rad) * dist).toFloat()
            val y = cy + (sin(rad) * dist).toFloat() + (p * p * 36.dp.toPx())
            val s = 9.dp.toPx() * (1f - p * 0.35f)
            val alpha = (1f - p).coerceIn(0f, 1f)
            rotate(degrees = (idx * 35f + p * 120f), pivot = Offset(x, y)) {
                leafPath.reset()
                leafPath.moveTo(x - s, y)
                leafPath.quadraticBezierTo(x, y - s * 0.9f, x + s, y)
                leafPath.quadraticBezierTo(x, y + s * 0.9f, x - s, y)
                leafPath.close()
                drawPath(
                    path = leafPath,
                    color = (if (idx % 2 == 0) CraftedPalette.MintFelt else CraftedPalette.InkSuccessForest).copy(alpha = alpha)
                )
            }
        }
    }
}

@Composable
fun PondRippleOverlay(
    trigger: Int,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger <= 0) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 1200, easing = EaseInOutSine))
    }
    val p = progress.value
    if (trigger <= 0 || p <= 0f || p >= 1f) return
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height * 0.56f
        val maxRx = size.width * 0.44f
        val maxRy = size.height * 0.32f
        listOf(0f, 0.28f).forEach { delay ->
            val t = ((p - delay) / (1f - delay)).coerceIn(0f, 1f)
            if (t > 0f && t < 1f) {
                drawOval(
                    color = CraftedPalette.PaperSheetWarm.copy(alpha = (1f - t) * 0.85f),
                    topLeft = Offset(cx - maxRx * t, cy - maxRy * t),
                    size = androidx.compose.ui.geometry.Size(maxRx * 2f * t, maxRy * 2f * t),
                    style = Stroke(width = 3.dp.toPx() * (1f - t * 0.5f))
                )
            }
        }
    }
}
