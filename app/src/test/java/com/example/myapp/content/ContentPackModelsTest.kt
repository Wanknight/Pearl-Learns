package com.example.myapp.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ContentPackModelsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun paths_normalizeAndBlockTraversal() {
        assertEquals(
            "video/萌芽期/063.The Bath Song.mp4",
            ContentPackPaths.normalizeRelativePath("asset:///video\\萌芽期\\063.The Bath Song.mp4")
        )
        assertEquals(
            "audio/爆发期/016.Old MacDonald Had A Farm.mp3",
            ContentPackPaths.normalizeRelativePath("app/src/main/assets/audio/爆发期/016.Old MacDonald Had A Farm.mp3")
        )
        assertTrue(ContentPackPaths.isHeavyMediaPath("audio/萌芽期/213.Hello Hello!.mp3"))
        assertTrue(ContentPackPaths.isHeavyMediaPath("video/萌芽期/213.Hello Hello!.mp4"))
        assertFalse(ContentPackPaths.isHeavyMediaPath("audio/萌芽期/213.Hello Hello!.vtt"))
        assertFalse(ContentPackPaths.isHeavyMediaPath("voices/hello.mp3"))

        var threw = false
        try {
            ContentPackPaths.normalizeRelativePath("../../etc/passwd")
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue("Expected path traversal to be rejected", threw)
    }

    @Test
    fun manifestParser_roundTripsManifestAndLocalIndex() {
        val manifest = ContentManifest(
            manifestVersion = 3,
            generatedAt = "2027-01-02T00:00:00Z",
            baseUrl = "https://github.com/Wanknight/Pearl-Learns/releases/download/media-store",
            items = listOf(
                ContentMediaItem(
                    relativePath = "audio/萌芽期/213.Hello Hello!.mp3",
                    fileName = "media_111111111111.mp3",
                    url = "https://github.com/Wanknight/Pearl-Learns/releases/download/media-store/media_111111111111.mp3",
                    sha256 = "a".repeat(64),
                    sizeBytes = 3_200_000L,
                    stage = "萌芽期",
                    packId = "S1",
                    mediaType = "audio"
                ),
                ContentMediaItem(
                    relativePath = "video/爆发期/016.Old MacDonald Had A Farm.mp4",
                    fileName = "media_222222222222.mp4",
                    url = "",
                    sha256 = "b".repeat(64),
                    sizeBytes = 68_000_000L,
                    stage = "爆发期",
                    packId = "S3",
                    mediaType = "video"
                )
            )
        )

        val serialized = ContentManifestParser.serialize(manifest)
        val parsed = ContentManifestParser.parse(serialized)
        assertEquals(3, parsed.manifestVersion)
        assertEquals(2, parsed.items.size)
        assertEquals(
            "https://github.com/Wanknight/Pearl-Learns/releases/download/media-store/media_222222222222.mp4",
            parsed.items[1].url
        )

        val localEntries = listOf(
            LocalContentEntry(
                relativePath = "audio/萌芽期/213.Hello Hello!.mp3",
                sha256 = "a".repeat(64),
                sizeBytes = 3_200_000L,
                updatedAtMs = 1_700_000_000_000L
            )
        )
        val parsedLocal = ContentManifestParser.parseLocalIndex(
            ContentManifestParser.serializeLocalIndex(localEntries)
        )
        assertEquals(1, parsedLocal.size)
        assertEquals("a".repeat(64), parsedLocal["audio/萌芽期/213.Hello Hello!.mp3"]?.sha256)
    }

    @Test
    fun syncPlanner_skipsUnchangedDownloadsOnlyDeltaAndFiltersStages() {
        val unchangedSha = "1".repeat(64)
        val oldSha = "2".repeat(64)
        val newSha = "3".repeat(64)
        val s3Sha = "4".repeat(64)

        val remote = ContentManifest(
            manifestVersion = 2,
            baseUrl = "https://example.com/media",
            items = listOf(
                ContentMediaItem(
                    relativePath = "audio/萌芽期/213.Hello Hello!.mp3",
                    fileName = "media_unchanged.mp3",
                    url = "https://example.com/media/media_unchanged.mp3",
                    sha256 = unchangedSha,
                    sizeBytes = 100L,
                    stage = "萌芽期",
                    packId = "S1",
                    mediaType = "audio"
                ),
                ContentMediaItem(
                    relativePath = "video/萌芽期/213.Hello Hello!.mp4",
                    fileName = "media_updated.mp4",
                    url = "https://example.com/media/media_updated.mp4",
                    sha256 = newSha,
                    sizeBytes = 500L,
                    stage = "萌芽期",
                    packId = "S1",
                    mediaType = "video"
                ),
                ContentMediaItem(
                    relativePath = "audio/爆发期/016.Old MacDonald Had A Farm.mp3",
                    fileName = "media_s3.mp3",
                    url = "https://example.com/media/media_s3.mp3",
                    sha256 = s3Sha,
                    sizeBytes = 200L,
                    stage = "爆发期",
                    packId = "S3",
                    mediaType = "audio"
                )
            )
        )

        val localIndex = mapOf(
            "audio/萌芽期/213.Hello Hello!.mp3" to LocalContentEntry("audio/萌芽期/213.Hello Hello!.mp3", unchangedSha, 100L),
            "video/萌芽期/213.Hello Hello!.mp4" to LocalContentEntry("video/萌芽期/213.Hello Hello!.mp4", oldSha, 500L),
            "audio/萌芽期/old_removed.mp3" to LocalContentEntry("audio/萌芽期/old_removed.mp3", "9".repeat(64), 50L)
        )

        val allPlan = ContentSyncPlanner.computeDiff(
            remote = remote,
            localIndex = localIndex,
            localFileMatchesSize = { item -> item.relativePath != "audio/爆发期/016.Old MacDonald Had A Farm.mp3" }
        )
        assertEquals(1, allPlan.upToDate.size)
        assertEquals(2, allPlan.toDownload.size)
        assertEquals(700L, allPlan.totalDownloadBytes)
        assertEquals(listOf("audio/萌芽期/old_removed.mp3"), allPlan.obsoletePaths)

        val s1AudioOnlyPlan = ContentSyncPlanner.computeDiff(
            remote = remote,
            localIndex = localIndex,
            localFileMatchesSize = { true },
            stageFilter = setOf("S1"),
            audioOnly = true
        )
        assertTrue("S1 audio-only should already be up to date", s1AudioOnlyPlan.isUpToDate)
        assertEquals(1, s1AudioOnlyPlan.upToDate.size)

        val summaries = ContentSyncPlanner.summarizeStages(
            remote = remote,
            localIndex = localIndex,
            localFileMatchesSize = { item -> item.relativePath != "audio/爆发期/016.Old MacDonald Had A Farm.mp3" }
        )
        assertEquals(2, summaries.size)
        assertEquals("S1", summaries[0].packId)
        assertEquals(1, summaries[0].installedCount)
        assertEquals(500L, summaries[0].videoPendingBytes)
        assertEquals("S3", summaries[1].packId)
        assertEquals(0, summaries[1].installedCount)
        assertEquals(200L, summaries[1].audioPendingBytes)
    }

    @Test
    fun resolveDownloadUrl_supportsMirrorPrefixWithoutDuplication() {
        val item = ContentMediaItem(
            relativePath = "audio/萌芽期/a.mp3",
            fileName = "media_abc.mp3",
            url = "https://github.com/Wanknight/Pearl-Learns/releases/download/media-store/media_abc.mp3",
            sha256 = "0".repeat(64),
            sizeBytes = 10L,
            stage = "萌芽期",
            packId = "S1",
            mediaType = "audio"
        )
        assertEquals(
            "https://ghproxy.net/https://github.com/Wanknight/Pearl-Learns/releases/download/media-store/media_abc.mp3",
            ContentPackPaths.resolveDownloadUrl(item, "", "https://ghproxy.net/")
        )
        val tempFile = File(tempFolder.root, "016.Old MacDonald Had A Farm.mp3")
        assertTrue(ContentPackPaths.fileUriString(tempFile.absolutePath).startsWith("file://"))
    }
}
