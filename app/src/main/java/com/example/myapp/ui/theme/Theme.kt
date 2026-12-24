package com.example.myapp.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.myapp.EnglishAppApplication
import com.example.myapp.profile.ChildProfile

val LocalAnimationsEnabled = compositionLocalOf { true }
val LocalEyeProtectionEnabled = compositionLocalOf { false }

fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

private fun Color.warmShift(enabled: Boolean): Color =
    if (enabled) lerp(this, Color(0xFFFFE5B4), 0.14f) else this

private val DarkColorScheme = darkColorScheme(
    primary = CraftedPalette.TerracottaHero,
    secondary = SecondaryColor,
    tertiary = SuccessColor,
    background = Color(0xFF2B221E),
    surface = Color(0xFF382C26),
    onPrimary = Color.White,
    onSecondary = TextPrimary,
    onTertiary = TextPrimary,
    onBackground = Color(0xFFFFF8E1),
    onSurface = Color(0xFFFFF8E1)
)

private fun buildLightScheme(eyeProtection: Boolean) = lightColorScheme(
    primary = CraftedPalette.TerracottaHero.warmShift(eyeProtection),
    secondary = SecondaryColor.warmShift(eyeProtection),
    tertiary = SuccessColor.warmShift(eyeProtection),
    background = BackgroundColor.warmShift(eyeProtection),
    surface = SurfaceColor.warmShift(eyeProtection),
    onPrimary = Color.White,
    onSecondary = TextPrimary,
    onTertiary = TextPrimary,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    error = CraftedPalette.InkErrorBerry,
    onError = Color.White
)

@Composable
fun EnglishLearningAppTheme(
    darkTheme: Boolean = false,
    profileOverride: ChildProfile? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as? EnglishAppApplication
    val storeProfile = app?.container?.childProfileStore?.profile?.collectAsState()?.value
    val activeProfile = profileOverride ?: storeProfile ?: ChildProfile()

    val eyeProtection = activeProfile.isEyeProtectionMode
    val animationsEnabled = activeProfile.animationsEnabled
    val fontScale = activeProfile.fontSizeScale

    val colorScheme = remember(darkTheme, eyeProtection) {
        if (darkTheme) DarkColorScheme else buildLightScheme(eyeProtection)
    }
    val scaledTypography = remember(fontScale) { createScaledTypography(fontScale) }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivity()
            if (activity != null) {
                val window = activity.window
                window.statusBarColor = colorScheme.background.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalAnimationsEnabled provides animationsEnabled,
        LocalEyeProtectionEnabled provides eyeProtection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledTypography,
            content = content
        )
    }
}
