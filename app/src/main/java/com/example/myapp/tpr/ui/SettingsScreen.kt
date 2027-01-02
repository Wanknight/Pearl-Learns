package com.example.myapp.tpr.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import com.example.myapp.BuildConfig
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.myapp.content.ContentPackManager
import com.example.myapp.content.ui.ContentPackDialog
import com.example.myapp.feedback.FeedbackCategory
import com.example.myapp.feedback.FeedbackManager
import com.example.myapp.feedback.FeedbackSubmitResult
import com.example.myapp.feedback.FeedbackSyncStatus
import com.example.myapp.notifications.DailyCourseReminderScheduler
import com.example.myapp.notifications.DailyCourseTimeUtils
import com.example.myapp.ota.OtaCheckResult
import com.example.myapp.ota.OtaDownloadProgress
import com.example.myapp.ota.OtaReleaseManifest
import com.example.myapp.ota.OtaUpdateManager
import com.example.myapp.profile.ChildProfileStore
import com.example.myapp.ui.components.PictureBookUiConstants
import com.example.myapp.ui.theme.CraftedPalette
import com.example.myapp.ui.theme.PearlBodyFont
import com.example.myapp.ui.theme.PearlDisplayFont
import com.example.myapp.ui.theme.findActivity
import com.example.myapp.utils.UserPreferences
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    profileStore: ChildProfileStore,
    otaUpdateManager: OtaUpdateManager? = null,
    contentPackManager: ContentPackManager? = null,
    feedbackManager: FeedbackManager? = null,
    userPreferences: UserPreferences? = null,
    onBack: () -> Unit,
    onClearData: () -> Unit = {},
    onLearningGoals: () -> Unit = {},
    onLearningReport: () -> Unit = {},
    onParentAdvisor: () -> Unit = {},
    onImportCoursePackage: () -> Unit = {},
    onContentResourcesChanged: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val profile by profileStore.profile.collectAsState()
    var reminderEnabled by remember { mutableStateOf(DailyCourseReminderScheduler.isEnabled(context)) }
    var reminderHour by remember { mutableIntStateOf(DailyCourseReminderScheduler.getHour(context)) }
    var reminderMinute by remember { mutableIntStateOf(DailyCourseReminderScheduler.getMinute(context)) }
    var hasNotificationPermission by remember { mutableStateOf(DailyCourseReminderScheduler.hasNotificationPermission(context)) }
    var canExactAlarm by remember { mutableStateOf(DailyCourseReminderScheduler.canScheduleExactAlarms(context)) }
    var showReminderTimeDialog by remember { mutableStateOf(false) }
    var notificationStatusDialogMessage by remember { mutableStateOf<String?>(null) }
    var showPinningGuideDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showProfileEditDialog by remember { mutableStateOf(false) }
    var showOtaDialog by remember { mutableStateOf(false) }
    var showContentPackDialog by remember { mutableStateOf(false) }
    var contentPackInitialUrl by remember { mutableStateOf("") }
    var showFeedbackDialog by remember { mutableStateOf(false) }

    // 从系统通知/闹钟设置页返回时自动刷新权限状态
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission = DailyCourseReminderScheduler.hasNotificationPermission(context)
                canExactAlarm = DailyCourseReminderScheduler.canScheduleExactAlarms(context)
                if (reminderEnabled && hasNotificationPermission) {
                    DailyCourseReminderScheduler.scheduleOrUpdate(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = DailyCourseReminderScheduler.hasNotificationPermission(context)
        if (granted && hasNotificationPermission) {
            reminderEnabled = true
            DailyCourseReminderScheduler.enable(context, reminderHour, reminderMinute)
            notificationStatusDialogMessage = "已开启每日 ${DailyCourseTimeUtils.formatTime(reminderHour, reminderMinute)} 打卡提醒！你可以点击「发送测试通知」立刻验证。"
        } else {
            reminderEnabled = false
            DailyCourseReminderScheduler.disable(context)
            notificationStatusDialogMessage = "系统未授予「珍果粒」通知权限，因此无法弹出每日打卡提醒。请点击下方「去系统开启通知」打开开关后返回。"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = PictureBookUiConstants.TEXT_COLOR
                )
            }
            Text(
                text = "家长中心与设置",
                fontSize = 24.sp,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = PearlDisplayFont,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        SettingsGroup(title = "宝宝档案与成长管理") {
            SettingsClickableItem(
                icon = Icons.Default.ChildCare,
                title = "宝宝昵称与月龄",
                description = "${profile.babyNickname} · ${profile.babyAgeMonths}个月（推荐 ${profile.recommendedStageId} 阶段）",
                onClick = { showProfileEditDialog = true }
            )

            SettingsClickableItem(
                icon = Icons.Default.Flag,
                title = "学习目标",
                description = "每日 ${profile.dailyGoalMinutes} 分钟 · 每周 ${profile.weeklyGoalDays} 天",
                onClick = onLearningGoals
            )

            SettingsClickableItem(
                icon = Icons.Default.BarChart,
                title = "学习周报与打卡日历",
                description = "查看真实学习趋势与累计星星",
                onClick = onLearningReport
            )

            SettingsClickableItem(
                icon = Icons.Default.Psychology,
                title = "亲子启蒙成长锦囊",
                description = "坐不住、沉默期、抢手机等分月龄实操引导",
                onClick = onParentAdvisor
            )

            SettingsClickableItem(
                icon = Icons.Default.FolderZip,
                title = "导入多学科课程包",
                description = "导入 OpenMAIC / 绘本 / 专注力扩展课程 ZIP",
                onClick = onImportCoursePackage
            )
        }

        SettingsGroup(title = "每日打卡提醒与课堂体验") {
            val formattedReminderTime = DailyCourseTimeUtils.formatTime(reminderHour, reminderMinute)
            SettingsSwitchItem(
                icon = Icons.Default.Notifications,
                title = "每日打卡提醒",
                description = when {
                    reminderEnabled && !hasNotificationPermission ->
                        "⚠️ 系统通知权限未开启，请先授权"
                    reminderEnabled ->
                        "每天 $formattedReminderTime 提醒亲子打卡（当日已打卡自动跳过）"
                    else ->
                        "开启后每天 $formattedReminderTime 准时提醒亲子 5 分钟互动"
                },
                checked = reminderEnabled && hasNotificationPermission,
                onCheckedChange = { enabled ->
                    if (enabled) {
                        hasNotificationPermission = DailyCourseReminderScheduler.hasNotificationPermission(context)
                        if (hasNotificationPermission) {
                            reminderEnabled = true
                            DailyCourseReminderScheduler.enable(context, reminderHour, reminderMinute)
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            notificationStatusDialogMessage = "系统通知总开关已关闭，请点击下方「去系统开启通知」后返回。"
                        }
                    } else {
                        reminderEnabled = false
                        DailyCourseReminderScheduler.disable(context)
                    }
                }
            )

            SettingsClickableItem(
                icon = Icons.Default.Schedule,
                title = "提醒时间：$formattedReminderTime",
                description = "点击自定义每天打卡提醒时间",
                onClick = { showReminderTimeDialog = true }
            )

            SettingsClickableItem(
                icon = Icons.Default.NotificationsActive,
                title = "立即发送测试通知",
                description = "立刻在手机通知栏弹一条打卡提醒，验证通知是否畅通",
                onClick = {
                    hasNotificationPermission = DailyCourseReminderScheduler.hasNotificationPermission(context)
                    if (!hasNotificationPermission) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            notificationStatusDialogMessage = "系统通知权限未开启，请点击下方「去系统开启通知」后重试。"
                        }
                    } else {
                        val ok = DailyCourseReminderScheduler.sendTestNotification(context)
                        notificationStatusDialogMessage = if (ok) {
                            "✅ 测试通知已发送！请下拉手机顶部通知栏查看。若未看到横幅，请点「系统通知设置」确认开启横幅/锁屏显示。"
                        } else {
                            "⚠️ 通知发送被系统拦截，请检查系统通知权限。"
                        }
                    }
                }
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canExactAlarm) {
                SettingsClickableItem(
                    icon = Icons.Default.AccessAlarm,
                    title = "开启精准定时权限（防延迟）",
                    description = "当前未授予闹钟与提醒权限，熄屏时提醒可能延迟数分钟",
                    onClick = {
                        runCatching {
                            context.startActivity(DailyCourseReminderScheduler.buildExactAlarmSettingsIntent(context))
                        }
                    }
                )
            }

            SettingsSwitchItem(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                title = "手工操作拟音",
                description = "播放毛毡按压与折纸翻页音效",
                checked = profile.soundEffectsEnabled,
                onCheckedChange = { profileStore.setSoundEffectsEnabled(it) }
            )

            SettingsSwitchItem(
                icon = Icons.Default.Animation,
                title = "柔和界面动效",
                description = "开启弹性按压与角色呼吸动画",
                checked = profile.animationsEnabled,
                onCheckedChange = { profileStore.setAnimationsEnabled(it) }
            )
        }

        SettingsGroup(title = "儿童守护与护眼") {
            SettingsSwitchItem(
                icon = Icons.Default.Lock,
                title = "儿童防误触守护",
                description = "锁定返回退出、隐藏跳过入口并开启步骤保护",
                checked = profile.isKidLockEnabled,
                onCheckedChange = { profileStore.setKidLockEnabled(it) }
            )

            SettingsSwitchItem(
                icon = Icons.Default.RemoveRedEye,
                title = "全局暖光护眼色温",
                description = if (profile.isEyeProtectionMode) "已启用柔和绘本暖光色温" else "降低蓝光刺激，呵护低龄视力",
                checked = profile.isEyeProtectionMode,
                onCheckedChange = { profileStore.setEyeProtectionMode(it) }
            )

            SettingsClickableItem(
                icon = Icons.Default.ScreenLockPortrait,
                title = "系统级屏幕固定（防 Home 键）",
                description = "启用系统应用固定，宝宝按 Home 键也无法退出",
                onClick = {
                    val activity = context.findActivity()
                    val ok = runCatching { activity?.startLockTask() }.isSuccess
                    if (!ok) {
                        showPinningGuideDialog = true
                    }
                }
            )

            SettingsClickableItem(
                icon = Icons.Default.Timer,
                title = "每日时长建议",
                description = "当前每日目标 ${profile.dailyGoalMinutes} 分钟（建议单次 ≤15 分钟）",
                onClick = onLearningGoals
            )
        }

        SettingsGroup(title = "数据与关于") {
            SettingsClickableItem(
                icon = Icons.Default.Share,
                title = "分享启蒙心得给家人",
                description = "发送宝宝当前打卡进展给宝爸宝妈/爷爷奶奶",
                onClick = {
                    val shareText = "${profile.babyNickname}正在用「珍果粒」玩 TPR 律动游戏，已连续坚持 ${profile.consecutiveDays} 天，收获 ${profile.totalStars} 颗小星星！"
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(sendIntent, "分享给家人"))
                    }
                }
            )

            if (feedbackManager != null) {
                SettingsClickableItem(
                    icon = Icons.Default.Feedback,
                    title = "问题反馈与建议",
                    description = "写两句话一键提交，直接推送到开发者飞书",
                    onClick = { showFeedbackDialog = true }
                )
            }

            if (contentPackManager != null) {
                val modeLabel = if (BuildConfig.SLIM_MEDIA_BUILD) "瘦身版" else "内置完整版"
                val cachedCount = remember(showContentPackDialog) { contentPackManager.getInstalledHeavyFileCount() }
                val cachedMb = remember(showContentPackDialog) {
                    String.format("%.1f MB", contentPackManager.getLocalStorageUsageBytes() / (1024.0 * 1024.0))
                }
                SettingsClickableItem(
                    icon = Icons.Default.FolderZip,
                    title = "音视频资源包管理（按需增量）",
                    description = "$modeLabel · 持久缓存 $cachedCount 个（$cachedMb）· 升级本体不重下资源",
                    onClick = {
                        contentPackInitialUrl = userPreferences?.mediaManifestUrl.orEmpty()
                        showContentPackDialog = true
                    }
                )
            }

            if (otaUpdateManager != null) {
                SettingsClickableItem(
                    icon = Icons.Default.SystemUpdate,
                    title = "检查版本更新（GitHub Releases）",
                    description = "当前版本 v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · 支持本体/资源分离更新",
                    onClick = { showOtaDialog = true }
                )
            }

            SettingsClickableItem(
                icon = Icons.Default.Info,
                title = "关于珍果粒",
                description = "家庭手工绘本版 v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                onClick = { showAboutDialog = true }
            )

            SettingsClickableItem(
                icon = Icons.Default.RestartAlt,
                title = "重置学习进度",
                description = "清空所有关卡记录与星星重新开始",
                onClick = { showClearConfirmDialog = true },
                isDestructive = true
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "珍果粒 · 家庭手工折纸版\n零门槛陪伴 · 让启蒙像做手工游戏一样温暖",
                fontSize = 14.sp,
                color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                fontFamily = PearlBodyFont,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )
        }
    }

    if (showProfileEditDialog) {
        var editName by remember(profile.babyNickname) { mutableStateOf(profile.babyNickname) }
        var editAge by remember(profile.babyAgeMonths) { mutableStateOf(profile.babyAgeMonths.toString()) }
        AlertDialog(
            onDismissRequest = { showProfileEditDialog = false },
            containerColor = PictureBookUiConstants.CARD_SURFACE,
            title = { Text("编辑宝宝成长档案", fontFamily = PearlDisplayFont) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it.take(12) },
                        label = { Text("宝宝亲昵小名", fontFamily = PearlBodyFont) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editAge,
                        onValueChange = { editAge = it.filter(Char::isDigit).take(2) },
                        label = { Text("宝宝月龄（6~84个月）", fontFamily = PearlBodyFont) },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        profileStore.updateChildIdentity(
                            nickname = editName,
                            ageMonths = editAge.toIntOrNull() ?: profile.babyAgeMonths
                        )
                        showProfileEditDialog = false
                    }
                ) { Text("保存", fontFamily = PearlDisplayFont, color = PictureBookUiConstants.ACCENT_TEXT_COLOR) }
            },
            dismissButton = {
                TextButton(onClick = { showProfileEditDialog = false }) {
                    Text("取消", fontFamily = PearlBodyFont, color = PictureBookUiConstants.TEXT_COLOR_SECONDARY)
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = PictureBookUiConstants.CARD_SURFACE,
            title = { Text("关于珍果粒", fontFamily = PearlDisplayFont) },
            text = {
                Text(
                    "专为家庭亲子陪伴打磨的 TPR 全身反应启蒙工具，底层支持英语律动、绘本阅读、专注力与 OpenMAIC 多学科课程包扩展。\n当前版本：v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    fontFamily = PearlBodyFont
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("确定", fontFamily = PearlDisplayFont, color = PictureBookUiConstants.ACCENT_TEXT_COLOR)
                }
            }
        )
    }

    if (showFeedbackDialog && feedbackManager != null) {
        var selectedCategory by remember { mutableStateOf(FeedbackCategory.BUG) }
        var feedbackTitle by remember { mutableStateOf("") }
        var feedbackDetail by remember { mutableStateOf("") }
        var isSubmitting by remember { mutableStateOf(false) }
        var statusBanner by remember { mutableStateOf<String?>(null) }
        var statusIsSuccess by remember { mutableStateOf(true) }
        var localRecords by remember { mutableStateOf(feedbackManager.loadRecords()) }

        AlertDialog(
            onDismissRequest = { if (!isSubmitting) showFeedbackDialog = false },
            containerColor = PictureBookUiConstants.CARD_SURFACE,
            title = { Text("问题反馈与建议", fontFamily = PearlDisplayFont) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "遇到任何卡顿、字幕或功能建议都可以直接写在这里，点提交即直达开发者（自动附带版本号 v${BuildConfig.VERSION_NAME}）。",
                        fontFamily = PearlBodyFont,
                        fontSize = 12.sp,
                        color = PictureBookUiConstants.TEXT_COLOR_SECONDARY
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FeedbackCategory.entries.forEach { cat ->
                            val selected = selectedCategory == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) CraftedPalette.ButterTape else CraftedPalette.CardboardBase)
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) CraftedPalette.TerracottaHero else CraftedPalette.UmberShadow.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable(enabled = !isSubmitting) { selectedCategory = cat }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${cat.emoji} ${cat.displayLabel}",
                                    fontFamily = if (selected) PearlDisplayFont else PearlBodyFont,
                                    fontSize = 12.sp,
                                    color = PictureBookUiConstants.TEXT_COLOR
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = feedbackTitle,
                        onValueChange = { feedbackTitle = it.take(60) },
                        label = { Text("简短标题（选填）", fontFamily = PearlBodyFont) },
                        singleLine = true,
                        enabled = !isSubmitting
                    )

                    OutlinedTextField(
                        value = feedbackDetail,
                        onValueChange = { feedbackDetail = it.take(800) },
                        label = { Text("具体问题或想法（如哪首歌、哪一步）", fontFamily = PearlBodyFont) },
                        minLines = 3,
                        maxLines = 5,
                        enabled = !isSubmitting
                    )

                    if (!statusBanner.isNullOrBlank()) {
                        Text(
                            text = statusBanner!!,
                            fontFamily = PearlBodyFont,
                            fontSize = 13.sp,
                            color = if (statusIsSuccess) PictureBookUiConstants.SUCCESS_TEXT_COLOR else PictureBookUiConstants.TEXT_COLOR
                        )
                    }

                    if (localRecords.isNotEmpty()) {
                        Text(
                            text = "最近反馈（共 ${localRecords.size} 条）",
                            fontFamily = PearlDisplayFont,
                            fontSize = 13.sp,
                            color = PictureBookUiConstants.TEXT_COLOR_SECONDARY
                        )
                        localRecords.take(3).forEach { rec ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "• ${rec.category.emoji} ${rec.title}（${rec.status.displayLabel}）",
                                    fontFamily = PearlBodyFont,
                                    fontSize = 12.sp,
                                    color = PictureBookUiConstants.TEXT_COLOR,
                                    modifier = Modifier.weight(1f)
                                )
                                if (rec.status == FeedbackSyncStatus.LOCAL_ONLY && !isSubmitting) {
                                    TextButton(
                                        onClick = {
                                            isSubmitting = true
                                            scope.launch {
                                                when (val retry = feedbackManager.retryRecord(rec.id)) {
                                                    is FeedbackSubmitResult.SentSuccess -> {
                                                        statusIsSuccess = true
                                                        statusBanner = "✅ 重发成功，已推送到开发者飞书！"
                                                    }
                                                    is FeedbackSubmitResult.SavedLocallyOnly -> {
                                                        statusIsSuccess = false
                                                        statusBanner = retry.reason
                                                    }
                                                }
                                                localRecords = feedbackManager.loadRecords()
                                                isSubmitting = false
                                            }
                                        }
                                    ) {
                                        Text("重发", fontFamily = PearlDisplayFont, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isSubmitting && (feedbackTitle.isNotBlank() || feedbackDetail.isNotBlank()),
                    onClick = {
                        isSubmitting = true
                        statusBanner = null
                        scope.launch {
                            when (val res = feedbackManager.submitFeedback(selectedCategory, feedbackTitle, feedbackDetail)) {
                                is FeedbackSubmitResult.SentSuccess -> {
                                    statusIsSuccess = true
                                    statusBanner = "✅ 提交成功！感谢你的反馈，我们会尽快优化。"
                                    feedbackTitle = ""
                                    feedbackDetail = ""
                                }
                                is FeedbackSubmitResult.SavedLocallyOnly -> {
                                    statusIsSuccess = false
                                    statusBanner = res.reason
                                    feedbackTitle = ""
                                    feedbackDetail = ""
                                }
                            }
                            localRecords = feedbackManager.loadRecords()
                            isSubmitting = false
                        }
                    }
                ) {
                    Text(
                        text = if (isSubmitting) "发送中…" else "提交反馈",
                        fontFamily = PearlDisplayFont,
                        color = PictureBookUiConstants.ACCENT_TEXT_COLOR
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSubmitting,
                    onClick = { showFeedbackDialog = false }
                ) {
                    Text("关闭", fontFamily = PearlBodyFont, color = PictureBookUiConstants.TEXT_COLOR_SECONDARY)
                }
            }
        )
    }

    if (showOtaDialog && otaUpdateManager != null) {
        val defaultUrl = userPreferences?.otaManifestUrl?.takeIf { it.isNotBlank() }
            ?: OtaUpdateManager.DEFAULT_GITHUB_MANIFEST_URL
        var manifestUrlInput by remember { mutableStateOf(defaultUrl) }
        var isChecking by remember { mutableStateOf(false) }
        var checkResult by remember { mutableStateOf<OtaCheckResult?>(null) }
        var isDownloading by remember { mutableStateOf(false) }
        var downloadProgress by remember { mutableStateOf<OtaDownloadProgress?>(null) }
        var otaMessage by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { if (!isDownloading) showOtaDialog = false },
            containerColor = PictureBookUiConstants.CARD_SURFACE,
            title = { Text("应用内版本更新 (OTA)", fontFamily = PearlDisplayFont) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "当前版本：v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        fontFamily = PearlBodyFont,
                        fontSize = 14.sp,
                        color = PictureBookUiConstants.TEXT_COLOR
                    )
                    OutlinedTextField(
                        value = manifestUrlInput,
                        onValueChange = { manifestUrlInput = it },
                        label = { Text("GitHub Releases 清单地址 (latest.json)", fontFamily = PearlBodyFont) },
                        singleLine = true,
                        enabled = !isChecking && !isDownloading
                    )

                    if (isChecking) {
                        Text("正在连接检查最新版本…", fontFamily = PearlBodyFont, fontSize = 13.sp)
                    }

                    when (val res = checkResult) {
                        is OtaCheckResult.UpToDate -> {
                            Text(
                                text = "✅ 当前已是最新版本 v${res.currentVersionName} (${res.currentVersionCode})",
                                fontFamily = PearlBodyFont,
                                color = PictureBookUiConstants.SUCCESS_TEXT_COLOR
                            )
                        }
                        is OtaCheckResult.Error -> {
                            Text(
                                text = res.message,
                                fontFamily = PearlBodyFont,
                                color = PictureBookUiConstants.ERROR_TEXT_COLOR,
                                fontSize = 13.sp
                            )
                        }
                        is OtaCheckResult.UpdateAvailable -> {
                            val m: OtaReleaseManifest = res.manifest
                            val sizeMb = if (m.fileSizeBytes > 0L) String.format("%.1f MB", m.fileSizeBytes / (1024.0 * 1024.0)) else "未知大小"
                            val pkgTag = if (m.isSlimApk) "瘦身本体包 · 不含大视频" else "完整包"
                            Text(
                                text = "🎉 发现新版本：v${m.versionName} (Build ${m.versionCode}) · $sizeMb（$pkgTag）",
                                fontFamily = PearlDisplayFont,
                                color = PictureBookUiConstants.ACCENT_TEXT_COLOR
                            )
                            if (m.changelog.isNotBlank()) {
                                Text(
                                    text = m.changelog,
                                    fontFamily = PearlBodyFont,
                                    fontSize = 13.sp,
                                    color = PictureBookUiConstants.TEXT_COLOR_SECONDARY
                                )
                            }
                            if (m.isSlimApk && contentPackManager?.hasUnmigratedBundledHeavyMedia() == true) {
                                Text(
                                    text = "💡 当前安装的是旧完整版。建议先点「迁移本地资源」将内置音视频免流量保存至持久存储，再装瘦身包，全程 0 流量重下！",
                                    fontFamily = PearlBodyFont,
                                    fontSize = 12.sp,
                                    color = PictureBookUiConstants.ACCENT_TEXT_COLOR
                                )
                                TextButton(
                                    onClick = {
                                        showOtaDialog = false
                                        contentPackInitialUrl = m.mediaManifestUrl
                                        showContentPackDialog = true
                                    }
                                ) {
                                    Text("去迁移本地资源（免流量）", fontFamily = PearlDisplayFont, color = PictureBookUiConstants.ACCENT_TEXT_COLOR)
                                }
                            }
                            if (!res.isOnWifi) {
                                Text(
                                    text = if (m.isSlimApk) {
                                        "⚠️ 当前未连接 Wi-Fi（瘦身包较小，约 $sizeMb）"
                                    } else {
                                        "⚠️ 当前未连接 Wi-Fi，安装包较大建议切至 Wi-Fi 后下载"
                                    },
                                    fontFamily = PearlBodyFont,
                                    fontSize = 12.sp,
                                    color = PictureBookUiConstants.ERROR_TEXT_COLOR
                                )
                            }
                        }
                        null -> Unit
                    }

                    if (isDownloading) {
                        val p = downloadProgress
                        LinearProgressIndicator(
                            progress = { p?.fraction ?: 0f },
                            modifier = Modifier.fillMaxWidth()
                        )
                        val progressText = if (p != null && p.totalBytes > 0L) {
                            String.format(
                                "下载并校验中：%.1f / %.1f MB (%.0f%%)",
                                p.downloadedBytes / (1024.0 * 1024.0),
                                p.totalBytes / (1024.0 * 1024.0),
                                p.fraction * 100f
                            )
                        } else {
                            "正在下载并执行 SHA-256 与签名校验…"
                        }
                        Text(progressText, fontFamily = PearlBodyFont, fontSize = 12.sp)
                    }

                    if (!otaMessage.isNullOrBlank()) {
                        Text(
                            text = otaMessage!!,
                            fontFamily = PearlBodyFont,
                            fontSize = 13.sp,
                            color = PictureBookUiConstants.TEXT_COLOR
                        )
                    }
                }
            },
            confirmButton = {
                val available = (checkResult as? OtaCheckResult.UpdateAvailable)?.manifest
                if (available != null && !isDownloading) {
                    TextButton(
                        onClick = {
                            if (!otaUpdateManager.canRequestPackageInstalls()) {
                                otaMessage = "请先在系统设置中允许「珍果粒」安装应用，授权后返回再点下载安装。"
                                runCatching { context.startActivity(otaUpdateManager.buildInstallPermissionIntent()) }
                                return@TextButton
                            }
                            isDownloading = true
                            otaMessage = null
                            downloadProgress = null
                            scope.launch {
                                val res = otaUpdateManager.downloadAndVerifyApk(available) { prog ->
                                    downloadProgress = prog
                                }
                                isDownloading = false
                                res.onSuccess { apkFile ->
                                    otaMessage = "✅ 校验通过，正在调起系统安装…"
                                    otaUpdateManager.launchSystemInstaller(apkFile).onFailure { err ->
                                        otaMessage = "调起安装失败：${err.message}"
                                    }
                                }.onFailure { err ->
                                    otaMessage = "❌ ${err.message ?: "下载或校验失败"}"
                                }
                            }
                        }
                    ) {
                        Text("下载并安装", fontFamily = PearlDisplayFont, color = PictureBookUiConstants.ACCENT_TEXT_COLOR)
                    }
                } else {
                    TextButton(
                        enabled = !isChecking && !isDownloading,
                        onClick = {
                            userPreferences?.otaManifestUrl = manifestUrlInput.trim()
                            isChecking = true
                            checkResult = null
                            otaMessage = null
                            scope.launch {
                                checkResult = otaUpdateManager.checkForUpdate(manifestUrlInput)
                                isChecking = false
                            }
                        }
                    ) {
                        Text("立即检查", fontFamily = PearlDisplayFont, color = PictureBookUiConstants.ACCENT_TEXT_COLOR)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isDownloading,
                    onClick = { showOtaDialog = false }
                ) {
                    Text("关闭", fontFamily = PearlBodyFont, color = PictureBookUiConstants.TEXT_COLOR_SECONDARY)
                }
            }
        )
    }

    if (showContentPackDialog && contentPackManager != null) {
        ContentPackDialog(
            contentPackManager = contentPackManager,
            userPreferences = userPreferences,
            initialManifestUrl = contentPackInitialUrl,
            onDismiss = { showContentPackDialog = false },
            onResourcesChanged = onContentResourcesChanged
        )
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            containerColor = PictureBookUiConstants.CARD_SURFACE,
            title = { Text("确认重置全部学习进度？", fontFamily = PearlDisplayFont) },
            text = { Text("将清除本地连续打卡天数、星星与已解锁关卡，该操作不可撤销。", fontFamily = PearlBodyFont) },
            confirmButton = {
                TextButton(
                    onClick = {
                        profileStore.resetProgress()
                        onClearData()
                        showClearConfirmDialog = false
                    }
                ) {
                    Text("确认重置", color = PictureBookUiConstants.ERROR_TEXT_COLOR, fontFamily = PearlDisplayFont)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("取消", fontFamily = PearlBodyFont, color = PictureBookUiConstants.TEXT_COLOR_SECONDARY)
                }
            }
        )
    }

    if (showReminderTimeDialog) {
        var pickHour by remember(reminderHour) { mutableIntStateOf(reminderHour) }
        var pickMinute by remember(reminderMinute) { mutableIntStateOf(reminderMinute) }
        val presets = listOf(9 to 0, 18 to 30, 19 to 30, 20 to 0, 20 to 30, 21 to 0)

        AlertDialog(
            onDismissRequest = { showReminderTimeDialog = false },
            containerColor = PictureBookUiConstants.CARD_SURFACE,
            title = { Text("设置每日打卡提醒时间", fontFamily = PearlDisplayFont) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = DailyCourseTimeUtils.formatTime(pickHour, pickMinute),
                        fontFamily = PearlDisplayFont,
                        fontSize = 36.sp,
                        color = PictureBookUiConstants.ACCENT_TEXT_COLOR
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("小时", fontFamily = PearlBodyFont, fontSize = 12.sp, color = PictureBookUiConstants.TEXT_COLOR_SECONDARY)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { pickHour = (pickHour + 23) % 24 }) {
                                    Text("−", fontSize = 20.sp, fontFamily = PearlDisplayFont)
                                }
                                Text(String.format("%02d", pickHour), fontSize = 18.sp, fontFamily = PearlDisplayFont)
                                TextButton(onClick = { pickHour = (pickHour + 1) % 24 }) {
                                    Text("+", fontSize = 20.sp, fontFamily = PearlDisplayFont)
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("分钟", fontFamily = PearlBodyFont, fontSize = 12.sp, color = PictureBookUiConstants.TEXT_COLOR_SECONDARY)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { pickMinute = (pickMinute + 55) % 60 }) {
                                    Text("−", fontSize = 20.sp, fontFamily = PearlDisplayFont)
                                }
                                Text(String.format("%02d", pickMinute), fontSize = 18.sp, fontFamily = PearlDisplayFont)
                                TextButton(onClick = { pickMinute = (pickMinute + 5) % 60 }) {
                                    Text("+", fontSize = 20.sp, fontFamily = PearlDisplayFont)
                                }
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { (h, m) ->
                            val selected = pickHour == h && pickMinute == m
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) CraftedPalette.ButterTape else CraftedPalette.CardboardBase)
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) CraftedPalette.TerracottaHero else CraftedPalette.UmberShadow.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        pickHour = h
                                        pickMinute = m
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = DailyCourseTimeUtils.formatTime(h, m),
                                    fontFamily = if (selected) PearlDisplayFont else PearlBodyFont,
                                    fontSize = 13.sp,
                                    color = PictureBookUiConstants.TEXT_COLOR
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        reminderHour = pickHour
                        reminderMinute = pickMinute
                        DailyCourseReminderScheduler.updateTime(context, pickHour, pickMinute)
                        showReminderTimeDialog = false
                    }
                ) {
                    Text("保存时间", fontFamily = PearlDisplayFont, color = PictureBookUiConstants.ACCENT_TEXT_COLOR)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReminderTimeDialog = false }) {
                    Text("取消", fontFamily = PearlBodyFont, color = PictureBookUiConstants.TEXT_COLOR_SECONDARY)
                }
            }
        )
    }

    notificationStatusDialogMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { notificationStatusDialogMessage = null },
            containerColor = PictureBookUiConstants.CARD_SURFACE,
            title = { Text("每日打卡提醒", fontFamily = PearlDisplayFont) },
            text = { Text(msg, fontFamily = PearlBodyFont) },
            confirmButton = {
                TextButton(
                    onClick = {
                        notificationStatusDialogMessage = null
                        runCatching {
                            context.startActivity(DailyCourseReminderScheduler.buildAppNotificationSettingsIntent(context))
                        }
                    }
                ) {
                    Text("系统通知设置", fontFamily = PearlDisplayFont, color = PictureBookUiConstants.ACCENT_TEXT_COLOR)
                }
            },
            dismissButton = {
                TextButton(onClick = { notificationStatusDialogMessage = null }) {
                    Text("知道了", fontFamily = PearlBodyFont, color = PictureBookUiConstants.TEXT_COLOR_SECONDARY)
                }
            }
        )
    }

    if (showPinningGuideDialog) {
        AlertDialog(
            onDismissRequest = { showPinningGuideDialog = false },
            containerColor = PictureBookUiConstants.CARD_SURFACE,
            title = { Text("开启系统级防 Home 键固定", fontFamily = PearlDisplayFont) },
            text = { Text("请在手机「系统设置 → 安全与隐私 → 应用固定（屏幕固定）」中开启开关后，再点击此项即可完全锁定 Home 键与多任务键。", fontFamily = PearlBodyFont) },
            confirmButton = {
                TextButton(onClick = { showPinningGuideDialog = false }) {
                    Text("知道了", fontFamily = PearlDisplayFont)
                }
            }
        )
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = title,
            fontSize = 15.sp,
            color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
            fontFamily = PearlDisplayFont,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = PictureBookUiConstants.CARD_SURFACE
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsSwitchItem(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(26.dp),
            tint = PictureBookUiConstants.HERO_COLOR
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = title,
                fontSize = 17.sp,
                color = PictureBookUiConstants.TEXT_COLOR,
                fontFamily = PearlDisplayFont
            )
            Text(
                text = description,
                fontSize = 14.sp,
                color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                fontFamily = PearlBodyFont
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PictureBookUiConstants.HERO_COLOR
            )
        )
    }
}

@Composable
private fun SettingsClickableItem(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    isDestructive: Boolean = false
) {
    val textColor = if (isDestructive) {
        PictureBookUiConstants.ERROR_TEXT_COLOR
    } else {
        PictureBookUiConstants.TEXT_COLOR
    }

    val iconColor = if (isDestructive) {
        PictureBookUiConstants.ERROR_TEXT_COLOR
    } else {
        PictureBookUiConstants.HERO_COLOR
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(26.dp),
            tint = iconColor
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = title,
                fontSize = 17.sp,
                color = textColor,
                fontFamily = PearlDisplayFont
            )
            Text(
                text = description,
                fontSize = 14.sp,
                color = PictureBookUiConstants.TEXT_COLOR_SECONDARY,
                fontFamily = PearlBodyFont
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            modifier = Modifier
                .size(22.dp)
                .padding(start = 4.dp),
            tint = PictureBookUiConstants.TEXT_COLOR_SECONDARY.copy(alpha = 0.6f)
        )
    }
}
