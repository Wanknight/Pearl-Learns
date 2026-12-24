package com.example.myapp.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import com.example.myapp.ui.theme.CraftedPalette
import kotlin.random.Random

private val CachedCorrugatedPaperBrush: ShaderBrush by lazy {
    val width = 128
    val height = 128
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)

    for (x in 0 until width step 6) {
        paint.color = android.graphics.Color.argb(10, 120, 86, 58)
        canvas.drawRect(x.toFloat(), 0f, x + 2f, height.toFloat(), paint)
        paint.color = android.graphics.Color.argb(9, 255, 255, 255)
        canvas.drawRect(x + 2f, 0f, x + 3.5f, height.toFloat(), paint)
    }

    val rnd = Random(42)
    repeat(220) {
        val fx = rnd.nextFloat() * width
        val fy = rnd.nextFloat() * height
        val isDarkFiber = rnd.nextBoolean()
        paint.color = if (isDarkFiber) {
            android.graphics.Color.argb(rnd.nextInt(10, 22), 118, 84, 58)
        } else {
            android.graphics.Color.argb(rnd.nextInt(12, 26), 255, 252, 244)
        }
        canvas.drawCircle(fx, fy, rnd.nextFloat() * 1.3f + 0.5f, paint)
    }
    ShaderBrush(ImageShader(bmp.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
}

@Composable
fun PictureBookBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val baseColor = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
            .drawBehind {
                drawRect(brush = CachedCorrugatedPaperBrush)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            CraftedPalette.UmberShadow.copy(alpha = 0.045f)
                        ),
                        radius = size.maxDimension * 0.72f
                    )
                )
            }
    ) {
        content()
    }
}
