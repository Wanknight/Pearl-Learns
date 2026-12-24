package com.example.myapp.runtime

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapp.ui.theme.LocalAnimationsEnabled
import kotlin.math.cos
import kotlin.math.sin

enum class ActionIllustrationType {
    NONE,
    CLAP,
    STRETCH,
    TOUCH_TOES,
    TURN_AROUND,
    SAY_HELLO,
    STAMP
}

private val OutlineColor = Color(0xFF6D4C3D)
private val BodyCream = Color(0xFFFFF6E5)
private val CheekCoral = Color(0xFFE6A897)
private val ScarfBlue = Color(0xFF97D2E6)
private val ShoeCoral = Color(0xFFE6907A)
private val MotionYellow = Color(0xFFF6C85F)
private val MotionBlue = Color(0xFF6AB8D4)
private val MotionPink = Color(0xFFE68A7A)

/**
 * 第 1 周「213.Hello Hello!」6 个核心动作的可理解动态绘本示范插画
 * 通过清晰的人物肢体姿态 + 彩色运动方向箭头 + 轻柔循环动画，让 1-3 岁宝宝和家长一眼看懂动作做法
 */
@Composable
fun Week1ActionIllustration(
    type: ActionIllustrationType,
    isPlaying: Boolean,
    size: Dp = 160.dp,
    modifier: Modifier = Modifier
) {
    val animEnabled = LocalAnimationsEnabled.current
    val phaseState: State<Float> = if (animEnabled) {
        val transition = rememberInfiniteTransition(label = "actionDemo")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (isPlaying) 950 else 1500,
                    easing = EaseInOutSine
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "actionPhase"
        )
    } else {
        remember { mutableFloatStateOf(0.5f) }
    }

    val spinState: State<Float> = if (animEnabled && type == ActionIllustrationType.TURN_AROUND) {
        val transition = rememberInfiniteTransition(label = "spinDemo")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spinAngle"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = phaseState.value
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f

            when (type) {
                ActionIllustrationType.CLAP -> drawClapPose(cx, w, h, p)
                ActionIllustrationType.STRETCH -> drawStretchPose(cx, w, h, p)
                ActionIllustrationType.TOUCH_TOES -> drawTouchToesPose(cx, w, h, p)
                ActionIllustrationType.TURN_AROUND -> drawTurnAroundPose(cx, w, h, p, spinState.value)
                ActionIllustrationType.SAY_HELLO -> drawSayHelloPose(cx, w, h, p)
                ActionIllustrationType.STAMP -> drawStampPose(cx, w, h, p)
                ActionIllustrationType.NONE -> Unit
            }
        }
    }
}

private fun DrawScope.drawCharacterHead(
    center: Offset,
    radius: Float,
    happyEyes: Boolean = false
) {
    // 头部轮廓（Q弹圆润珍珠比例）
    drawCircle(color = BodyCream, radius = radius, center = center)
    drawCircle(
        color = OutlineColor,
        radius = radius,
        center = center,
        style = Stroke(width = radius * 0.10f)
    )
    // 金黄色小星星发卡
    val starCenter = Offset(center.x + radius * 0.52f, center.y - radius * 0.68f)
    drawCircle(color = MotionYellow, radius = radius * 0.22f, center = starCenter)
    drawCircle(
        color = OutlineColor,
        radius = radius * 0.22f,
        center = starCenter,
        style = Stroke(width = radius * 0.065f)
    )
    // 软萌水彩腮红
    drawCircle(
        color = CheekCoral.copy(alpha = 0.72f),
        radius = radius * 0.21f,
        center = Offset(center.x - radius * 0.56f, center.y + radius * 0.20f)
    )
    drawCircle(
        color = CheekCoral.copy(alpha = 0.72f),
        radius = radius * 0.21f,
        center = Offset(center.x + radius * 0.56f, center.y + radius * 0.20f)
    )
    // 水汪汪大眼睛 + 白色高光点
    if (happyEyes) {
        val eyeStroke = Stroke(width = radius * 0.10f, cap = StrokeCap.Round)
        val leftArc = Path().apply {
            moveTo(center.x - radius * 0.44f, center.y + radius * 0.02f)
            quadraticBezierTo(center.x - radius * 0.30f, center.y - radius * 0.18f, center.x - radius * 0.16f, center.y + radius * 0.02f)
        }
        val rightArc = Path().apply {
            moveTo(center.x + radius * 0.16f, center.y + radius * 0.02f)
            quadraticBezierTo(center.x + radius * 0.30f, center.y - radius * 0.18f, center.x + radius * 0.44f, center.y + radius * 0.02f)
        }
        drawPath(leftArc, OutlineColor, style = eyeStroke)
        drawPath(rightArc, OutlineColor, style = eyeStroke)
    } else {
        val leftEye = Offset(center.x - radius * 0.33f, center.y - radius * 0.02f)
        val rightEye = Offset(center.x + radius * 0.33f, center.y - radius * 0.02f)
        val eyeR = radius * 0.15f
        drawCircle(color = OutlineColor, radius = eyeR, center = leftEye)
        drawCircle(color = OutlineColor, radius = eyeR, center = rightEye)
        // 大高光 + 小高光
        drawCircle(color = Color.White, radius = eyeR * 0.36f, center = Offset(leftEye.x - eyeR * 0.28f, leftEye.y - eyeR * 0.28f))
        drawCircle(color = Color.White, radius = eyeR * 0.36f, center = Offset(rightEye.x - eyeR * 0.28f, rightEye.y - eyeR * 0.28f))
        drawCircle(color = Color.White, radius = eyeR * 0.18f, center = Offset(leftEye.x + eyeR * 0.28f, leftEye.y + eyeR * 0.28f))
        drawCircle(color = Color.White, radius = eyeR * 0.18f, center = Offset(rightEye.x + eyeR * 0.28f, rightEye.y + eyeR * 0.28f))
    }
    // 甜美小张嘴微笑
    val mouthPath = Path().apply {
        moveTo(center.x - radius * 0.17f, center.y + radius * 0.22f)
        quadraticBezierTo(center.x, center.y + radius * 0.44f, center.x + radius * 0.17f, center.y + radius * 0.22f)
        close()
    }
    drawPath(mouthPath, CheekCoral)
    drawPath(mouthPath, OutlineColor, style = Stroke(width = radius * 0.07f, cap = StrokeCap.Round))
}

private fun DrawScope.drawTorsoAndScarf(topCenter: Offset, bodyW: Float, bodyH: Float) {
    val topLeft = Offset(topCenter.x - bodyW / 2f, topCenter.y)
    drawRoundRect(
        color = BodyCream,
        topLeft = topLeft,
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(bodyW * 0.45f)
    )
    drawRoundRect(
        color = OutlineColor,
        topLeft = topLeft,
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(bodyW * 0.45f),
        style = Stroke(width = bodyW * 0.075f)
    )
    // 天空蓝小围巾
    drawRoundRect(
        color = ScarfBlue,
        topLeft = Offset(topCenter.x - bodyW * 0.48f, topCenter.y - bodyH * 0.04f),
        size = Size(bodyW * 0.96f, bodyH * 0.26f),
        cornerRadius = CornerRadius(bodyH * 0.13f)
    )
    drawRoundRect(
        color = OutlineColor,
        topLeft = Offset(topCenter.x - bodyW * 0.48f, topCenter.y - bodyH * 0.04f),
        size = Size(bodyW * 0.96f, bodyH * 0.26f),
        cornerRadius = CornerRadius(bodyH * 0.13f),
        style = Stroke(width = bodyW * 0.06f)
    )
}

private fun DrawScope.drawLimb(start: Offset, end: Offset, thickness: Float, handColor: Color = BodyCream) {
    drawLine(color = OutlineColor, start = start, end = end, strokeWidth = thickness + 5f, cap = StrokeCap.Round)
    drawLine(color = handColor, start = start, end = end, strokeWidth = thickness, cap = StrokeCap.Round)
    drawCircle(color = handColor, radius = thickness * 0.62f, center = end)
    drawCircle(color = OutlineColor, radius = thickness * 0.62f, center = end, style = Stroke(width = 3f))
}

private fun DrawScope.drawLegAndShoe(hip: Offset, foot: Offset, thickness: Float) {
    drawLine(color = OutlineColor, start = hip, end = foot, strokeWidth = thickness + 5f, cap = StrokeCap.Round)
    drawLine(color = BodyCream, start = hip, end = foot, strokeWidth = thickness, cap = StrokeCap.Round)
    drawRoundRect(
        color = ShoeCoral,
        topLeft = Offset(foot.x - thickness * 0.85f, foot.y - thickness * 0.35f),
        size = Size(thickness * 1.7f, thickness * 0.85f),
        cornerRadius = CornerRadius(thickness * 0.4f)
    )
    drawRoundRect(
        color = OutlineColor,
        topLeft = Offset(foot.x - thickness * 0.85f, foot.y - thickness * 0.35f),
        size = Size(thickness * 1.7f, thickness * 0.85f),
        cornerRadius = CornerRadius(thickness * 0.4f),
        style = Stroke(width = 3f)
    )
}

private fun DrawScope.drawArrow(start: Offset, end: Offset, color: Color, strokePx: Float = 6f) {
    drawLine(color = color, start = start, end = end, strokeWidth = strokePx, cap = StrokeCap.Round)
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val ux = dx / len
    val uy = dy / len
    val headLen = strokePx * 2.4f
    val left = Offset(end.x - headLen * (ux * 0.8f - uy * 0.6f), end.y - headLen * (uy * 0.8f + ux * 0.6f))
    val right = Offset(end.x - headLen * (ux * 0.8f + uy * 0.6f), end.y - headLen * (uy * 0.8f - ux * 0.6f))
    drawLine(color = color, start = end, end = left, strokeWidth = strokePx, cap = StrokeCap.Round)
    drawLine(color = color, start = end, end = right, strokeWidth = strokePx, cap = StrokeCap.Round)
}

/** 1. Clap：双手向中间拍合 + 拍手星花 + 对向箭头 */
private fun DrawScope.drawClapPose(cx: Float, w: Float, h: Float, p: Float) {
    val headR = w * 0.16f
    val bodyW = w * 0.28f
    val bodyH = h * 0.27f
    val headCenter = Offset(cx, h * 0.30f)
    val torsoTop = Offset(cx, h * 0.44f)

    drawLegAndShoe(Offset(cx - bodyW * 0.25f, h * 0.69f), Offset(cx - bodyW * 0.30f, h * 0.84f), w * 0.075f)
    drawLegAndShoe(Offset(cx + bodyW * 0.25f, h * 0.69f), Offset(cx + bodyW * 0.30f, h * 0.84f), w * 0.075f)
    drawTorsoAndScarf(torsoTop, bodyW, bodyH)
    drawCharacterHead(headCenter, headR, happyEyes = true)

    // 双手在胸前开合拍手
    val handSpread = w * (0.24f - 0.16f * p)
    val handY = h * 0.54f
    drawLimb(Offset(cx - bodyW * 0.44f, h * 0.50f), Offset(cx - handSpread, handY), w * 0.065f)
    drawLimb(Offset(cx + bodyW * 0.44f, h * 0.50f), Offset(cx + handSpread, handY), w * 0.065f)

    // 对向合拢箭头
    drawArrow(Offset(w * 0.14f, handY), Offset(w * 0.28f, handY), MotionBlue)
    drawArrow(Offset(w * 0.86f, handY), Offset(w * 0.72f, handY), MotionBlue)

    // 拍手瞬间的星花射线
    if (p > 0.65f) {
        val sparkCenter = Offset(cx, handY - h * 0.03f)
        for (deg in listOf(-60f, -20f, 20f, 60f, 120f, 160f, 200f, 240f)) {
            val rad = Math.toRadians(deg.toDouble())
            val r1 = w * 0.07f
            val r2 = w * 0.13f
            drawLine(
                color = MotionYellow,
                start = Offset(sparkCenter.x + (r1 * cos(rad)).toFloat(), sparkCenter.y + (r1 * sin(rad)).toFloat()),
                end = Offset(sparkCenter.x + (r2 * cos(rad)).toFloat(), sparkCenter.y + (r2 * sin(rad)).toFloat()),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
        }
    }
}

/** 2. Stretch：双手高举过头顶向上伸展 + 双侧向上箭头 */
private fun DrawScope.drawStretchPose(cx: Float, w: Float, h: Float, p: Float) {
    val lift = h * 0.04f * p
    val headR = w * 0.15f
    val bodyW = w * 0.26f
    val bodyH = h * 0.26f
    val headCenter = Offset(cx, h * 0.38f - lift * 0.5f)
    val torsoTop = Offset(cx, h * 0.51f - lift * 0.4f)

    drawLegAndShoe(Offset(cx - bodyW * 0.25f, h * 0.74f), Offset(cx - bodyW * 0.28f, h * 0.88f), w * 0.075f)
    drawLegAndShoe(Offset(cx + bodyW * 0.25f, h * 0.74f), Offset(cx + bodyW * 0.28f, h * 0.88f), w * 0.075f)
    drawTorsoAndScarf(torsoTop, bodyW, bodyH)
    drawCharacterHead(headCenter, headR, happyEyes = true)

    // 双臂高高向上伸展
    drawLimb(Offset(cx - bodyW * 0.42f, torsoTop.y + bodyH * 0.18f), Offset(cx - w * 0.20f, h * 0.16f - lift), w * 0.065f)
    drawLimb(Offset(cx + bodyW * 0.42f, torsoTop.y + bodyH * 0.18f), Offset(cx + w * 0.20f, h * 0.16f - lift), w * 0.065f)

    // 向上伸展箭头
    drawArrow(Offset(w * 0.16f, h * 0.44f), Offset(w * 0.16f, h * 0.18f), MotionYellow)
    drawArrow(Offset(w * 0.84f, h * 0.44f), Offset(w * 0.84f, h * 0.18f), MotionYellow)
}

/** 3. Touch-Toes：弯腰向下伸手摸脚趾 + 向下弯曲箭头 */
private fun DrawScope.drawTouchToesPose(cx: Float, w: Float, h: Float, p: Float) {
    val bend = p * 0.05f * h
    val headR = w * 0.15f
    val bodyW = w * 0.27f
    val bodyH = h * 0.24f

    // 站直的双腿与脚趾
    val leftFoot = Offset(cx - w * 0.09f, h * 0.84f)
    val rightFoot = Offset(cx + w * 0.09f, h * 0.84f)
    drawLegAndShoe(Offset(cx - w * 0.10f, h * 0.62f), leftFoot, w * 0.075f)
    drawLegAndShoe(Offset(cx + w * 0.10f, h * 0.62f), rightFoot, w * 0.075f)

    // 前倾弯腰的上半身与低头姿态
    rotate(degrees = 28f + 10f * p, pivot = Offset(cx, h * 0.62f)) {
        drawTorsoAndScarf(Offset(cx, h * 0.39f), bodyW, bodyH)
        drawCharacterHead(Offset(cx, h * 0.26f), headR)
    }

    // 双臂向下伸直摸向小脚趾
    drawLimb(Offset(cx + w * 0.08f, h * 0.46f), Offset(cx - w * 0.04f, h * 0.77f + bend * 0.5f), w * 0.062f)
    drawLimb(Offset(cx + w * 0.16f, h * 0.46f), Offset(cx + w * 0.10f, h * 0.77f + bend * 0.5f), w * 0.062f)

    // 向下弯腰引导箭头
    drawArrow(Offset(w * 0.80f, h * 0.30f), Offset(w * 0.76f, h * 0.74f), MotionPink)
}

/** 4. Turn-Around：原地转圈 + 环绕旋转箭头圈 */
private fun DrawScope.drawTurnAroundPose(cx: Float, w: Float, h: Float, p: Float, spinAngle: Float) {
    val headR = w * 0.15f
    val bodyW = w * 0.27f
    val bodyH = h * 0.26f
    val headCenter = Offset(cx, h * 0.30f)
    val torsoTop = Offset(cx, h * 0.44f)

    // 脚下 280° 旋转方向环
    val ringTopLeft = Offset(cx - w * 0.34f, h * 0.66f)
    val ringSize = Size(w * 0.68f, h * 0.22f)
    drawArc(
        color = MotionBlue,
        startAngle = 25f + spinAngle * 0.25f,
        sweepAngle = 270f,
        useCenter = false,
        topLeft = ringTopLeft,
        size = ringSize,
        style = Stroke(width = 7f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), 0f))
    )

    // 抬起一脚旋转的姿态
    drawLegAndShoe(Offset(cx - bodyW * 0.24f, h * 0.68f), Offset(cx - bodyW * 0.24f, h * 0.81f), w * 0.075f)
    drawLegAndShoe(Offset(cx + bodyW * 0.24f, h * 0.68f), Offset(cx + bodyW * 0.38f, h * 0.75f - h * 0.03f * p), w * 0.075f)

    // 双臂张开保持平衡
    drawLimb(Offset(cx - bodyW * 0.44f, h * 0.49f), Offset(cx - w * 0.30f, h * 0.46f + h * 0.03f * p), w * 0.062f)
    drawLimb(Offset(cx + bodyW * 0.44f, h * 0.49f), Offset(cx + w * 0.30f, h * 0.46f - h * 0.03f * p), w * 0.062f)

    drawTorsoAndScarf(torsoTop, bodyW, bodyH)
    drawCharacterHead(headCenter, headR, happyEyes = true)

    // 上方弧形转圈箭头
    drawArrow(Offset(w * 0.22f, h * 0.16f), Offset(w * 0.40f, h * 0.12f), MotionYellow)
    drawArrow(Offset(w * 0.78f, h * 0.16f), Offset(w * 0.60f, h * 0.20f), MotionYellow)
}

/** 5. Say-Hello：面带微笑高举右手左右摆动挥手 + 挥手弧线 */
private fun DrawScope.drawSayHelloPose(cx: Float, w: Float, h: Float, p: Float) {
    val headR = w * 0.16f
    val bodyW = w * 0.28f
    val bodyH = h * 0.27f
    val headCenter = Offset(cx - w * 0.04f, h * 0.32f)
    val torsoTop = Offset(cx - w * 0.04f, h * 0.46f)

    drawLegAndShoe(Offset(torsoTop.x - bodyW * 0.24f, h * 0.71f), Offset(torsoTop.x - bodyW * 0.26f, h * 0.85f), w * 0.075f)
    drawLegAndShoe(Offset(torsoTop.x + bodyW * 0.24f, h * 0.71f), Offset(torsoTop.x + bodyW * 0.26f, h * 0.85f), w * 0.075f)

    // 左手自然下垂，右手高举挥动
    drawLimb(Offset(torsoTop.x - bodyW * 0.44f, h * 0.51f), Offset(torsoTop.x - w * 0.22f, h * 0.64f), w * 0.065f)
    val waveX = torsoTop.x + w * (0.24f + 0.10f * p)
    val waveY = h * (0.24f + 0.04f * (1f - p))
    drawLimb(Offset(torsoTop.x + bodyW * 0.44f, h * 0.50f), Offset(waveX, waveY), w * 0.068f)

    drawTorsoAndScarf(torsoTop, bodyW, bodyH)
    drawCharacterHead(headCenter, headR, happyEyes = true)

    // 挥手摆动弧线
    val arcStroke = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawArc(
        color = MotionYellow,
        startAngle = -65f,
        sweepAngle = 50f,
        useCenter = false,
        topLeft = Offset(torsoTop.x + w * 0.14f, h * 0.14f),
        size = Size(w * 0.26f, h * 0.22f),
        style = arcStroke
    )
    drawArc(
        color = MotionPink,
        startAngle = -55f,
        sweepAngle = 45f,
        useCenter = false,
        topLeft = Offset(torsoTop.x + w * 0.18f, h * 0.10f),
        size = Size(w * 0.30f, h * 0.26f),
        style = arcStroke
    )
}

/** 6. Stamp：抬脚重重跺向地面 + 向下箭头 + 地面震动波纹 */
private fun DrawScope.drawStampPose(cx: Float, w: Float, h: Float, p: Float) {
    val headR = w * 0.15f
    val bodyW = w * 0.27f
    val bodyH = h * 0.26f
    val headCenter = Offset(cx, h * 0.28f)
    val torsoTop = Offset(cx, h * 0.42f)

    // 左脚踩地，右脚高抬准备向下跺脚
    val liftY = h * 0.13f * (1f - p)
    drawLegAndShoe(Offset(cx - bodyW * 0.24f, h * 0.66f), Offset(cx - bodyW * 0.26f, h * 0.82f), w * 0.075f)
    drawLegAndShoe(Offset(cx + bodyW * 0.24f, h * 0.66f), Offset(cx + bodyW * 0.34f, h * 0.82f - liftY), w * 0.075f)

    // 双手叉腰/微张保持平衡
    drawLimb(Offset(cx - bodyW * 0.44f, h * 0.48f), Offset(cx - w * 0.24f, h * 0.58f), w * 0.062f)
    drawLimb(Offset(cx + bodyW * 0.44f, h * 0.48f), Offset(cx + w * 0.24f, h * 0.58f), w * 0.062f)

    drawTorsoAndScarf(torsoTop, bodyW, bodyH)
    drawCharacterHead(headCenter, headR)

    // 向下跺脚方向箭头
    drawArrow(Offset(w * 0.82f, h * 0.52f), Offset(w * 0.82f, h * 0.78f), MotionPink)

    // 落地瞬间地面震动波纹
    if (p > 0.6f) {
        val rippleAlpha = ((p - 0.6f) / 0.4f).coerceIn(0f, 1f)
        drawArc(
            color = MotionBlue.copy(alpha = rippleAlpha),
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx + bodyW * 0.06f, h * 0.83f),
            size = Size(w * 0.24f, h * 0.08f),
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
    }
}
