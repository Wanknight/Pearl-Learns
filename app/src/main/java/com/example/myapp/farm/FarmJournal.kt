package com.example.myapp.farm

import org.json.JSONArray
import org.json.JSONObject

data class FarmVisit(
    val id: String,
    val session: String,
    val course: FarmCourseId,
    val date: String,
    val completed: Boolean,
    val seconds: Long,
    val trials: List<FarmTrial>,
    val stars: Int = 0,
    val metAnimals: Set<String> = emptySet()
) {
    companion object {
        fun from(state: FarmSessionState, date: String): FarmVisit {
            require(state.isCompleted)
            return FarmVisit(state.visitId, state.sessionId, state.courseId, date, !state.earlyExit,
                state.elapsedMs / 1000, state.trials, metAnimals = state.metAnimals)
        }
    }
}

val FarmOutcome.label: String get() = when (this) {
    FarmOutcome.INDEPENDENT -> "自己做了"
    FarmOutcome.PROMPTED -> "带着做了"
    FarmOutcome.TRY_AGAIN -> "再试试"
    FarmOutcome.NOT_OBSERVED -> "没看清"
    FarmOutcome.UNKNOWN -> "未记录"
}

data class FarmJournal(
    val visits: List<FarmVisit> = emptyList(),
    val discovered: Set<String> = emptySet(),
    val seenGuides: Set<String> = emptySet()
) {
    fun recommend(): FarmCourseId {
        val done = visits.filter { it.completed }.map { it.course }
        val last = visits.firstOrNull() ?: return FarmCourseId.DUCK_HIDE_SEEK
        if (!last.completed) return last.course
        if (last.course == FarmCourseId.BOWL_SHARE && last.trials.any { it.outcome == FarmOutcome.INDEPENDENT })
            return FarmCourseId.TABLE_PLAY
        last.trials.firstOrNull {
            it.task == FarmStageMode.FIND_IN_BUSH && it.outcome == FarmOutcome.TRY_AGAIN
        }?.let { trial ->
            val id = trial.targetId.removePrefix("english_tpr:")
            val solo = listOf(FarmCourseId.DUCK_HIDE_SEEK, FarmCourseId.PIG_HIDE_SEEK,
                FarmCourseId.COW_HIDE_SEEK, FarmCourseId.HORSE_HIDE_SEEK,
                FarmCourseId.SHEEP_BARN_SEEK, FarmCourseId.ROOSTER_BARN_SEEK,
                FarmCourseId.DOG_HIDE_SEEK, FarmCourseId.CAT_HIDE_SEEK,
                FarmCourseId.FROG_POND_SEEK)
            solo.firstOrNull { it.heroAnimal == id && it != last.course }?.let { return it }
        }
        // Activities with props and the open board are always opt-in.
        val route = listOf(
            FarmCourseId.DUCK_HIDE_SEEK, FarmCourseId.PIG_HIDE_SEEK,
            FarmCourseId.LISTEN_MIX, FarmCourseId.PARADE,
            FarmCourseId.COW_HIDE_SEEK, FarmCourseId.HORSE_HIDE_SEEK,
            FarmCourseId.MEADOW_MIX, FarmCourseId.BOWL_SHARE,
            FarmCourseId.SHEEP_BARN_SEEK, FarmCourseId.ROOSTER_BARN_SEEK,
            FarmCourseId.BARN_MIX, FarmCourseId.MEMORY,
            FarmCourseId.DOG_HIDE_SEEK, FarmCourseId.CAT_HIDE_SEEK,
            FarmCourseId.FROG_POND_SEEK, FarmCourseId.YARD_MIX, FarmCourseId.POND_MIX,
            FarmCourseId.PARTY_PARADE, FarmCourseId.BIG_FRIENDS_QUIZ
        )
        return route.firstOrNull { it !in done } ?: route.maxBy { done.indexOf(it) }
    }

    fun handoff(): String? = visits.firstOrNull()?.let { last ->
        val observed = last.trials.lastOrNull { it.outcome != null }?.outcome?.label
        val detail = observed ?: if (last.completed) "已玩过" else "上次玩到一半"
        "${last.course.title} · $detail"
    }

    fun updateObservation(visitId: String, stepId: String, outcome: FarmOutcome?): FarmJournal {
        return copy(visits = visits.map { visit ->
            if (visit.id != visitId) visit else visit.copy(trials = visit.trials.map {
                if (it.stepId == stepId) it.copy(outcome = outcome) else it
            })
        })
    }

    // Screen choices never count as caregiver observations. Include no same-round examples in the denominator.
    fun evidence(targetId: String, task: FarmStageMode): Pair<Int, Int> {
        val eligible = visits.flatMap { it.trials }.filter {
            it.targetId == targetId && it.task == task && !it.sameSessionDemoShown &&
                it.outcome in listOf(FarmOutcome.INDEPENDENT, FarmOutcome.PROMPTED, FarmOutcome.TRY_AGAIN)
        }
        return eligible.count { it.outcome == FarmOutcome.INDEPENDENT } to eligible.size
    }

    fun encode(): String = JSONObject().apply {
        put("version", 1)
        put("discovered", JSONArray(discovered.toList()))
        put("seenGuides", JSONArray(seenGuides.toList()))
        put("visits", JSONArray().apply {
            visits.forEach { v ->
                put(JSONObject().apply {
                    put("id", v.id)
                    put("session", v.session)
                    put("course", v.course.unitId)
                    put("date", v.date)
                    put("completed", v.completed)
                    put("seconds", v.seconds)
                    put("stars", v.stars)
                    put("met", JSONArray(v.metAnimals.toList()))
                    put("trials", JSONArray().apply {
                        v.trials.forEach { trial ->
                            put(JSONObject().apply {
                                put("step", trial.stepId)
                                put("target", trial.targetId)
                                put("task", trial.task.name)
                                put("demo", trial.sameSessionDemoShown)
                                put("animal", trial.animal)
                                put("first", trial.firstTap)
                                put("outcome", trial.outcome?.name)
                            })
                        }
                    })
                })
            }
        })
    }.toString()

    companion object {
        fun decode(raw: String?): FarmJournal {
            if (raw.isNullOrBlank()) return FarmJournal()
            val root = runCatching { JSONObject(raw) }.getOrNull() ?: return FarmJournal()
            val array = root.optJSONArray("visits") ?: JSONArray()
            val animals = root.optJSONArray("discovered") ?: JSONArray()
            val visits = (0 until array.length()).mapNotNull { i ->
                runCatching {
                    val obj = array.getJSONObject(i)
                    val trials = obj.getJSONArray("trials")
                    FarmVisit(obj.getString("id"), obj.getString("session"),
                        FarmCourseId.entries.first { it.unitId == obj.getString("course") },
                        obj.getString("date"), obj.getBoolean("completed"), obj.getLong("seconds"),
                        (0 until trials.length()).map { j ->
                            val t = trials.getJSONObject(j)
                            FarmTrial(t.getString("step"), t.getString("target"),
                                FarmStageMode.valueOf(t.getString("task")), t.getBoolean("demo"),
                                t.getString("animal"), t.optString("first").ifBlank { null },
                                FarmOutcome.entries.find { it.name == t.optString("outcome") })
                        }, obj.optInt("stars"), obj.optJSONArray("met")?.let { met ->
                            (0 until met.length()).map { met.getString(it) }.toSet()
                        }.orEmpty())
                }.getOrNull()
            }
            val seen = root.optJSONArray("seenGuides")?.let { arr ->
                (0 until arr.length()).map { arr.getString(it) }.toSet()
            }.orEmpty()
            return FarmJournal(visits, (0 until animals.length()).map { animals.getString(it) }.toSet(), seen)
        }
    }
}
