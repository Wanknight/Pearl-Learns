package com.example.myapp.runtime

import androidx.compose.animation.core.EaseInOutSine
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.LocalAnimationsEnabled

enum class OrigamiArtKind {
    NONE,
    ANIMAL_COW,
    ANIMAL_PIG,
    ANIMAL_DUCK,
    ANIMAL_SHEEP,
    ANIMAL_DOG,
    ANIMAL_CAT,
    ANIMAL_MONKEY,
    BODY_HEAD,
    BODY_EYES,
    BODY_EARS,
    BODY_NOSE,
    BODY_MOUTH,
    BODY_HANDS,
    BODY_FINGER,
    BODY_SHOULDERS,
    BODY_KNEES,
    BODY_FEET,
    CLOTH_SHOES,
    CLOTH_JACKET,
    CLOTH_SCARF,
    CLOTH_HAT,
    FOOD_APPLE,
    FOOD_BANANA,
    TOY_BALL,
    TOY_CAR,
    MOTION_MOVE,
    MOTION_HANDS,
    MOTION_DIRECTION
}

@Composable
fun OrigamiVocabIllustration(
    kind: OrigamiArtKind,
    isPlaying: Boolean,
    size: Dp = 148.dp,
    modifier: Modifier = Modifier
) {
    val animEnabled = LocalAnimationsEnabled.current
    val tiltState: State<Float> = if (animEnabled) {
        val transition = rememberInfiniteTransition(label = "origamiWobble")
        transition.animateFloat(
            initialValue = -2.2f,
            targetValue = 2.2f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (isPlaying) 780 else 1600,
                    easing = EaseInOutSine
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "origamiTilt"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                rotationZ = tiltState.value
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            when (kind) {
                OrigamiArtKind.ANIMAL_COW -> drawOrigamiAnimal(w, h, Color(0xFFFFFDF8), Color(0xFF5D4037), snoutColor = Color(0xFFF6C2B2), hasSpots = true, earStyle = 1)
                OrigamiArtKind.ANIMAL_PIG -> drawOrigamiAnimal(w, h, Color(0xFFF9C6C9), Color(0xFFE899A0), snoutColor = Color(0xFFE57F88), earStyle = 0)
                OrigamiArtKind.ANIMAL_DUCK -> drawOrigamiDuck(w, h)
                OrigamiArtKind.ANIMAL_SHEEP -> drawOrigamiSheep(w, h)
                OrigamiArtKind.ANIMAL_DOG -> drawOrigamiAnimal(w, h, Color(0xFFE6C29F), Color(0xFFC4986E), snoutColor = Color(0xFF5D4037), earStyle = 2)
                OrigamiArtKind.ANIMAL_CAT -> drawOrigamiAnimal(w, h, Color(0xFFFCE49C), Color(0xFFE5C168), snoutColor = Color(0xFFE899A0), earStyle = 0, hasWhiskers = true)
                OrigamiArtKind.ANIMAL_MONKEY -> drawOrigamiMonkey(w, h)

                OrigamiArtKind.BODY_HEAD -> drawOrigamiBodyFocus(w, h, Offset(w * 0.5f, h * 0.28f))
                OrigamiArtKind.BODY_EYES -> drawOrigamiFaceCloseUp(w, h, focusPart = "eyes")
                OrigamiArtKind.BODY_EARS -> drawOrigamiFaceCloseUp(w, h, focusPart = "ears")
                OrigamiArtKind.BODY_NOSE -> drawOrigamiFaceCloseUp(w, h, focusPart = "nose")
                OrigamiArtKind.BODY_MOUTH -> drawOrigamiFaceCloseUp(w, h, focusPart = "mouth")
                OrigamiArtKind.BODY_HANDS, OrigamiArtKind.MOTION_HANDS -> drawOrigamiHands(w, h)
                OrigamiArtKind.BODY_FINGER -> drawOrigamiFinger(w, h)
                OrigamiArtKind.BODY_SHOULDERS -> drawOrigamiBodyFocus(w, h, Offset(w * 0.34f, h * 0.48f), secondSpot = Offset(w * 0.66f, h * 0.48f))
                OrigamiArtKind.BODY_KNEES -> drawOrigamiBodyFocus(w, h, Offset(w * 0.40f, h * 0.72f), secondSpot = Offset(w * 0.60f, h * 0.72f))
                OrigamiArtKind.BODY_FEET -> drawOrigamiBodyFocus(w, h, Offset(w * 0.38f, h * 0.85f), secondSpot = Offset(w * 0.62f, h * 0.85f))

                OrigamiArtKind.CLOTH_SHOES -> drawOrigamiShoe(w, h)
                OrigamiArtKind.CLOTH_JACKET -> drawOrigamiJacket(w, h)
                OrigamiArtKind.CLOTH_SCARF -> drawOrigamiScarf(w, h)
                OrigamiArtKind.CLOTH_HAT -> drawOrigamiHat(w, h)

                OrigamiArtKind.FOOD_APPLE -> drawOrigamiApple(w, h)
                OrigamiArtKind.FOOD_BANANA -> drawOrigamiBanana(w, h)
                OrigamiArtKind.TOY_BALL -> drawOrigamiBall(w, h)
                OrigamiArtKind.TOY_CAR -> drawOrigamiCar(w, h)

                OrigamiArtKind.MOTION_MOVE -> drawOrigamiMotionStar(w, h, Color(0xFFBBE3C9))
                OrigamiArtKind.MOTION_DIRECTION -> drawOrigamiCompass(w, h)
                OrigamiArtKind.NONE -> drawOrigamiMotionStar(w, h, Color(0xFFF6C2B2))
            }
        }
    }
}

private fun DrawScope.drawDieCutPath(
    path: Path,
    leftColor: Color,
    rightColor: Color? = null,
    centerX: Float = size.width * 0.5f
) {
    val outlineStroke = Stroke(
        width = 4.dp.toPx(),
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )
    drawPath(
        path = path,
        color = CraftedPalette.UmberShadow.copy(alpha = 0.16f),
        style = outlineStroke
    )
    drawPath(path = path, color = Color.White, style = outlineStroke)
    drawPath(path = path, color = leftColor)
    if (rightColor != null) {
        drawLine(
            color = CraftedPalette.UmberShadow.copy(alpha = 0.18f),
            start = Offset(centerX, size.height * 0.18f),
            end = Offset(centerX, size.height * 0.82f),
            strokeWidth = 1.5.dp.toPx()
        )
    }
}

private fun DrawScope.drawOrigamiAnimal(
    w: Float,
    h: Float,
    baseColor: Color,
    earColor: Color,
    snoutColor: Color,
    hasSpots: Boolean = false,
    earStyle: Int = 0,
    hasWhiskers: Boolean = false
) {
    val cx = w * 0.5f
    val cy = h * 0.53f
    val r = w * 0.28f
    val shaded = lerp(baseColor, CraftedPalette.UmberShadow, 0.08f)

    // Folded origami ears
    val leftEar = Path().apply {
        when (earStyle) {
            2 -> { // floppy dog ears
                moveTo(cx - r * 0.7f, cy - r * 0.65f)
                lineTo(cx - r * 1.25f, cy - r * 0.1f)
                lineTo(cx - r * 1.0f, cy + r * 0.55f)
                lineTo(cx - r * 0.55f, cy + r * 0.1f)
            }
            1 -> { // horizontal cow ears
                moveTo(cx - r * 0.7f, cy - r * 0.55f)
                lineTo(cx - r * 1.3f, cy - r * 0.75f)
                lineTo(cx - r * 1.1f, cy - r * 0.15f)
            }
            else -> { // pointed origami triangles
                moveTo(cx - r * 0.85f, cy - r * 0.35f)
                lineTo(cx - r * 0.95f, cy - r * 1.18f)
                lineTo(cx - r * 0.25f, cy - r * 0.82f)
            }
        }
        close()
    }
    val rightEar = Path().apply {
        when (earStyle) {
            2 -> {
                moveTo(cx + r * 0.7f, cy - r * 0.65f)
                lineTo(cx + r * 1.25f, cy - r * 0.1f)
                lineTo(cx + r * 1.0f, cy + r * 0.55f)
                lineTo(cx + r * 0.55f, cy + r * 0.1f)
            }
            1 -> {
                moveTo(cx + r * 0.7f, cy - r * 0.55f)
                lineTo(cx + r * 1.3f, cy - r * 0.75f)
                lineTo(cx + r * 1.1f, cy - r * 0.15f)
            }
            else -> {
                moveTo(cx + r * 0.85f, cy - r * 0.35f)
                lineTo(cx + r * 0.95f, cy - r * 1.18f)
                lineTo(cx + r * 0.25f, cy - r * 0.82f)
            }
        }
        close()
    }
    drawDieCutPath(leftEar, earColor)
    drawDieCutPath(rightEar, earColor)

    // Geometric octagonal origami head
    val head = Path().apply {
        moveTo(cx - r * 0.55f, cy - r * 0.92f)
        lineTo(cx + r * 0.55f, cy - r * 0.92f)
        lineTo(cx + r * 0.98f, cy - r * 0.22f)
        lineTo(cx + r * 0.82f, cy + r * 0.68f)
        lineTo(cx, cy + r * 0.95f)
        lineTo(cx - r * 0.82f, cy + r * 0.68f)
        lineTo(cx - r * 0.98f, cy - r * 0.22f)
        close()
    }
    drawDieCutPath(head, baseColor, shaded, cx)

    if (hasSpots) {
        val spot = Path().apply {
            moveTo(cx + r * 0.15f, cy - r * 0.88f)
            lineTo(cx + r * 0.55f, cy - r * 0.88f)
            lineTo(cx + r * 0.75f, cy - r * 0.30f)
            lineTo(cx + r * 0.25f, cy - r * 0.25f)
            close()
        }
        drawPath(spot, earColor)
    }

    // Eyes
    val eyeR = r * 0.12f
    drawCircle(CraftedPalette.InkPrimary, eyeR, Offset(cx - r * 0.38f, cy - r * 0.12f))
    drawCircle(CraftedPalette.InkPrimary, eyeR, Offset(cx + r * 0.38f, cy - r * 0.12f))
    drawCircle(Color.White, eyeR * 0.35f, Offset(cx - r * 0.41f, cy - r * 0.16f))
    drawCircle(Color.White, eyeR * 0.35f, Offset(cx + r * 0.35f, cy - r * 0.16f))

    // Origami snout polygon
    drawRoundRect(
        color = snoutColor,
        topLeft = Offset(cx - r * 0.42f, cy + r * 0.14f),
        size = Size(r * 0.84f, r * 0.52f),
        cornerRadius = CornerRadius(r * 0.24f)
    )
    if (earStyle != 2 && !hasWhiskers) {
        drawCircle(CraftedPalette.InkPrimary.copy(alpha = 0.55f), r * 0.07f, Offset(cx - r * 0.16f, cy + r * 0.39f))
        drawCircle(CraftedPalette.InkPrimary.copy(alpha = 0.55f), r * 0.07f, Offset(cx + r * 0.16f, cy + r * 0.39f))
    }

    if (hasWhiskers) {
        val stroke = 2.dp.toPx()
        drawLine(CraftedPalette.InkPrimary, Offset(cx - r * 0.52f, cy + r * 0.28f), Offset(cx - r * 0.92f, cy + r * 0.22f), stroke)
        drawLine(CraftedPalette.InkPrimary, Offset(cx - r * 0.52f, cy + r * 0.42f), Offset(cx - r * 0.90f, cy + r * 0.48f), stroke)
        drawLine(CraftedPalette.InkPrimary, Offset(cx + r * 0.52f, cy + r * 0.28f), Offset(cx + r * 0.92f, cy + r * 0.22f), stroke)
        drawLine(CraftedPalette.InkPrimary, Offset(cx + r * 0.52f, cy + r * 0.42f), Offset(cx + r * 0.90f, cy + r * 0.48f), stroke)
    }
}

private fun DrawScope.drawOrigamiDuck(w: Float, h: Float) {
    val cx = w * 0.5f
    val cy = h * 0.50f
    val r = w * 0.27f
    val body = Path().apply {
        moveTo(cx, cy - r * 1.05f)
        lineTo(cx + r * 0.85f, cy - r * 0.35f)
        lineTo(cx + r * 0.72f, cy + r * 0.78f)
        lineTo(cx - r * 0.72f, cy + r * 0.78f)
        lineTo(cx - r * 0.85f, cy - r * 0.35f)
        close()
    }
    drawDieCutPath(body, Color(0xFFFFE066), Color(0xFFF4C430), cx)
    val beak = Path().apply {
        moveTo(cx - r * 0.42f, cy + r * 0.12f)
        lineTo(cx + r * 0.42f, cy + r * 0.12f)
        lineTo(cx, cy + r * 0.54f)
        close()
    }
    drawPath(beak, Color(0xFFE67E22))
    drawCircle(CraftedPalette.InkPrimary, r * 0.12f, Offset(cx - r * 0.34f, cy - r * 0.15f))
    drawCircle(CraftedPalette.InkPrimary, r * 0.12f, Offset(cx + r * 0.34f, cy - r * 0.15f))
}

private fun DrawScope.drawOrigamiSheep(w: Float, h: Float) {
    val cx = w * 0.5f
    val cy = h * 0.52f
    val r = w * 0.25f
    val cloudOffsets = listOf(
        Offset(cx, cy - r * 0.78f),
        Offset(cx - r * 0.65f, cy - r * 0.45f),
        Offset(cx + r * 0.65f, cy - r * 0.45f),
        Offset(cx - r * 0.72f, cy + r * 0.22f),
        Offset(cx + r * 0.72f, cy + r * 0.22f),
        Offset(cx, cy + r * 0.68f)
    )
    cloudOffsets.forEach { pos ->
        drawCircle(Color.White, r * 0.56f, pos)
    }
    drawCircle(Color(0xFF5D4037), r * 0.68f, Offset(cx, cy + r * 0.05f))
    drawCircle(Color.White, r * 0.11f, Offset(cx - r * 0.24f, cy - r * 0.05f))
    drawCircle(Color.White, r * 0.11f, Offset(cx + r * 0.24f, cy - r * 0.05f))
}

private fun DrawScope.drawOrigamiMonkey(w: Float, h: Float) {
    val cx = w * 0.5f
    val cy = h * 0.52f
    val r = w * 0.26f
    drawCircle(Color.White, r * 0.44f, Offset(cx - r * 0.92f, cy))
    drawCircle(Color.White, r * 0.44f, Offset(cx + r * 0.92f, cy))
    drawCircle(Color(0xFF8D5B4C), r * 0.38f, Offset(cx - r * 0.92f, cy))
    drawCircle(Color(0xFF8D5B4C), r * 0.38f, Offset(cx + r * 0.92f, cy))
    drawCircle(Color(0xFFF6C2B2), r * 0.22f, Offset(cx - r * 0.92f, cy))
    drawCircle(Color(0xFFF6C2B2), r * 0.22f, Offset(cx + r * 0.92f, cy))

    drawCircle(Color.White, r * 1.02f, Offset(cx, cy))
    drawCircle(Color(0xFF8D5B4C), r * 0.94f, Offset(cx, cy))
    drawCircle(Color(0xFFFBE5C8), r * 0.62f, Offset(cx, cy + r * 0.16f))
    drawCircle(CraftedPalette.InkPrimary, r * 0.11f, Offset(cx - r * 0.30f, cy - r * 0.08f))
    drawCircle(CraftedPalette.InkPrimary, r * 0.11f, Offset(cx + r * 0.30f, cy - r * 0.08f))
}

private fun DrawScope.drawOrigamiBodyFocus(
    w: Float,
    h: Float,
    spot: Offset,
    secondSpot: Offset? = null
) {
    val cx = w * 0.5f
    // Paper doll silhouette
    drawCircle(Color(0xFFFFF6E5), w * 0.16f, Offset(cx, h * 0.28f))
    drawCircle(CraftedPalette.InkPrimary, w * 0.16f, Offset(cx, h * 0.28f), style = Stroke(2.5.dp.toPx()))
    drawRoundRect(
        color = Color(0xFFB4E0F0),
        topLeft = Offset(cx - w * 0.15f, h * 0.44f),
        size = Size(w * 0.30f, h * 0.25f),
        cornerRadius = CornerRadius(w * 0.08f)
    )
    drawLine(CraftedPalette.InkPrimary, Offset(cx - w * 0.08f, h * 0.69f), Offset(cx - w * 0.10f, h * 0.86f), 5.dp.toPx(), StrokeCap.Round)
    drawLine(CraftedPalette.InkPrimary, Offset(cx + w * 0.08f, h * 0.69f), Offset(cx + w * 0.10f, h * 0.86f), 5.dp.toPx(), StrokeCap.Round)

    listOfNotNull(spot, secondSpot).forEach { target ->
        drawCircle(CraftedPalette.TerracottaHero.copy(alpha = 0.28f), w * 0.14f, target)
        drawCircle(CraftedPalette.TerracottaHero, w * 0.07f, target)
        drawCircle(Color.White, w * 0.07f, target, style = Stroke(2.dp.toPx()))
    }
}

private fun DrawScope.drawOrigamiFaceCloseUp(w: Float, h: Float, focusPart: String) {
    val cx = w * 0.5f
    val cy = h * 0.52f
    val r = w * 0.30f
    drawCircle(Color.White, r * 1.08f, Offset(cx, cy))
    drawCircle(Color(0xFFFFF3DF), r, Offset(cx, cy))
    drawCircle(CraftedPalette.InkPrimary, r, Offset(cx, cy), style = Stroke(2.5.dp.toPx()))

    // Ears
    val earHighlight = if (focusPart == "ears") CraftedPalette.TerracottaHero else Color(0xFFFFF3DF)
    drawCircle(earHighlight, r * 0.24f, Offset(cx - r * 1.02f, cy))
    drawCircle(earHighlight, r * 0.24f, Offset(cx + r * 1.02f, cy))

    // Eyes
    val eyeColor = if (focusPart == "eyes") CraftedPalette.TerracottaHero else CraftedPalette.InkPrimary
    val eyeRadius = if (focusPart == "eyes") r * 0.18f else r * 0.12f
    drawCircle(eyeColor, eyeRadius, Offset(cx - r * 0.36f, cy - r * 0.14f))
    drawCircle(eyeColor, eyeRadius, Offset(cx + r * 0.36f, cy - r * 0.14f))

    // Nose
    val noseColor = if (focusPart == "nose") CraftedPalette.TerracottaHero else Color(0xFFE6A897)
    drawCircle(noseColor, if (focusPart == "nose") r * 0.18f else r * 0.10f, Offset(cx, cy + r * 0.08f))

    // Mouth
    val mouthColor = if (focusPart == "mouth") CraftedPalette.TerracottaHero else CraftedPalette.InkPrimary
    drawRoundRect(
        color = mouthColor,
        topLeft = Offset(cx - r * 0.24f, cy + r * 0.34f),
        size = Size(r * 0.48f, if (focusPart == "mouth") r * 0.26f else r * 0.14f),
        cornerRadius = CornerRadius(r * 0.12f)
    )
}

private fun DrawScope.drawOrigamiHands(w: Float, h: Float) {
    val leftCenter = Offset(w * 0.36f, h * 0.54f)
    val rightCenter = Offset(w * 0.64f, h * 0.54f)
    listOf(leftCenter, rightCenter).forEach { c ->
        drawCircle(Color.White, w * 0.18f, c)
        drawCircle(Color(0xFFF6C2B2), w * 0.15f, c)
        for (i in -2..2) {
            drawLine(
                color = Color(0xFFF6C2B2),
                start = c,
                end = Offset(c.x + i * w * 0.045f, c.y - h * 0.20f),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawOrigamiFinger(w: Float, h: Float) {
    val cx = w * 0.5f
    drawCircle(CraftedPalette.ButterTape, w * 0.15f, Offset(cx, h * 0.23f))
    drawRoundRect(
        color = Color(0xFFF6C2B2),
        topLeft = Offset(cx - w * 0.07f, h * 0.24f),
        size = Size(w * 0.14f, h * 0.38f),
        cornerRadius = CornerRadius(w * 0.07f)
    )
    drawCircle(Color(0xFFF6C2B2), w * 0.18f, Offset(cx, h * 0.66f))
}

private fun DrawScope.drawOrigamiShoe(w: Float, h: Float) {
    val shoe = Path().apply {
        moveTo(w * 0.24f, h * 0.34f)
        lineTo(w * 0.50f, h * 0.34f)
        lineTo(w * 0.56f, h * 0.52f)
        lineTo(w * 0.80f, h * 0.56f)
        lineTo(w * 0.80f, h * 0.72f)
        lineTo(w * 0.22f, h * 0.72f)
        close()
    }
    drawDieCutPath(shoe, CraftedPalette.TerracottaHero)
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(w * 0.21f, h * 0.67f),
        size = Size(w * 0.60f, h * 0.07f),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
}

private fun DrawScope.drawOrigamiJacket(w: Float, h: Float) {
    val jacket = Path().apply {
        moveTo(w * 0.34f, h * 0.24f)
        lineTo(w * 0.66f, h * 0.24f)
        lineTo(w * 0.84f, h * 0.44f)
        lineTo(w * 0.74f, h * 0.54f)
        lineTo(w * 0.66f, h * 0.44f)
        lineTo(w * 0.66f, h * 0.78f)
        lineTo(w * 0.34f, h * 0.78f)
        lineTo(w * 0.34f, h * 0.44f)
        lineTo(w * 0.26f, h * 0.54f)
        lineTo(w * 0.16f, h * 0.44f)
        close()
    }
    drawDieCutPath(jacket, CraftedPalette.SkyPaper, CraftedPalette.SkyPaperLip, w * 0.5f)
}

private fun DrawScope.drawOrigamiScarf(w: Float, h: Float) {
    drawRoundRect(
        color = CraftedPalette.TerracottaHero,
        topLeft = Offset(w * 0.20f, h * 0.34f),
        size = Size(w * 0.60f, h * 0.18f),
        cornerRadius = CornerRadius(12.dp.toPx())
    )
    drawRoundRect(
        color = CraftedPalette.PeachPaper,
        topLeft = Offset(w * 0.52f, h * 0.44f),
        size = Size(w * 0.18f, h * 0.34f),
        cornerRadius = CornerRadius(8.dp.toPx())
    )
}

private fun DrawScope.drawOrigamiHat(w: Float, h: Float) {
    val dome = Path().apply {
        moveTo(w * 0.26f, h * 0.62f)
        quadraticBezierTo(w * 0.50f, h * 0.18f, w * 0.74f, h * 0.62f)
        close()
    }
    drawDieCutPath(dome, CraftedPalette.ButterTape)
    drawCircle(CraftedPalette.TerracottaHero, w * 0.08f, Offset(w * 0.5f, h * 0.27f))
    drawRoundRect(
        color = CraftedPalette.PeachPaper,
        topLeft = Offset(w * 0.16f, h * 0.58f),
        size = Size(w * 0.68f, h * 0.11f),
        cornerRadius = CornerRadius(8.dp.toPx())
    )
}

private fun DrawScope.drawOrigamiApple(w: Float, h: Float) {
    val cx = w * 0.5f
    val cy = h * 0.55f
    val r = w * 0.26f
    val apple = Path().apply {
        moveTo(cx, cy - r * 0.85f)
        lineTo(cx + r * 0.75f, cy - r * 0.95f)
        lineTo(cx + r * 1.0f, cy - r * 0.10f)
        lineTo(cx + r * 0.62f, cy + r * 0.88f)
        lineTo(cx, cy + r * 0.75f)
        lineTo(cx - r * 0.62f, cy + r * 0.88f)
        lineTo(cx - r * 1.0f, cy - r * 0.10f)
        lineTo(cx - r * 0.75f, cy - r * 0.95f)
        close()
    }
    drawDieCutPath(apple, Color(0xFFE05A47), Color(0xFFC84634), cx)
    val leaf = Path().apply {
        moveTo(cx, cy - r * 0.88f)
        lineTo(cx + r * 0.55f, cy - r * 1.32f)
        lineTo(cx + r * 0.45f, cy - r * 0.85f)
        close()
    }
    drawPath(leaf, CraftedPalette.InkSuccessForest)
}

private fun DrawScope.drawOrigamiBanana(w: Float, h: Float) {
    val banana = Path().apply {
        moveTo(w * 0.24f, h * 0.64f)
        quadraticBezierTo(w * 0.54f, h * 0.86f, w * 0.78f, h * 0.26f)
        quadraticBezierTo(w * 0.58f, h * 0.62f, w * 0.24f, h * 0.52f)
        close()
    }
    drawDieCutPath(banana, Color(0xFFFAD02C))
}

private fun DrawScope.drawOrigamiBall(w: Float, h: Float) {
    val c = Offset(w * 0.5f, h * 0.5f)
    val r = w * 0.30f
    drawCircle(Color.White, r * 1.08f, c)
    drawCircle(CraftedPalette.SkyPaper, r, c)
    drawCircle(CraftedPalette.TerracottaHero, r * 0.48f, c)
    drawCircle(CraftedPalette.ButterTape, r * 0.22f, c)
}

private fun DrawScope.drawOrigamiCar(w: Float, h: Float) {
    val car = Path().apply {
        moveTo(w * 0.18f, h * 0.64f)
        lineTo(w * 0.18f, h * 0.48f)
        lineTo(w * 0.32f, h * 0.32f)
        lineTo(w * 0.66f, h * 0.32f)
        lineTo(w * 0.82f, h * 0.48f)
        lineTo(w * 0.82f, h * 0.64f)
        close()
    }
    drawDieCutPath(car, CraftedPalette.MintFelt)
    drawCircle(CraftedPalette.InkPrimary, w * 0.09f, Offset(w * 0.32f, h * 0.66f))
    drawCircle(CraftedPalette.InkPrimary, w * 0.09f, Offset(w * 0.68f, h * 0.66f))
}

private fun DrawScope.drawOrigamiMotionStar(w: Float, h: Float, fill: Color) {
    val cx = w * 0.5f
    val cy = h * 0.5f
    val outer = w * 0.32f
    val inner = w * 0.15f
    val star = Path().apply {
        for (i in 0 until 10) {
            val rad = Math.toRadians((i * 36 - 90).toDouble())
            val r = if (i % 2 == 0) outer else inner
            val px = cx + (r * kotlin.math.cos(rad)).toFloat()
            val py = cy + (r * kotlin.math.sin(rad)).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    drawDieCutPath(star, fill, CraftedPalette.ButterTape, cx)
}

private fun DrawScope.drawOrigamiCompass(w: Float, h: Float) {
    val cx = w * 0.5f
    val cy = h * 0.5f
    val diamond = Path().apply {
        moveTo(cx, h * 0.18f)
        lineTo(w * 0.82f, cy)
        lineTo(cx, h * 0.82f)
        lineTo(w * 0.18f, cy)
        close()
    }
    drawDieCutPath(diamond, CraftedPalette.SkyPaper, CraftedPalette.PeachPaper, cx)
    drawCircle(CraftedPalette.TerracottaHero, w * 0.09f, Offset(cx, cy))
}
