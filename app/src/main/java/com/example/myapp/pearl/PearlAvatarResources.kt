package com.example.myapp.pearl

import androidx.annotation.DrawableRes
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.lerp
import com.example.myapp.R

val LocalPearlCompanion = compositionLocalOf { PearlCompanionState() }

// All anchors are in the same 448 px square as the production WebPs.
internal const val PEARL_CANVAS = 448f
internal data class HatSeat(val x: Int, val y: Int, val tilt: Int, val ribbonX: Int, val ribbonY: Int)
internal data class PinSeat(val x: Int, val y: Int, val tilt: Int)

internal data class PearlArt(
    @DrawableRes val base: Int,
    @DrawableRes val fleece: Int,
    @DrawableRes val edge: Int
)

internal data class PearlPose(
    val hat: HatSeat,
    val pin: PinSeat,
    val none: PearlArt,
    val overalls: PearlArt,
    val scarf: PearlArt,
    val apron: PearlArt,
    val cape: PearlArt
) {
    fun dressed(outfitId: String) = when (outfitId) {
        "outfit_overalls" -> overalls
        "outfit_scarf" -> scarf
        "outfit_apron" -> apron
        "outfit_cape" -> cape
        else -> none
    }
}

object PearlAvatarResources {
    @DrawableRes
    fun backdrop(id: String): Int = when (id) {
        "bg_meadow" -> R.drawable.pearl_bg_meadow
        "bg_barn" -> R.drawable.pearl_bg_barn
        "bg_starry" -> R.drawable.pearl_bg_starry
        else -> R.drawable.pearl_bg_workshop
    }

    @DrawableRes
    fun accessoryDrawableRes(itemId: String): Int? = when (itemId) {
        "hat_straw" -> R.drawable.pearl_hat_straw
        "hat_bow" -> R.drawable.pearl_hat_bow
        "hat_bunny" -> R.drawable.pearl_hat_bunny
        "hat_crown" -> R.drawable.pearl_hat_crown
        "charm_sunflower" -> R.drawable.pearl_charm_sunflower
        "charm_bell" -> R.drawable.pearl_charm_bell
        "charm_star" -> R.drawable.pearl_charm_star
        "charm_book" -> R.drawable.pearl_charm_book
        else -> null
    }

    /**
     * 用伙伴专属颜色给绒毛明度蒙版着色，保留毛毡的纹理和阴影。
     */
    fun fleeceColorFilter(palette: PearlSkinPalette, friend: PearlFriend): ColorFilter? {
        if (palette.tintStrength <= 0.01f) return null
        val blended = lerp(Color.White, palette.furColor(friend), palette.tintStrength.coerceIn(0f, 1f))
        return ColorFilter.tint(blended, BlendMode.Modulate)
    }
}
