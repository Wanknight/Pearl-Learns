package com.example.myapp.runtime

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.ui.components.PearlMascotAvatar
import com.example.myapp.ui.components.PearlMood
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont

typealias SceneRenderer = @Composable (
    scene: CourseScene,
    state: CourseSessionState,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onReplayCurrent: () -> Unit,
    onSelectItem: (Int) -> Unit,
    onAchievedItem: () -> Unit
) -> Unit

/**
 * 线程/Compose 快照安全的可插拔场景渲染器注册表（SceneRendererRegistry）
 */
object SceneRendererRegistry {
    private val renderers = mutableStateMapOf<CourseSceneType, SceneRenderer>()

    fun register(type: CourseSceneType, renderer: SceneRenderer) {
        renderers[type] = renderer
    }

    fun get(type: CourseSceneType): SceneRenderer? = renderers[type]

    fun registeredTypes(): Set<CourseSceneType> = renderers.keys.toSet()

    @Composable
    fun RenderFallbackScene(scene: CourseScene) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            PearlMascotAvatar(mood = PearlMood.WAVE, size = 120.dp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = scene.title,
                fontFamily = PearlDisplayFont,
                fontSize = 24.sp,
                color = PictureBookUiConstants.TEXT_COLOR,
                textAlign = TextAlign.Center
            )
            if (scene.subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = scene.subtitle,
                    fontFamily = PearlBodyFont,
                    fontSize = 16.sp,
                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
