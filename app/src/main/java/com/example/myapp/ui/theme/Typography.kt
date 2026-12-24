package com.example.myapp.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.myapp.R

@OptIn(ExperimentalTextApi::class)
val PearlDisplayFont = FontFamily(
    Font(
        resId = R.font.pearl_body_regular,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    ),
    Font(
        resId = R.font.pearl_body_regular,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(720))
    ),
    Font(
        resId = R.font.pearl_body_regular,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(780))
    ),
    Font(
        resId = R.font.pearl_body_regular,
        weight = FontWeight.ExtraBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(840))
    ),
    Font(R.font.pearl_display, FontWeight.Normal),
    Font(R.font.pearl_display, FontWeight.Medium),
    Font(R.font.pearl_display, FontWeight.Bold),
    Font(R.font.pearl_display, FontWeight.ExtraBold)
)

@OptIn(ExperimentalTextApi::class)
val PearlBodyFont = FontFamily(
    Font(
        resId = R.font.pearl_body_regular,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(460))
    ),
    Font(
        resId = R.font.pearl_body_regular,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(560))
    ),
    Font(
        resId = R.font.pearl_body_regular,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(660))
    ),
    Font(
        resId = R.font.pearl_body_regular,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(760))
    )
)

fun createScaledTypography(scale: Float = 1.0f): Typography {
    val s = scale.coerceIn(0.85f, 1.35f)
    return Typography(
        displayLarge = TextStyle(
            fontFamily = PearlDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = (32f * s).sp,
            lineHeight = (40f * s).sp
        ),
        displayMedium = TextStyle(
            fontFamily = PearlDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = (28f * s).sp,
            lineHeight = (36f * s).sp
        ),
        displaySmall = TextStyle(
            fontFamily = PearlDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = (24f * s).sp,
            lineHeight = (32f * s).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = PearlDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = (22f * s).sp,
            lineHeight = (30f * s).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = PearlDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = (20f * s).sp,
            lineHeight = (28f * s).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = PearlDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = (18f * s).sp,
            lineHeight = (24f * s).sp
        ),
        titleLarge = TextStyle(
            fontFamily = PearlDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = (20f * s).sp,
            lineHeight = (26f * s).sp
        ),
        titleMedium = TextStyle(
            fontFamily = PearlBodyFont,
            fontWeight = FontWeight.Bold,
            fontSize = (18f * s).sp,
            lineHeight = (24f * s).sp,
            letterSpacing = 0.15.sp
        ),
        titleSmall = TextStyle(
            fontFamily = PearlBodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = (16f * s).sp,
            lineHeight = (22f * s).sp,
            letterSpacing = 0.1.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = PearlBodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = (18f * s).sp,
            lineHeight = (26f * s).sp,
            letterSpacing = 0.3.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = PearlBodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = (16f * s).sp,
            lineHeight = (22f * s).sp,
            letterSpacing = 0.2.sp
        ),
        bodySmall = TextStyle(
            fontFamily = PearlBodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = (15f * s).sp,
            lineHeight = (20f * s).sp,
            letterSpacing = 0.25.sp
        ),
        labelLarge = TextStyle(
            fontFamily = PearlBodyFont,
            fontWeight = FontWeight.Bold,
            fontSize = (16f * s).sp,
            lineHeight = (22f * s).sp
        ),
        labelMedium = TextStyle(
            fontFamily = PearlBodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = (15f * s).sp,
            lineHeight = (19f * s).sp
        ),
        labelSmall = TextStyle(
            fontFamily = PearlBodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = (14f * s).sp,
            lineHeight = (18f * s).sp
        )
    )
}

val Typography = createScaledTypography(1.0f)
