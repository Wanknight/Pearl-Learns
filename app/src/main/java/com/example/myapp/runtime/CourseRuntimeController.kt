package com.example.myapp.runtime

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 通用课堂运行时状态机（纯 Kotlin，可独立于 Android 框架进行单元测试）
 * 统一管理多场景流转、多词卡轮播、互动得星与通关状态
 */
class CourseRuntimeController(
    initialState: CourseSessionState = CourseSessionState()
) {
    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<CourseSessionState> = _state.asStateFlow()

    fun loadSession(
        subjectId: String,
        stageId: String,
        weekNumber: Int,
        dayNumber: Int,
        scenes: List<CourseScene>
    ) {
        _state.value = CourseSessionState(
            subjectId = subjectId,
            stageId = stageId,
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            scenes = scenes,
            currentSceneIndex = 0,
            currentItemIndex = 0,
            starsEarned = 0,
            completedItemIds = emptySet(),
            isFinished = false
        )
    }

    /**
     * 推进到当前场景的下一张词卡；若已是当前场景最后一张，则进入下一个场景；若已是最后一个场景则标记完成
     */
    fun nextStep(): CourseSessionState {
        val current = _state.value
        if (current.scenes.isEmpty() || current.isFinished) return current

        val updated = when {
            current.hasNextItemInScene -> current.copy(
                currentItemIndex = current.currentItemIndex + 1
            )
            current.hasNextScene -> current.copy(
                currentSceneIndex = current.currentSceneIndex + 1,
                currentItemIndex = 0
            )
            else -> current.copy(
                isFinished = true,
                starsEarned = current.starsEarned + 3
            )
        }
        _state.value = updated
        return updated
    }

    fun nextItemInCurrentScene(): Boolean {
        val current = _state.value
        if (!current.hasNextItemInScene) return false
        _state.value = current.copy(currentItemIndex = current.currentItemIndex + 1)
        return true
    }

    fun previousItemInCurrentScene(): Boolean {
        val current = _state.value
        if (!current.hasPreviousItemInScene) return false
        _state.value = current.copy(currentItemIndex = current.currentItemIndex - 1)
        return true
    }

    fun selectItemIndex(index: Int) {
        val current = _state.value
        val max = (current.currentScene?.items?.size ?: 0) - 1
        if (max < 0) return
        _state.value = current.copy(currentItemIndex = index.coerceIn(0, max))
    }

    fun jumpToScene(sceneIndex: Int) {
        val current = _state.value
        if (sceneIndex !in current.scenes.indices) return
        _state.value = current.copy(
            currentSceneIndex = sceneIndex,
            currentItemIndex = 0
        )
    }

    /**
     * 家长确认「宝宝做到了」：单次原子状态更新（记录完成 + 奖励 1 颗星 + 推进下一步，无双次状态闪烁）
     */
    fun markCurrentItemAchievedAndAdvance(): CourseSessionState {
        val current = _state.value
        if (current.scenes.isEmpty() || current.isFinished) return current
        val itemId = current.currentItem?.itemId
        val alreadyAwarded = itemId != null && current.completedItemIds.contains(itemId)
        val newStars = if (itemId != null && !alreadyAwarded) current.starsEarned + 1 else current.starsEarned
        val newCompleted = if (itemId != null) current.completedItemIds + itemId else current.completedItemIds

        val updated = when {
            current.hasNextItemInScene -> current.copy(
                currentItemIndex = current.currentItemIndex + 1,
                starsEarned = newStars,
                completedItemIds = newCompleted
            )
            current.hasNextScene -> current.copy(
                currentSceneIndex = current.currentSceneIndex + 1,
                currentItemIndex = 0,
                starsEarned = newStars,
                completedItemIds = newCompleted
            )
            else -> current.copy(
                isFinished = true,
                starsEarned = newStars + 3,
                completedItemIds = newCompleted
            )
        }
        _state.value = updated
        return updated
    }
}
