package com.example.myapp.runtime

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapp.curriculum.UnifiedCourseSessionResolver
import com.example.myapp.database.DailyPlan
import com.example.myapp.database.WeekPlan
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class CourseSessionViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val sessionResolver: UnifiedCourseSessionResolver
) : ViewModel() {

    private val controller = CourseRuntimeController()
    val state: StateFlow<CourseSessionState> = controller.state

    private var loadedWeekId: Long = -1L
    private var loadedDayId: Long = -1L

    fun ensureSessionLoaded(weekPlan: WeekPlan, dailyPlan: DailyPlan) {
        if (dailyPlan.weekPlanId != weekPlan.id) return
        if (loadedWeekId == weekPlan.id && loadedDayId == dailyPlan.id && state.value.scenes.isNotEmpty()) {
            return
        }

        viewModelScope.launch {
            val scenes = sessionResolver.resolveSessionScenes(weekPlan, dailyPlan)
            val savedWeekId = savedStateHandle.get<Long>(KEY_WEEK_ID)
            val savedDayId = savedStateHandle.get<Long>(KEY_DAY_ID)
            val isRestoringSameLesson = savedWeekId == weekPlan.id && savedDayId == dailyPlan.id

            controller.loadSession(
                subjectId = weekPlan.subjectId,
                stageId = weekPlan.stageId,
                weekNumber = weekPlan.weekNumber,
                dayNumber = dailyPlan.dayNumber,
                scenes = scenes
            )

            if (isRestoringSameLesson && scenes.isNotEmpty()) {
                val restoredSceneIdx = (savedStateHandle.get<Int>(KEY_SCENE_IDX) ?: 0)
                    .coerceIn(0, scenes.lastIndex)
                controller.jumpToScene(restoredSceneIdx)
                val maxItemIdx = (scenes[restoredSceneIdx].items.size - 1).coerceAtLeast(0)
                val restoredItemIdx = (savedStateHandle.get<Int>(KEY_ITEM_IDX) ?: 0)
                    .coerceIn(0, maxItemIdx)
                controller.selectItemIndex(restoredItemIdx)
            } else {
                persistSnapshot(weekPlan.id, dailyPlan.id, controller.state.value)
            }

            loadedWeekId = weekPlan.id
            loadedDayId = dailyPlan.id
        }
    }

    fun resetForNewLesson() {
        loadedWeekId = -1L
        loadedDayId = -1L
        clearPersistedSnapshot()
    }

    fun nextStep(): CourseSessionState {
        val next = controller.nextStep()
        persistCurrent(next)
        return next
    }

    fun nextItemInCurrentScene(): Boolean {
        val moved = controller.nextItemInCurrentScene()
        if (moved) persistCurrent(controller.state.value)
        return moved
    }

    fun previousItemInCurrentScene(): Boolean {
        val moved = controller.previousItemInCurrentScene()
        if (moved) persistCurrent(controller.state.value)
        return moved
    }

    fun selectItemIndex(index: Int) {
        controller.selectItemIndex(index)
        persistCurrent(controller.state.value)
    }

    fun markCurrentItemAchievedAndAdvance(): CourseSessionState {
        val next = controller.markCurrentItemAchievedAndAdvance()
        persistCurrent(next)
        return next
    }

    private fun persistCurrent(snapshot: CourseSessionState) {
        if (loadedWeekId <= 0L || loadedDayId <= 0L) return
        if (snapshot.isFinished) {
            clearPersistedSnapshot()
        } else {
            persistSnapshot(loadedWeekId, loadedDayId, snapshot)
        }
    }

    private fun persistSnapshot(weekId: Long, dayId: Long, snapshot: CourseSessionState) {
        savedStateHandle[KEY_WEEK_ID] = weekId
        savedStateHandle[KEY_DAY_ID] = dayId
        savedStateHandle[KEY_SCENE_IDX] = snapshot.currentSceneIndex
        savedStateHandle[KEY_ITEM_IDX] = snapshot.currentItemIndex
    }

    private fun clearPersistedSnapshot() {
        savedStateHandle.remove<Long>(KEY_WEEK_ID)
        savedStateHandle.remove<Long>(KEY_DAY_ID)
        savedStateHandle.remove<Int>(KEY_SCENE_IDX)
        savedStateHandle.remove<Int>(KEY_ITEM_IDX)
    }

    companion object {
        private const val KEY_WEEK_ID = "course_week_id"
        private const val KEY_DAY_ID = "course_day_id"
        private const val KEY_SCENE_IDX = "course_scene_idx"
        private const val KEY_ITEM_IDX = "course_item_idx"
    }
}
