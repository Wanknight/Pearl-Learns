package com.example.myapp.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.ErrorColor
import com.example.myapp.ui.theme.PaperBackground
import com.example.myapp.ui.theme.PrimaryColor
import com.example.myapp.ui.theme.SecondaryColor
import com.example.myapp.ui.theme.StrokeColor
import com.example.myapp.ui.theme.SuccessColor
import com.example.myapp.ui.theme.SurfaceColor
import com.example.myapp.ui.theme.TextPrimary
import com.example.myapp.ui.theme.TextSecondary

object PictureBookUiConstants {
    val PAPER_BACKGROUND: Color = PaperBackground
    val CARD_SURFACE: Color = SurfaceColor
    val PAPER_FOLD_BACK: Color = CraftedPalette.PaperFoldBack
    val HERO_COLOR: Color = CraftedPalette.TerracottaHero
    val HERO_LIP_COLOR: Color = CraftedPalette.TerracottaLip
    val PRIMARY_COLOR: Color = PrimaryColor
    val PRIMARY_LIP_COLOR: Color = CraftedPalette.PeachPaperLip
    val SECONDARY_COLOR: Color = SecondaryColor
    val SECONDARY_LIP_COLOR: Color = CraftedPalette.SkyPaperLip
    val STROKE_COLOR: Color = StrokeColor
    val TEXT_COLOR: Color = TextPrimary
    val TEXT_COLOR_SECONDARY: Color = TextSecondary
    val ACCENT_TEXT_COLOR: Color = CraftedPalette.InkAccentCoral
    val SUCCESS_COLOR: Color = SuccessColor
    val SUCCESS_TEXT_COLOR: Color = CraftedPalette.InkSuccessForest
    val ERROR_COLOR: Color = ErrorColor
    val ERROR_TEXT_COLOR: Color = CraftedPalette.InkErrorBerry

    val SPACING_XS = 4.dp
    val SPACING_SM = 8.dp
    val SPACING_MD = 12.dp
    val SPACING_LG = 16.dp
    val SPACING_XL = 24.dp
    val SPACING_2XL = 32.dp

    val BUTTON_MIN_SIZE: Dp = 56.dp
    val TOUCH_TARGET_MIN_SIZE: Dp = 48.dp
    val CARD_CORNER_RADIUS: Dp = 24.dp
    val STROKE_WIDTH: Dp = 1.8.dp
    val SHADOW_ELEVATION: Dp = 3.dp

    val TEXT_H1_SIZE = 28.sp
    val TEXT_H2_SIZE = 24.sp
    val TEXT_BODY_SIZE = 18.sp
    val TEXT_BODY_SMALL = 17.sp
    val TEXT_CAPTION_SIZE = 15.sp
    val TEXT_MIN_SIZE = 16.sp
    val TEXT_AUXILIARY_SIZE = 15.sp

    val ANIM_DURATION = 300
    val ANIM_DURATION_FAST = 200
    val ANIM_DURATION_SLOW = 400
    val SCALE_RANGE = 0.95f..1.05f
    val SCALE_PRESSED = 0.98f
}
