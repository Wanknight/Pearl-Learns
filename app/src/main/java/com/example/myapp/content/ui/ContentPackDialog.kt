package com.example.myapp.content.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapp.content.ContentDownloadProgress
import com.example.myapp.content.ContentManifest
import com.example.myapp.content.ContentPackManager
import com.example.myapp.content.ContentSyncPlan
import com.example.myapp.content.StagePackSummary
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont
import com.example.myapp.utils.UserPreferences
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun ContentPackDialog(
    contentPackManager: ContentPackManager,
    userPreferences: UserPreferences?,
    initialManifestUrl: String = "",
    onDismiss: () -> Unit,
    onResourcesChanged: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val defaultUrl = initialManifestUrl.takeIf { it.isNotBlank() }
        ?: userPreferences?.mediaManifestUrl?.takeIf { it.isNotBlank() }
        ?: ContentPackManager.DEFAULT_MEDIA_MANIFEST_URL
    val defaultMirror = userPreferences?.otaMirrorPrefix.orEmpty()

    var manifestUrlInput by remember { mutableStateOf(defaultUrl) }
    var mirrorPrefixInput by remember { mutableStateOf(defaultMirror) }
    var audioOnly by remember { mutableStateOf(false) }
    var selectedPacks by remember { mutableStateOf<Set<String>>(setOf("S1", "S2", "S3", "S4")) }

    var isBusy by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf<ContentDownloadProgress?>(null) }
    var remoteManifest by remember { mutableStateOf<ContentManifest?>(null) }
    var stageSummaries by remember { mutableStateOf<List<StagePackSummary>>(emptyList()) }
    var syncPlan by remember { mutableStateOf<ContentSyncPlan?>(null) }
    var cancelFlag by remember { mutableStateOf(AtomicBoolean(false)) }

    var installedCount by remember { mutableStateOf(contentPackManager.getInstalledHeavyFileCount()) }
    var storageBytes by remember { mutableStateOf(contentPackManager.getLocalStorageUsageBytes()) }
    var hasUnmigratedBundled by remember { mutableStateOf(contentPackManager.hasUnmigratedBundledHeavyMedia()) }

    fun refreshLocalStats(manifest: ContentManifest? = remoteManifest) {
        installedCount = contentPackManager.getInstalledHeavyFileCount()
        storageBytes = contentPackManager.getLocalStorageUsageBytes()
        hasUnmigratedBundled = contentPackManager.hasUnmigratedBundledHeavyMedia()
        if (manifest != null) {
            stageSummaries = contentPackManager.summarizeStages(manifest)
            syncPlan = contentPackManager.computeSyncPlan(
                remote = manifest,
                stageFilter = selectedPacks.takeIf { it.isNotEmpty() },
                audioOnly = audioOnly
            )
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = PictureBookUiConstants.CARD_SURFACE,
        title = { Text("音视频资源包管理", fontFamily = PearlDisplayFont) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "持久存储已缓存 $installedCount 个音视频 · ${formatMb(storageBytes)}\nApp 本体升级时不会清空此处缓存，无需重复下载。",
                    fontFamily = PearlBodyFont,
                    fontSize = 13.sp,
                    color = PictureBookUiConstants.TEXT_COLOR
                )

                // 迁移旧全量包内置音视频卡片
                if (hasUnmigratedBundled) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CraftedPalette.ButterTape)
                            .border(1.dp, CraftedPalette.TerracottaHero.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "检测到当前为内置完整版安装包",
                            fontFamily = PearlDisplayFont,
                            fontSize = 14.sp,
                            color = PictureBookUiConstants.TEXT_COLOR
                        )
                        Text(
                            text = "点击下方按钮可免流量将音视频提取至持久存储。迁移完成后，后续升级瘦身版 App（约 25 MB）无需重新下载音视频。",
                            fontFamily = PearlBodyFont,
                            fontSize = 12.sp,
                            color = PictureBookUiConstants.TEXT_COLOR_SECONDARY
                        )
                        TextButton(
                            enabled = !isBusy,
                            onClick = {
                                isBusy = true
                                errorText = null
                                statusText = "正在免流量迁移本地音视频…"
                                progress = null
                                scope.launch {
                                    val res = contentPackManager.migrateBundledMediaToContentStore { prog ->
                                        progress = prog
                                    }
                                    isBusy = false
                                    progress = null
                                    res.onSuccess { count ->
                                        statusText = if (count > 0) {
                                            "✅ 已迁入 $count 个音视频到持久存储，后续升级瘦身包无需重下！"
                                        } else {
                                            "✅ 本地音视频已全部就绪，可直接升级瘦身包！"
                                        }
                                        refreshLocalStats()
                                        onResourcesChanged()
                                    }.onFailure { err ->
                                        errorText = "迁移失败：${err.message}"
                                    }
                                }
                            }
                        ) {
                            Text(
                                "一键迁入持久存储（免流量）",
                                fontFamily = PearlDisplayFont,
                                color = PictureBookUiConstants.ACCENT_TEXT_COLOR
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = manifestUrlInput,
                    onValueChange = { manifestUrlInput = it },
                    label = { Text("资源清单地址 (media_manifest.json)", fontFamily = PearlBodyFont) },
                    singleLine = true,
                    enabled = !isBusy
                )

                OutlinedTextField(
                    value = mirrorPrefixInput,
                    onValueChange = { mirrorPrefixInput = it },
                    label = { Text("可选加速镜像前缀（留空直连）", fontFamily = PearlBodyFont) },
                    singleLine = true,
                    enabled = !isBusy
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("仅下载音频（省流量）", fontFamily = PearlDisplayFont, fontSize = 14.sp)
                        Text("跳过大体积 MP4 视频，只同步 MP3", fontFamily = PearlBodyFont, fontSize = 12.sp, color = PictureBookUiConstants.TEXT_COLOR_SECONDARY)
                    }
                    Switch(
                        checked = audioOnly,
                        enabled = !isBusy,
                        onCheckedChange = { checked ->
                            audioOnly = checked
                            remoteManifest?.let {
                                syncPlan = contentPackManager.computeSyncPlan(
                                    remote = it,
                                    stageFilter = selectedPacks.takeIf { s -> s.isNotEmpty() },
                                    audioOnly = checked
                                )
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = PictureBookUiConstants.HERO_COLOR
                        )
                    )
                }

                if (stageSummaries.isNotEmpty()) {
                    Text(
                        text = "按阶段按需同步：",
                        fontFamily = PearlDisplayFont,
                        fontSize = 14.sp,
                        color = PictureBookUiConstants.TEXT_COLOR
                    )
                    stageSummaries.forEach { summary ->
                        val checked = summary.packId in selectedPacks
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(CraftedPalette.CardboardBase)
                                .clickable(enabled = !isBusy) {
                                    val next = if (checked) selectedPacks - summary.packId else selectedPacks + summary.packId
                                    selectedPacks = next
                                    remoteManifest?.let {
                                        syncPlan = contentPackManager.computeSyncPlan(
                                            remote = it,
                                            stageFilter = next.takeIf { s -> s.isNotEmpty() },
                                            audioOnly = audioOnly
                                        )
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                enabled = !isBusy,
                                onCheckedChange = { isChecked ->
                                    val next = if (isChecked) selectedPacks + summary.packId else selectedPacks - summary.packId
                                    selectedPacks = next
                                    remoteManifest?.let {
                                        syncPlan = contentPackManager.computeSyncPlan(
                                            remote = it,
                                            stageFilter = next.takeIf { s -> s.isNotEmpty() },
                                            audioOnly = audioOnly
                                        )
                                    }
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${summary.stageName} (${summary.packId})",
                                    fontFamily = PearlDisplayFont,
                                    fontSize = 13.sp,
                                    color = PictureBookUiConstants.TEXT_COLOR
                                )
                                val detail = if (summary.isComplete) {
                                    "✅ 已全部就绪 (${summary.installedCount}/${summary.totalCount})"
                                } else {
                                    "已装 ${summary.installedCount}/${summary.totalCount} · 待下 ${formatMb(summary.pendingBytes)}"
                                }
                                Text(
                                    text = detail,
                                    fontFamily = PearlBodyFont,
                                    fontSize = 12.sp,
                                    color = if (summary.isComplete) PictureBookUiConstants.SUCCESS_TEXT_COLOR else PictureBookUiConstants.TEXT_COLOR_SECONDARY
                                )
                            }
                        }
                    }
                }

                syncPlan?.let { plan ->
                    val summaryMsg = if (plan.isUpToDate) {
                        "✅ 所选阶段资源均已是最新（${plan.upToDate.size} 个跳过，0 MB 待下载）"
                    } else {
                        "发现 ${plan.toDownload.size} 个新增/变更文件，需下载 ${formatMb(plan.totalDownloadBytes)}（已缓存 ${plan.upToDate.size} 个跳过）"
                    }
                    Text(
                        text = summaryMsg,
                        fontFamily = PearlBodyFont,
                        fontSize = 13.sp,
                        color = if (plan.isUpToDate) PictureBookUiConstants.SUCCESS_TEXT_COLOR else PictureBookUiConstants.ACCENT_TEXT_COLOR
                    )
                    if (!plan.isUpToDate && !contentPackManager.isOnWifi()) {
                        Text(
                            text = "⚠️ 当前未连接 Wi-Fi，建议切至 Wi-Fi 后再下载音视频",
                            fontFamily = PearlBodyFont,
                            fontSize = 12.sp,
                            color = PictureBookUiConstants.ERROR_TEXT_COLOR
                        )
                    }
                    if (plan.obsoletePaths.isNotEmpty() && !isBusy) {
                        TextButton(
                            onClick = {
                                val manifest = remoteManifest ?: return@TextButton
                                isBusy = true
                                scope.launch {
                                    val removed = contentPackManager.cleanupObsoleteFiles(manifest)
                                    isBusy = false
                                    statusText = "已清理 $removed 个过期资源文件"
                                    refreshLocalStats(manifest)
                                    onResourcesChanged()
                                }
                            }
                        ) {
                            Text("清理 ${plan.obsoletePaths.size} 个过期文件", fontFamily = PearlBodyFont)
                        }
                    }
                }

                if (isBusy) {
                    val p = progress
                    if (p != null) {
                        LinearProgressIndicator(
                            progress = { p.fraction },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "${p.completedFiles}/${p.totalFiles} · ${p.currentFileName} (${formatMb(p.downloadedBytes)} / ${formatMb(p.totalBytes)})",
                            fontFamily = PearlBodyFont,
                            fontSize = 12.sp,
                            color = PictureBookUiConstants.TEXT_COLOR_SECONDARY
                        )
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }

                if (!statusText.isNullOrBlank()) {
                    Text(
                        text = statusText!!,
                        fontFamily = PearlBodyFont,
                        fontSize = 13.sp,
                        color = PictureBookUiConstants.TEXT_COLOR
                    )
                }
                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText!!,
                        fontFamily = PearlBodyFont,
                        fontSize = 13.sp,
                        color = PictureBookUiConstants.ERROR_TEXT_COLOR
                    )
                }
            }
        },
        confirmButton = {
            val plan = syncPlan
            val manifest = remoteManifest
            when {
                isBusy -> {
                    TextButton(onClick = { cancelFlag.set(true) }) {
                        Text("暂停下载", fontFamily = PearlDisplayFont, color = PictureBookUiConstants.ERROR_TEXT_COLOR)
                    }
                }
                plan != null && manifest != null && !plan.isUpToDate -> {
                    TextButton(
                        onClick = {
                            userPreferences?.mediaManifestUrl = manifestUrlInput.trim()
                            userPreferences?.otaMirrorPrefix = mirrorPrefixInput.trim()
                            val flag = AtomicBoolean(false)
                            cancelFlag = flag
                            isBusy = true
                            errorText = null
                            statusText = "正在增量下载并执行 SHA-256 校验…"
                            progress = null
                            scope.launch {
                                val res = contentPackManager.downloadPlan(
                                    manifest = manifest,
                                    items = plan.toDownload,
                                    mirrorPrefix = mirrorPrefixInput.trim(),
                                    isCancelled = { flag.get() },
                                    onProgress = { progress = it }
                                )
                                isBusy = false
                                progress = null
                                res.onSuccess { syncRes ->
                                    statusText = if (syncRes.cancelled) {
                                        "已暂停（已完成 ${syncRes.downloadedFiles} 个文件，下次点击继续断点续传）"
                                    } else {
                                        "✅ 同步完成！新下载 ${syncRes.downloadedFiles} 个（${formatMb(syncRes.downloadedBytes)}），跳过 ${syncRes.skippedFiles} 个已校验文件"
                                    }
                                    refreshLocalStats(manifest)
                                    onResourcesChanged()
                                }.onFailure { err ->
                                    errorText = "下载失败：${err.message ?: "网络异常，已保留断点可重试"}"
                                    refreshLocalStats(manifest)
                                }
                            }
                        }
                    ) {
                        Text("下载变更 (${formatMb(plan.totalDownloadBytes)})", fontFamily = PearlDisplayFont, color = PictureBookUiConstants.ACCENT_TEXT_COLOR)
                    }
                }
                else -> {
                    TextButton(
                        onClick = {
                            userPreferences?.mediaManifestUrl = manifestUrlInput.trim()
                            userPreferences?.otaMirrorPrefix = mirrorPrefixInput.trim()
                            isBusy = true
                            errorText = null
                            statusText = "正在检查远端资源清单…"
                            scope.launch {
                                val res = contentPackManager.fetchRemoteManifest(
                                    manifestUrl = manifestUrlInput,
                                    mirrorPrefix = mirrorPrefixInput
                                )
                                isBusy = false
                                res.onSuccess { m ->
                                    remoteManifest = m
                                    statusText = null
                                    refreshLocalStats(m)
                                }.onFailure { err ->
                                    errorText = "检查失败：${err.message ?: "无法连接远端清单"}"
                                }
                            }
                        }
                    ) {
                        Text("检查资源更新", fontFamily = PearlDisplayFont, color = PictureBookUiConstants.ACCENT_TEXT_COLOR)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isBusy, onClick = onDismiss) {
                Text("关闭", fontFamily = PearlBodyFont, color = PictureBookUiConstants.TEXT_COLOR_SECONDARY)
            }
        }
    )
}

private fun formatMb(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb < 0.1) "<0.1 MB" else String.format("%.1f MB", mb)
}
