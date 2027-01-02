package com.example.myapp.pearl

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.lerp
import com.example.myapp.R
import com.example.myapp.ui.components.PearlMood

/**
 * 小珍珠三层分离表情贴图索引（outline / body / face 共享同一母版坐标系）。
 * 未来若接入外部 AI 或手绘贴图包，只需在此扩展 AssetProvider 即可无缝切换。
 */
data class PearlMoodLayerRes(
    @DrawableRes val outlineRes: Int,
    @DrawableRes val bodyRes: Int,
    @DrawableRes val faceRes: Int,
    /** 与母版渲染脚本保持一致的姿态倾角（Compose 顺时针角度），让头饰与服饰随姿态严丝合缝贴合。 */
    val accessoryRotationDeg: Float = 0f,
    val bodyOffsetYFraction: Float = 0f
)

object PearlAvatarResources {

    fun moodLayers(mood: PearlMood): PearlMoodLayerRes = when (mood) {
        PearlMood.WAVE -> PearlMoodLayerRes(
            R.drawable.pearl_outline_wave,
            R.drawable.pearl_body_wave,
            R.drawable.pearl_face_wave,
            accessoryRotationDeg = 2.0f,
            bodyOffsetYFraction = 0f
        )
        PearlMood.DANCE -> PearlMoodLayerRes(
            R.drawable.pearl_outline_dance,
            R.drawable.pearl_body_dance,
            R.drawable.pearl_face_dance,
            accessoryRotationDeg = -4.0f,
            bodyOffsetYFraction = -0.012f
        )
        PearlMood.LISTEN -> PearlMoodLayerRes(
            R.drawable.pearl_outline_listen,
            R.drawable.pearl_body_listen,
            R.drawable.pearl_face_listen,
            accessoryRotationDeg = 5.0f,
            bodyOffsetYFraction = 0.002f
        )
        PearlMood.CHEER -> PearlMoodLayerRes(
            R.drawable.pearl_outline_cheer,
            R.drawable.pearl_body_cheer,
            R.drawable.pearl_face_cheer,
            accessoryRotationDeg = 0f,
            bodyOffsetYFraction = -0.020f
        )
        PearlMood.SLEEP -> PearlMoodLayerRes(
            R.drawable.pearl_outline_sleep,
            R.drawable.pearl_body_sleep,
            R.drawable.pearl_face_sleep,
            accessoryRotationDeg = -2.5f,
            bodyOffsetYFraction = 0.014f
        )
        PearlMood.THINK -> PearlMoodLayerRes(
            R.drawable.pearl_outline_think,
            R.drawable.pearl_body_think,
            R.drawable.pearl_face_think,
            accessoryRotationDeg = -5.0f,
            bodyOffsetYFraction = 0f
        )
        PearlMood.GUIDE -> PearlMoodLayerRes(
            R.drawable.pearl_outline_guide,
            R.drawable.pearl_body_guide,
            R.drawable.pearl_face_guide,
            accessoryRotationDeg = 1.5f,
            bodyOffsetYFraction = 0f
        )
    }

    @DrawableRes
    fun accessoryDrawableRes(itemId: String): Int? = when (itemId) {
        "hat_straw" -> R.drawable.pearl_hat_straw
        "hat_bow" -> R.drawable.pearl_hat_bow
        "hat_bunny" -> R.drawable.pearl_hat_bunny
        "hat_crown" -> R.drawable.pearl_hat_crown
        "outfit_scarf" -> R.drawable.pearl_outfit_scarf
        "outfit_overalls" -> R.drawable.pearl_outfit_overalls
        "outfit_apron" -> R.drawable.pearl_outfit_apron
        "outfit_cape" -> R.drawable.pearl_outfit_cape
        "charm_sunflower" -> R.drawable.pearl_charm_sunflower
        "charm_bell" -> R.drawable.pearl_charm_bell
        "charm_star" -> R.drawable.pearl_charm_star
        "charm_book" -> R.drawable.pearl_charm_book
        else -> null
    }

    /**
     * 计算独立羊毛毡身体层的柔彩着色滤镜（与白边层、五官层彻底解耦，避免噪点与发灰）。
     */
    fun skinBodyColorFilter(palette: PearlSkinPalette): ColorFilter? {
        if (palette.tintStrength <= 0.01f) return null
        val blended = lerp(Color.White, palette.tintColor, palette.tintStrength.coerceIn(0f, 1f))
        return ColorFilter.tint(blended, BlendMode.Modulate)
    }
}
