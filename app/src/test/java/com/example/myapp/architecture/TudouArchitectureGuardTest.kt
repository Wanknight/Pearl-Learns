package com.example.myapp.architecture

import androidx.compose.ui.graphics.Color
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.pearl.PearlAvatarResources
import com.example.myapp.pearl.PearlCompanionCatalog
import com.example.myapp.pearl.PearlCosmeticSlot
import com.example.myapp.pearl.PearlFriend
import com.example.myapp.pearl.pearlPose
import com.example.myapp.ui.components.PearlMood
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.pow

class TudouArchitectureGuardTest {

    @Test
    fun pearlArtworkGuard_allCompanionsHaveDistinctPosesAndCompleteWardrobes() {
        val images = mutableSetOf<Int>()
        for (friend in PearlFriend.entries) {
            for (mood in PearlMood.entries) {
                val pose = pearlPose(friend, mood)
                for (item in PearlCompanionCatalog.itemsFor(PearlCosmeticSlot.OUTFIT)) {
                    val art = pose.dressed(item.id)
                    for (res in listOf(art.base, art.fleece, art.edge)) {
                        assertTrue("Repeated artwork for $friend $mood ${item.id}", images.add(res))
                    }
                }
                assertTrue(pose.hat.y >= 80 && pose.hat.x in 80..368)
                assertTrue(pose.hat.ribbonX in 49..399 && pose.hat.ribbonY in 57..399)
                assertTrue(pose.pin.x in 37..411 && pose.pin.y in 37..411)
            }
        }
        for (item in PearlCompanionCatalog.items.filterNot { it.isDefaultNone }) {
            when (item.slot) {
                PearlCosmeticSlot.OUTFIT -> Unit // Checked for every pose above
                PearlCosmeticSlot.SKIN -> {
                    val palette = PearlCompanionCatalog.skinPaletteFor(item.id)
                    if (item.id == "skin_cream") {
                        assertTrue(palette.tintStrength == 0f)
                    } else {
                        assertTrue(palette.tintStrength > 0f)
                        val colors = PearlFriend.entries.map { palette.furColor(it) }
                        assertTrue("Missing companion colors for ${item.id}", colors.distinct().size == colors.size)
                    }
                }
                PearlCosmeticSlot.BACKDROP -> assertTrue(images.add(PearlAvatarResources.backdrop(item.id)))
                else -> assertTrue(images.add(requireNotNull(PearlAvatarResources.accessoryDrawableRes(item.id))))
            }
        }
    }

    private fun resolveAppModuleRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "src/main/java").exists()) {
            cwd
        } else {
            File(cwd, "app")
        }
    }

    private fun allMainKotlinFiles(): List<File> {
        val javaRoot = File(resolveAppModuleRoot(), "src/main/java")
        assertTrue("Expected src/main/java at ${javaRoot.absolutePath}", javaRoot.exists())
        return javaRoot.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
    }

    @Test
    fun typographyGuard_forbidsCursiveAndSerifAcrossEntireApp() {
        val violations = mutableListOf<String>()
        val forbidden = listOf("FontFamily.Cursive", "FontFamily.Serif")
        for (file in allMainKotlinFiles()) {
            file.readLines().forEachIndexed { idx, line ->
                for (token in forbidden) {
                    if (line.contains(token)) {
                        violations += "${file.name}:${idx + 1} uses forbidden $token"
                    }
                }
            }
        }
        assertTrue(
            "Forbidden non-pedagogical fonts detected:\n${violations.joinToString("\n")}",
            violations.isEmpty()
        )
    }

    @Test
    fun layerBoundaryGuard_uiFilesMustNotImportDatabaseDaosOrRawHttp() {
        val violations = mutableListOf<String>()
        val uiFiles = allMainKotlinFiles().filter { f ->
            val norm = f.invariantSeparatorsPath
            norm.contains("/ui/") ||
                norm.contains("/navigation/") ||
                f.name.endsWith("Screen.kt") ||
                f.name == "MainActivity.kt"
        }

        val bannedImports = listOf(
            "import com.example.myapp.database.AppDatabase",
            "Dao",
            "import java.net.HttpURLConnection"
        )

        for (file in uiFiles) {
            file.readLines().forEachIndexed { idx, line ->
                val trimmed = line.trim()
                if (trimmed.startsWith("import ")) {
                    for (banned in bannedImports) {
                        if (trimmed.contains(banned)) {
                            violations += "${file.name}:${idx + 1} violates UI layer boundary: $trimmed"
                        }
                    }
                }
            }
        }
        assertTrue(
            "UI layer boundary violations (UI must go through ViewModel/Store, not Database/DAO/HTTP):\n${violations.joinToString("\n")}",
            violations.isEmpty()
        )
    }

    @Test
    fun securityGuard_noDebugLoopbackEndpointsInUiOrNavigation() {
        val violations = mutableListOf<String>()
        val uiFiles = allMainKotlinFiles().filter { f ->
            val norm = f.invariantSeparatorsPath
            norm.contains("/ui/") || norm.contains("/navigation/") || f.name.endsWith("Screen.kt")
        }
        for (file in uiFiles) {
            file.readLines().forEachIndexed { idx, line ->
                if (line.contains("10.0.2.2") || line.contains("localhost:")) {
                    violations += "${file.name}:${idx + 1} leaks debug endpoint: ${line.trim()}"
                }
            }
        }
        assertTrue(
            "Debug endpoints leaked into user-facing UI:\n${violations.joinToString("\n")}",
            violations.isEmpty()
        )
    }

    @Test
    fun resourceHygieneGuard_onlyValidAndroidResDirectoriesExist() {
        val resRoot = File(resolveAppModuleRoot(), "src/main/res")
        assertTrue("Expected src/main/res at ${resRoot.absolutePath}", resRoot.exists())
        val allowedPrefixes = setOf(
            "anim", "animator", "color", "drawable", "font", "interpolator",
            "layout", "menu", "mipmap", "navigation", "plurals", "raw",
            "transition", "values", "xml"
        )
        val invalidDirs = resRoot.listFiles()
            ?.filter { it.isDirectory }
            ?.map { it.name }
            ?.filter { dirName ->
                val baseType = dirName.substringBefore('-')
                baseType !in allowedPrefixes || dirName == "mipmap"
            }
            .orEmpty()

        assertTrue(
            "Illegal non-AAPT2 resource directories found: $invalidDirs",
            invalidDirs.isEmpty()
        )
    }

    @Test
    fun wcagContrastGuard_allCraftedPaperAndInkPairsPassWcagAA() {
        val requiredPairs = listOf(
            Triple("CardboardBase / InkPrimary", CraftedPalette.CardboardBase, CraftedPalette.InkPrimary),
            Triple("PaperSheetWarm / InkPrimary", CraftedPalette.PaperSheetWarm, CraftedPalette.InkPrimary),
            Triple("PaperSheetWarm / InkSecondary", CraftedPalette.PaperSheetWarm, CraftedPalette.InkSecondary),
            Triple("PaperSheetWarm / InkAccentCoral", CraftedPalette.PaperSheetWarm, CraftedPalette.InkAccentCoral),
            Triple("PaperSheetWarm / InkSuccessForest", CraftedPalette.PaperSheetWarm, CraftedPalette.InkSuccessForest),
            Triple("CardboardBase / InkErrorBerry", CraftedPalette.CardboardBase, CraftedPalette.InkErrorBerry),
            Triple("PeachPaper / InkPrimary", CraftedPalette.PeachPaper, CraftedPalette.InkPrimary),
            Triple("SkyPaper / InkPrimary", CraftedPalette.SkyPaper, CraftedPalette.InkPrimary),
            Triple("MintFelt / InkPrimary", CraftedPalette.MintFelt, CraftedPalette.InkPrimary),
            Triple("ButterTape / InkPrimary", CraftedPalette.ButterTape, CraftedPalette.InkPrimary),
            Triple("TerracottaHero / InkOnHero", CraftedPalette.TerracottaHero, CraftedPalette.InkOnHero)
        )

        val failures = mutableListOf<String>()
        for ((name, bg, fg) in requiredPairs) {
            val ratio = contrastRatio(bg, fg)
            if (ratio < 4.5) {
                failures += "$name contrast=${String.format("%.2f", ratio)}:1 (< 4.5:1 WCAG AA)"
            }
        }
        assertTrue(
            "WCAG 2.1 AA contrast failures:\n${failures.joinToString("\n")}",
            failures.isEmpty()
        )
    }

    @Test
    fun curriculumIntegrityGuard_allUnitManifestsHaveValidWindowsAndMetadata() {
        val assetsRoot = File(resolveAppModuleRoot(), "src/main/assets")
        val manifestsDir = File(assetsRoot, "tpr_clips/manifests")
        if (!manifestsDir.exists()) return

        val unitFiles = manifestsDir.walkTopDown()
            .filter { it.isFile && it.extension == "json" && it.name.startsWith("S") }
            .toList()
        assertTrue("Expected unit manifests under ${manifestsDir.path}", unitFiles.isNotEmpty())

        val errors = mutableListOf<String>()
        for (file in unitFiles) {
            val json = JSONObject(file.readText(Charsets.UTF_8))
            val unitId = json.optString("unitId", file.nameWithoutExtension)
            val unitType = json.optString("unitType", "SONG_UNIT")

            if (unitType == "SONG_UNIT") {
                val master = json.optJSONObject("primaryMaster")
                if (master == null) {
                    errors += "$unitId missing primaryMaster"
                } else {
                    val audioAsset = master.optString("audioAsset")
                    if (audioAsset.isBlank() || !File(assetsRoot, audioAsset).exists()) {
                        errors += "$unitId references missing audioAsset: $audioAsset"
                    }
                    val vttPath = master.optString("vttPath")
                    if (vttPath.isNotBlank() && !File(assetsRoot, vttPath).exists()) {
                        errors += "$unitId references missing vttPath: $vttPath"
                    }
                }
            }

            val vocabArr = json.optJSONArray("vocabulary")
            if (vocabArr == null || vocabArr.length() == 0) {
                errors += "$unitId has empty vocabulary"
            } else {
                for (i in 0 until vocabArr.length()) {
                    val item = vocabArr.getJSONObject(i)
                    val key = item.optString("commandKey")
                    val startMs = item.optLong("clipStartMs", -1L)
                    val endMs = item.optLong("clipEndMs", -1L)
                    if (startMs < 0L || endMs <= startMs) {
                        errors += "$unitId[$key] invalid audio window [$startMs..$endMs]"
                    }
                    if (item.optString("displayEn").isBlank() || item.optString("displayZh").isBlank()) {
                        errors += "$unitId[$key] missing bilingual displayEn/displayZh"
                    }
                }
            }
        }

        assertTrue(
            "Curriculum manifest integrity errors:\n${errors.joinToString("\n")}",
            errors.isEmpty()
        )
    }

    private fun contrastRatio(c1: Color, c2: Color): Double {
        val l1 = relativeLuminance(c1)
        val l2 = relativeLuminance(c2)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(c: Color): Double {
        fun channel(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    }
}
