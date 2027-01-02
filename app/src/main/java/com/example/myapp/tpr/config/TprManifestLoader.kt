package com.example.myapp.tpr.config

import android.content.Context
import android.util.Log
import com.example.myapp.content.MediaAssetResolver
import com.example.myapp.tpr.mapping.TprClipMapping
import org.json.JSONArray
import org.json.JSONObject

class TprManifestLoader(
    private val context: Context
) {
    private val resolver = MediaAssetResolver.getInstance(context)

    fun loadCurriculumIndex(): List<TprCurriculumIndexEntry> {
        return try {
            val raw = resolver.readTextOrNull("tpr_clips/manifests/curriculum_index.json")
                ?: return emptyList()
            parseCurriculumIndex(raw)
        } catch (e: Exception) {
            Log.w("TprManifestLoader", "curriculum_index.json not found or invalid: ${e.message}")
            emptyList()
        }
    }

    fun loadUnitSpec(stageId: String, weekNo: Int): TprSongUnitSpec? {
        val indexEntry = loadCurriculumIndex().firstOrNull {
            it.stageId.equals(stageId, ignoreCase = true) && it.weekNo == weekNo
        }
        val stageFolder = TprClipMapping.stageNameForStageId(stageId)
        val defaultPath = "tpr_clips/manifests/$stageFolder/${stageId.uppercase()}-W${weekNo.toString().padStart(2, '0')}.json"
        val candidatePath = indexEntry?.manifestPath ?: defaultPath

        return try {
            val raw = resolver.readTextOrNull(candidatePath) ?: return null
            parseSongUnitSpec(raw, fallbackStageId = stageId, fallbackWeekNo = weekNo)
        } catch (e: Exception) {
            Log.w("TprManifestLoader", "Unit spec not found: $candidatePath (${e.message})")
            null
        }
    }

    fun loadStageUnits(stageId: String): List<TprSongUnitSpec> {
        val entries = loadCurriculumIndex().filter { it.stageId.equals(stageId, ignoreCase = true) }
        return entries.mapNotNull { entry ->
            try {
                val raw = resolver.readTextOrNull(entry.manifestPath) ?: return@mapNotNull null
                parseSongUnitSpec(raw, fallbackStageId = entry.stageId, fallbackWeekNo = entry.weekNo)
            } catch (e: Exception) {
                Log.w("TprManifestLoader", "Failed to load unit ${entry.manifestPath}: ${e.message}")
                null
            }
        }.sortedBy { it.weekNo }
    }

    fun loadStage1WeekManifest(weekNo: Int): TprWeekManifest {
        return loadWeekManifest("S1", weekNo)
    }

    fun loadWeekManifest(stageId: String, weekNo: Int): TprWeekManifest {
        val unitSpec = loadUnitSpec(stageId, weekNo)
        if (unitSpec != null) {
            return unitSpec.toWeekManifest()
        }

        val stageFolder = TprClipMapping.stageNameForStageId(stageId)
        val fileName = "tpr_clips/manifests/$stageFolder/${stageId.uppercase()}-W${weekNo.toString().padStart(2, '0')}.json"
        return try {
            val raw = resolver.readTextOrNull(fileName)
                ?: throw IllegalStateException("Manifest not found: $fileName")
            parseWeekManifest(raw, fallbackStageId = stageId, fallbackWeekNo = weekNo)
        } catch (e: Exception) {
            Log.w("TprManifestLoader", "Manifest file not found: $fileName, creating fallback manifest")
            createFallbackManifest(stageId, weekNo)
        }
    }

    private fun createFallbackManifest(stageId: String, weekNo: Int): TprWeekManifest {
        val stageFolder = TprClipMapping.stageNameForStageId(stageId)
        val audioBasePath = "audio/$stageFolder"
        val videoBasePath = "video/$stageFolder"

        val songName = when (stageId.uppercase()) {
            "S1" -> when (weekNo) {
                1 -> "213.Hello Hello!"
                2 -> "023.One Little Finger"
                3 -> "013.Head Shoulders Knees & Toes (Learn It)"
                5 -> "189.Open Shut Them"
                6 -> "091.Walking Walking"
                7 -> "063.The Bath Song"
                8 -> "040.Put On Your Shoes"
                else -> "213.Hello Hello!"
            }
            "S2" -> when (weekNo) {
                1 -> "069.Make A Circle"
                2 -> "154.Follow Me"
                3 -> "209.Open Shut Them #4"
                else -> "047.Skidamarink (Animated Version)"
            }
            "S3" -> when (weekNo) {
                1 -> "016.Old MacDonald Had A Farm"
                else -> "001.Five Little Monkeys"
            }
            else -> "213.Hello Hello!"
        }

        val vocabularies = listOf("clap", "stretch", "touch-toes", "turn-around")
        val clips = mutableListOf<TprClipSpec>()
        for (dayNo in 1..7) {
            for (vocab in vocabularies) {
                clips.add(
                    TprClipSpec(
                        stageId = stageId,
                        weekNo = weekNo,
                        dayNo = dayNo,
                        commandKey = vocab,
                        media = TprClipMediaType.AUDIO,
                        masterAssetPath = "$audioBasePath/$songName.mp3",
                        startMs = 0,
                        endMs = 60_000,
                        outputAssetPath = "$audioBasePath/$songName.mp3",
                        trace = TprClipTrace(sourceSongId = songName.take(3))
                    )
                )
                if (dayNo <= 3) {
                    clips.add(
                        TprClipSpec(
                            stageId = stageId,
                            weekNo = weekNo,
                            dayNo = dayNo,
                            commandKey = vocab,
                            media = TprClipMediaType.VIDEO,
                            masterAssetPath = "$videoBasePath/$songName.mp4",
                            startMs = 0,
                            endMs = 60_000,
                            outputAssetPath = "$videoBasePath/$songName.mp4",
                            trace = TprClipTrace(sourceSongId = songName.take(3))
                        )
                    )
                }
            }
        }
        return TprWeekManifest(stageId = stageId, weekNo = weekNo, clips = clips)
    }

    companion object {
        fun parseCurriculumIndex(rawJson: String): List<TprCurriculumIndexEntry> {
            val root = JSONObject(rawJson.trim())
            val unitsArray = root.optJSONArray("units") ?: return emptyList()
            val result = ArrayList<TprCurriculumIndexEntry>(unitsArray.length())
            for (i in 0 until unitsArray.length()) {
                val obj = unitsArray.optJSONObject(i) ?: continue
                val unitId = obj.optString("unitId").orEmpty()
                val stageId = obj.optString("stageId").orEmpty()
                val weekNo = obj.optInt("weekNo", 0)
                val manifestPath = obj.optString("manifestPath").orEmpty()
                if (stageId.isNotBlank() && weekNo > 0 && manifestPath.isNotBlank()) {
                    result.add(
                        TprCurriculumIndexEntry(
                            unitId = unitId.ifBlank { "${stageId}-W${weekNo.toString().padStart(2, '0')}" },
                            stageId = stageId,
                            weekNo = weekNo,
                            manifestPath = manifestPath
                        )
                    )
                }
            }
            return result
        }

        fun parseSongUnitSpec(
            rawJson: String,
            fallbackStageId: String,
            fallbackWeekNo: Int
        ): TprSongUnitSpec? {
            val trimmed = rawJson.trim()
            if (!trimmed.startsWith("{")) return null
            val obj = JSONObject(trimmed)
            val schemaVersion = obj.optInt("schemaVersion", 1)
            val hasVocabArray = obj.has("vocabulary")
            if (schemaVersion < 2 && !hasVocabArray) return null

            val stageId = obj.optString("stageId").takeIf { it.isNotBlank() } ?: fallbackStageId
            val weekNo = obj.optInt("weekNo").takeIf { it > 0 } ?: fallbackWeekNo
            val unitId = obj.optString("unitId").takeIf { it.isNotBlank() }
                ?: "${stageId}-W${weekNo.toString().padStart(2, '0')}"
            val unitTypeRaw = obj.optString("unitType", "SONG_UNIT").uppercase()
            val unitType = if (unitTypeRaw == "REVIEW_UNIT") TprUnitType.REVIEW_UNIT else TprUnitType.SONG_UNIT

            val primaryMaster = obj.optJSONObject("primaryMaster")?.let(::parseSongMaster)
            val challengeMaster = obj.optJSONObject("challengeMaster")?.let(::parseSongMaster)

            val vocabArray = obj.optJSONArray("vocabulary") ?: JSONArray()
            val vocabList = ArrayList<TprUnitVocabItem>(vocabArray.length())
            for (i in 0 until vocabArray.length()) {
                val itemObj = vocabArray.optJSONObject(i) ?: continue
                val commandKey = itemObj.optString("commandKey").orEmpty()
                if (commandKey.isBlank()) continue
                val metaFallback = TprCommandCatalog.find(commandKey)
                val clipStartMs = itemObj.optLong("clipStartMs", 0L)
                val clipEndMs = itemObj.optLong("clipEndMs", 30_000L)
                val videoStartMs = itemObj.optLong("videoStartMs", clipStartMs)
                val videoEndMs = itemObj.optLong("videoEndMs", clipEndMs)
                val windowsArray = itemObj.optJSONArray("songTimelineWindows")
                val windows = if (windowsArray != null) {
                    (0 until windowsArray.length()).mapNotNull { wIdx ->
                        val wObj = windowsArray.optJSONObject(wIdx) ?: return@mapNotNull null
                        val s = wObj.optLong("startMs", -1L)
                        val e = wObj.optLong("endMs", -1L)
                        if (s >= 0 && e > s) TprTimelineWindow(s, e) else null
                    }
                } else {
                    listOf(TprTimelineWindow(clipStartMs, clipEndMs))
                }

                vocabList.add(
                    TprUnitVocabItem(
                        commandKey = commandKey,
                        order = itemObj.optInt("order", i + 1),
                        part = itemObj.optInt("part", 1).coerceIn(1, 2),
                        displayEn = itemObj.optString("displayEn").takeIf { it.isNotBlank() } ?: metaFallback.displayEn,
                        displayZh = itemObj.optString("displayZh").takeIf { it.isNotBlank() } ?: metaFallback.displayZh,
                        lyricLine = itemObj.optString("lyricLine").takeIf { it.isNotBlank() } ?: metaFallback.lyricLine,
                        gestureHint = itemObj.optString("gestureHint").takeIf { it.isNotBlank() } ?: metaFallback.gestureHint,
                        motionType = itemObj.optString("motionType").takeIf { it.isNotBlank() } ?: metaFallback.motionType,
                        lottieAsset = itemObj.optString("lottieAsset").takeIf { it.isNotBlank() && it != "null" },
                        clipStartMs = clipStartMs,
                        clipEndMs = clipEndMs,
                        videoStartMs = videoStartMs,
                        videoEndMs = videoEndMs,
                        songTimelineWindows = windows,
                        audioAssetOverride = itemObj.optString("audioAssetOverride").takeIf { it.isNotBlank() && it != "null" },
                        videoAssetOverride = itemObj.optString("videoAssetOverride").takeIf { it.isNotBlank() && it != "null" },
                        vttPathOverride = itemObj.optString("vttPathOverride").takeIf { it.isNotBlank() && it != "null" }
                    )
                )
            }

            return TprSongUnitSpec(
                schemaVersion = schemaVersion.coerceAtLeast(2),
                unitId = unitId,
                stageId = stageId,
                weekNo = weekNo,
                unitType = unitType,
                title = obj.optString("title").takeIf { it.isNotBlank() } ?: "第${weekNo}周",
                coreSong = obj.optString("coreSong").orEmpty(),
                coreGoal = obj.optString("coreGoal").orEmpty(),
                ageRangeMonths = obj.optString("ageRangeMonths").takeIf { it.isNotBlank() } ?: "12-18",
                lifeSceneTip = obj.optString("lifeSceneTip").orEmpty(),
                primaryMaster = primaryMaster,
                challengeMaster = challengeMaster,
                vocabulary = vocabList.sortedBy { it.order }
            )
        }

        private fun parseSongMaster(obj: JSONObject): TprSongMaster? {
            val audioAsset = obj.optString("audioAsset").orEmpty()
            if (audioAsset.isBlank()) return null
            return TprSongMaster(
                sourceSongId = obj.optString("sourceSongId").orEmpty(),
                audioAsset = audioAsset,
                videoAsset = obj.optString("videoAsset").takeIf { it.isNotBlank() && it != "null" },
                vttPath = obj.optString("vttPath").takeIf { it.isNotBlank() && it != "null" },
                fullSongStartMs = obj.optLong("fullSongStartMs", 0L),
                fullSongEndMs = obj.optLong("fullSongEndMs", Long.MAX_VALUE)
            )
        }

        fun parseWeekManifest(rawJson: String, fallbackStageId: String, fallbackWeekNo: Int): TprWeekManifest {
            val trimmed = rawJson.trim()
            if (trimmed.startsWith("{")) {
                val unitSpec = parseSongUnitSpec(trimmed, fallbackStageId, fallbackWeekNo)
                if (unitSpec != null) {
                    return unitSpec.toWeekManifest()
                }
                return parseWeekManifestFromObject(JSONObject(trimmed), fallbackStageId, fallbackWeekNo)
            }
            return parseWeekManifestFromArray(JSONArray(trimmed), fallbackStageId, fallbackWeekNo)
        }

        private fun parseWeekManifestFromObject(
            obj: JSONObject,
            fallbackStageId: String,
            fallbackWeekNo: Int
        ): TprWeekManifest {
            val stageId = obj.optString("stageId").takeIf { it.isNotBlank() } ?: fallbackStageId
            val weekNo = obj.optInt("weekNo").takeIf { it > 0 } ?: fallbackWeekNo
            val clipsArray = obj.optJSONArray("clips") ?: obj.optJSONArray("items") ?: JSONArray()
            val clips = parseClipsArray(clipsArray, stageId, weekNo)
            return TprWeekManifest(stageId = stageId, weekNo = weekNo, clips = clips)
        }

        private fun parseWeekManifestFromArray(
            array: JSONArray,
            fallbackStageId: String,
            fallbackWeekNo: Int
        ): TprWeekManifest {
            val clips = parseClipsArray(array, fallbackStageId, fallbackWeekNo)
            return TprWeekManifest(stageId = fallbackStageId, weekNo = fallbackWeekNo, clips = clips)
        }

        private fun parseClipsArray(array: JSONArray, stageId: String, weekNo: Int): List<TprClipSpec> {
            val result = ArrayList<TprClipSpec>(array.length())
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val dayNo = item.optInt("dayNo", item.optInt("dayNumber", 0))
                val commandKey = item.optString("commandKey").orEmpty()
                val mediaRaw = item.optString("media").orEmpty().lowercase()
                val media = when (mediaRaw) {
                    "audio" -> TprClipMediaType.AUDIO
                    "video" -> TprClipMediaType.VIDEO
                    else -> TprClipMediaType.AUDIO
                }
                val masterAssetPath = item.optString("masterAssetPath").orEmpty()
                val startMs = item.optLong("startMs", -1L)
                val endMs = item.optLong("endMs", -1L)
                val outputAssetPath = item.optString("outputAssetPath", item.optString("outputClipPath")).orEmpty()
                val trace = item.optJSONObject("trace")?.let { traceObj ->
                    TprClipTrace(
                        vttPath = traceObj.optString("vttPath").takeIf { it.isNotBlank() },
                        vttCueId = traceObj.optString("vttCueId").takeIf { it.isNotBlank() },
                        sourceSongId = traceObj.optString("sourceSongId").takeIf { it.isNotBlank() },
                        displayEn = traceObj.optString("displayEn").takeIf { it.isNotBlank() },
                        displayZh = traceObj.optString("displayZh").takeIf { it.isNotBlank() },
                        lyricLine = traceObj.optString("lyricLine").takeIf { it.isNotBlank() },
                        gestureHint = traceObj.optString("gestureHint").takeIf { it.isNotBlank() },
                        motionType = traceObj.optString("motionType").takeIf { it.isNotBlank() },
                        lottieAsset = traceObj.optString("lottieAsset").takeIf { it.isNotBlank() }
                    )
                }

                if (dayNo in 1..7 && commandKey.isNotBlank() && masterAssetPath.isNotBlank() && outputAssetPath.isNotBlank()) {
                    result.add(
                        TprClipSpec(
                            stageId = item.optString("stageId").takeIf { it.isNotBlank() } ?: stageId,
                            weekNo = item.optInt("weekNo").takeIf { it > 0 } ?: weekNo,
                            dayNo = dayNo,
                            commandKey = commandKey,
                            media = media,
                            masterAssetPath = masterAssetPath,
                            startMs = startMs,
                            endMs = endMs,
                            outputAssetPath = outputAssetPath,
                            trace = trace
                        )
                    )
                }
            }
            return result
        }
    }
}
