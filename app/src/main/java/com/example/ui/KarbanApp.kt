package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.MusicOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.audio.KarbanAudioManager
import com.example.billing.BillingConnectionState
import com.example.billing.PurchaseFlowState
import com.example.billing.StoreBillingGateway
import com.example.data.export.KarbanBackupPayload
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.MonthlyReportSummary
import com.example.domain.model.ThemeMode
import com.example.notifications.AlarmScheduler
import com.example.notifications.NotificationHelper
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.screens.RecordEditorScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashIntroScreen
import com.example.ui.theme.LocalKarbanThemeSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class KarbanTab(
    val titleFa: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("داشبورد", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    CALENDAR("تقویم", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    REPORTS("گزارش‌ها", Icons.Filled.Assessment, Icons.Outlined.Assessment),
    SETTINGS("تنظیمات", Icons.Filled.Settings, Icons.Outlined.Settings)
}

private enum class SecondaryRoute {
    NONE,
    PRAYER_TIMES,
    ABOUT,
    INTRO_REPLAY
}

private data class EditorSession(
    val record: AttendanceRecord? = null,
    val initialDate: JalaliDate,
    val isLeaveMode: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KarbanApp(
    viewModel: KarbanViewModel,
    audioManager: KarbanAudioManager,
    billingGateway: StoreBillingGateway,
    hostActivity: ComponentActivity
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val themeSpec = LocalKarbanThemeSpec.current

    val dashboardState by viewModel.dashboardUiState.collectAsStateWithLifecycle()
    val calendarState by viewModel.calendarUiState.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsUiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val settingsLoaded by viewModel.settingsLoaded.collectAsStateWithLifecycle()
    val customHolidays by viewModel.customHolidays.collectAsStateWithLifecycle()
    val today by viewModel.today.collectAsStateWithLifecycle()
    val todayPrayerTimes by viewModel.todayPrayerTimes.collectAsStateWithLifecycle()

    val billingConnectionState by billingGateway.connectionState.collectAsStateWithLifecycle()
    val purchaseFlowState by billingGateway.purchaseState.collectAsStateWithLifecycle()
    val billingEntitlement by billingGateway.entitlement.collectAsStateWithLifecycle()
    val effectiveIsPro = settings.isProUnlocked || billingEntitlement.isPro

    var currentTab by remember { mutableStateOf(KarbanTab.DASHBOARD) }
    var secondaryRoute by remember { mutableStateOf(SecondaryRoute.NONE) }
    var editorSession by remember { mutableStateOf<EditorSession?>(null) }
    var showThemeMenu by remember { mutableStateOf(false) }

    var pendingCsvContent by remember { mutableStateOf<String?>(null) }
    var pendingRestorePayload by remember { mutableStateOf<KarbanBackupPayload?>(null) }

    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var canScheduleExactAlarms by remember {
        mutableStateOf(AlarmScheduler.canScheduleExactAlarms(context))
    }

    // Observe foreground/background lifecycle for audio + permissions refresh
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    audioManager.onForegroundChanged(true)
                    hasNotificationPermission = NotificationHelper.hasNotificationPermission(context)
                    canScheduleExactAlarms = AlarmScheduler.canScheduleExactAlarms(context)
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    audioManager.onForegroundChanged(false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(settings.audio) {
        audioManager.updateSettings(settings.audio)
    }

    LaunchedEffect(settingsLoaded, settings.reminders) {
        if (settingsLoaded) {
            AlarmScheduler.syncAttendanceReminders(context, settings.reminders)
        }
    }

    LaunchedEffect(settingsLoaded, settings.prayer) {
        if (settingsLoaded) {
            AlarmScheduler.syncPrayerAlarms(context, settings.prayer)
        }
    }

    LaunchedEffect(purchaseFlowState) {
        when (val state = purchaseFlowState) {
            is PurchaseFlowState.Succeeded -> {
                audioManager.playSuccess()
                snackbarHostState.showSnackbar("ارتقا به نسخه حرفه‌ای با موفقیت انجام شد.")
                billingGateway.clearPurchaseFeedback()
            }
            is PurchaseFlowState.Canceled -> {
                snackbarHostState.showSnackbar("فرآیند پرداخت لغو شد.")
                billingGateway.clearPurchaseFeedback()
            }
            is PurchaseFlowState.Failed -> {
                audioManager.playWarning()
                snackbarHostState.showSnackbar(state.messageFa)
                billingGateway.clearPurchaseFeedback()
            }
            PurchaseFlowState.Idle, PurchaseFlowState.InProgress -> Unit
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || NotificationHelper.hasNotificationPermission(context)
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "مجوز ارسال اعلان فعال شد."
                else "مجوز اعلان داده نشد؛ می‌توانید از تنظیمات سیستم آن را فعال کنید."
            )
        }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val openExactAlarmSettings: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            runCatching { context.startActivity(intent) }
        }
    }

    // SAF Launcher for CSV Export
    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        val content = pendingCsvContent
        pendingCsvContent = null
        if (uri != null && content != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(content.toByteArray(Charsets.UTF_8))
                        } ?: error("دسترسی به فایل ممکن نشد")
                    }
                }
                if (result.isSuccess) audioManager.playSuccess() else audioManager.playWarning()
                snackbarHostState.showSnackbar(
                    if (result.isSuccess) "فایل گزارش CSV با موفقیت ذخیره شد."
                    else "خطا در ذخیره فایل گزارش."
                )
            }
        }
    }

    // SAF Launcher for JSON Backup
    val createJsonBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.buildJsonBackup()
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("خطا در نوشتن فایل پشتیبان")
                    }
                }
                if (result.isSuccess) audioManager.playSuccess() else audioManager.playWarning()
                snackbarHostState.showSnackbar(
                    if (result.isSuccess) "نسخه پشتیبان JSON با موفقیت ذخیره شد."
                    else "خطا در ذخیره نسخه پشتیبان."
                )
            }
        }
    }

    // SAF Launcher for JSON Restore
    val openJsonRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val jsonResult = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        } ?: error("امکان خواندن فایل وجود ندارد")
                    }
                }
                jsonResult.fold(
                    onSuccess = { text ->
                        viewModel.parseBackupJson(text).fold(
                            onSuccess = { payload ->
                                pendingRestorePayload = payload
                            },
                            onFailure = {
                                audioManager.playWarning()
                                snackbarHostState.showSnackbar("ساختار فایل پشتیبان معتبر نیست.")
                            }
                        )
                    },
                    onFailure = {
                        audioManager.playWarning()
                        snackbarHostState.showSnackbar("خطا در خواندن فایل انتخاب‌شده.")
                    }
                )
            }
        }
    }

    pendingRestorePayload?.let { payload ->
        ConfirmActionDialog(
            title = "تایید بازیابی پشتیبان",
            message = "با بازیابی این فایل، داده‌های فعلی جایگزین می‌شوند (${payload.records.size} رکورد). آیا ادامه می‌دهید؟",
            confirmText = "بازیابی اطلاعات",
            isDestructive = false,
            onConfirm = {
                pendingRestorePayload = null
                viewModel.applyBackup(payload) {
                    audioManager.playSuccess()
                    scope.launch {
                        snackbarHostState.showSnackbar("بازیابی اطلاعات با موفقیت انجام شد.")
                    }
                }
            },
            onDismiss = { pendingRestorePayload = null }
        )
    }

    LaunchedEffect(Unit) {
        viewModel.refreshToday()
        NotificationHelper.ensureChannels(context)
    }

    // Wait briefly until DataStore resolves before showing UI so first-launch splash doesn't flicker
    if (!settingsLoaded) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }

    // First launch Splash/Intro or manual Intro replay
    if (!settings.hasSeenIntro || secondaryRoute == SecondaryRoute.INTRO_REPLAY) {
        val isReplay = secondaryRoute == SecondaryRoute.INTRO_REPLAY
        BackHandler(enabled = isReplay) {
            secondaryRoute = SecondaryRoute.NONE
        }
        SplashIntroScreen(
            autoAdvanceOnFirstLaunch = !isReplay,
            onContinue = {
                audioManager.playClick()
                if (!settings.hasSeenIntro) {
                    viewModel.markIntroSeen()
                }
                secondaryRoute = SecondaryRoute.NONE
            }
        )
        return
    }

    // Record Editor overlay
    val activeEditor = editorSession
    if (activeEditor != null) {
        BackHandler { editorSession = null }
        RecordEditorScreen(
            existingRecord = activeEditor.record,
            initialDate = activeEditor.initialDate,
            initialIsLeaveMode = activeEditor.isLeaveMode,
            settings = settings,
            customHolidays = customHolidays,
            onSave = { record ->
                viewModel.saveRecord(record) {
                    audioManager.playSuccess()
                    editorSession = null
                    scope.launch {
                        snackbarHostState.showSnackbar("رکورد با موفقیت ذخیره شد.")
                    }
                }
            },
            onDelete = { id ->
                viewModel.deleteRecord(id) {
                    audioManager.playWarning()
                    editorSession = null
                    scope.launch {
                        snackbarHostState.showSnackbar("رکورد حذف شد.")
                    }
                }
            },
            onBack = {
                audioManager.playClick()
                editorSession = null
            }
        )
        return
    }

    // Secondary Routes: Prayer Times & About Us
    when (secondaryRoute) {
        SecondaryRoute.PRAYER_TIMES -> {
            BackHandler { secondaryRoute = SecondaryRoute.NONE }
            PrayerTimesScreen(
                today = today,
                dateFormat = settings.dateFormat,
                prayerTimes = todayPrayerTimes,
                settings = settings.prayer,
                hasNotificationPermission = hasNotificationPermission,
                canScheduleExactAlarms = canScheduleExactAlarms,
                onRequestNotificationPermission = requestNotificationPermission,
                onOpenExactAlarmSettings = openExactAlarmSettings,
                onUpdateSettings = { transform ->
                    audioManager.playClick()
                    viewModel.updatePrayerSettings(transform)
                },
                onPreviewSound = { opt, vol ->
                    audioManager.playAlertPreview(opt, vol)
                },
                onBack = {
                    audioManager.playClick()
                    audioManager.stopPreview()
                    secondaryRoute = SecondaryRoute.NONE
                }
            )
            return
        }

        SecondaryRoute.ABOUT -> {
            BackHandler { secondaryRoute = SecondaryRoute.NONE }
            AboutScreen(
                onReplayIntro = {
                    audioManager.playClick()
                    secondaryRoute = SecondaryRoute.INTRO_REPLAY
                },
                onBack = {
                    audioManager.playClick()
                    secondaryRoute = SecondaryRoute.NONE
                }
            )
            return
        }

        SecondaryRoute.NONE, SecondaryRoute.INTRO_REPLAY -> Unit
    }

    if (currentTab != KarbanTab.DASHBOARD) {
        BackHandler { currentTab = KarbanTab.DASHBOARD }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.karban_launcher_icon_1797406709268),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "کاربان • ${currentTab.titleFa}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.testTag("topbar_version_badge")
                                    ) {
                                        Text(
                                            text = "نسخه ${PersianFormatters.toPersianDigits(BuildConfig.VERSION_NAME)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (effectiveIsPro) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.testTag("topbar_pro_badge")
                                        ) {
                                            Text(
                                                text = "حرفه‌ای",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "سازنده: جابر وجدانی",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("topbar_developer_credit")
                                )
                            }
                        }
                    },
                    actions = {
                        // Background audio mute/unmute button
                        IconButton(
                            onClick = {
                                audioManager.playClick()
                                viewModel.toggleAmbientAudio()
                            },
                            modifier = Modifier.testTag("topbar_audio_mute_button")
                        ) {
                            Icon(
                                imageVector = if (settings.audio.ambientEnabled) {
                                    Icons.Outlined.MusicNote
                                } else {
                                    Icons.Outlined.MusicOff
                                },
                                contentDescription = if (settings.audio.ambientEnabled) {
                                    "قطع موسیقی پس‌زمینه"
                                } else {
                                    "پخش موسیقی پس‌زمینه"
                                },
                                tint = if (settings.audio.ambientEnabled) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        // Theme mode switcher button with 3-mode menu
                        Box {
                            IconButton(
                                onClick = {
                                    audioManager.playClick()
                                    showThemeMenu = true
                                },
                                modifier = Modifier.testTag("topbar_theme_button")
                            ) {
                                Icon(
                                    imageVector = when (settings.themeMode) {
                                        ThemeMode.LIGHT -> Icons.Outlined.LightMode
                                        ThemeMode.DARK -> Icons.Outlined.DarkMode
                                        ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                                    },
                                    contentDescription = "تغییر پوسته (${settings.themeMode.titleFa})"
                                )
                            }
                            DropdownMenu(
                                expanded = showThemeMenu,
                                onDismissRequest = { showThemeMenu = false }
                            ) {
                                ThemeMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = { Text(mode.titleFa) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = when (mode) {
                                                    ThemeMode.LIGHT -> Icons.Outlined.LightMode
                                                    ThemeMode.DARK -> Icons.Outlined.DarkMode
                                                    ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                                                },
                                                contentDescription = null
                                            )
                                        },
                                        trailingIcon = {
                                            if (settings.themeMode == mode) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        },
                                        onClick = {
                                            audioManager.playClick()
                                            viewModel.setThemeMode(mode)
                                            showThemeMenu = false
                                        },
                                        modifier = Modifier.testTag("theme_menu_${mode.name}")
                                    )
                                }
                            }
                        }

                        // About Karban button
                        IconButton(
                            onClick = {
                                audioManager.playClick()
                                secondaryRoute = SecondaryRoute.ABOUT
                            },
                            modifier = Modifier.testTag("topbar_about_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "درباره کاربان"
                            )
                        }
                    }
                )
            },
            floatingActionButton = {
                if (currentTab == KarbanTab.DASHBOARD || currentTab == KarbanTab.CALENDAR) {
                    FloatingActionButton(
                        onClick = {
                            audioManager.playClick()
                            val targetDate = if (currentTab == KarbanTab.CALENDAR) {
                                calendarState.selectedDate
                            } else {
                                today
                            }
                            editorSession = EditorSession(
                                record = null,
                                initialDate = targetDate,
                                isLeaveMode = false
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        shape = RoundedCornerShape(themeSpec.buttonRadius),
                        modifier = Modifier.testTag("main_fab_add")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "ثبت تردد جدید"
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = if (themeSpec.usesPillNavigation) {
                            MaterialTheme.colorScheme.surface
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        },
                        tonalElevation = if (themeSpec.usesPillNavigation) 2.dp else 0.dp
                    ) {
                        KarbanTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    audioManager.playClick()
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.titleFa
                                    )
                                },
                                label = if (themeSpec.usesCompactDensity) {
                                    if (selected) {
                                        { Text(tab.titleFa, maxLines = 1) }
                                    } else null
                                } else {
                                    { Text(tab.titleFa, maxLines = 1) }
                                },
                                modifier = Modifier.testTag("nav_tab_${tab.name}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        KarbanTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    audioManager.playClick()
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.titleFa
                                    )
                                },
                                label = { Text(tab.titleFa) },
                                modifier = Modifier.testTag("nav_rail_${tab.name}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentMod = Modifier.widthIn(max = 760.dp)
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tabTransition"
                    ) { tab ->
                        when (tab) {
                            KarbanTab.DASHBOARD -> DashboardScreen(
                                uiState = dashboardState,
                                onQuickAddAttendance = { date ->
                                    audioManager.playClick()
                                    editorSession = EditorSession(null, date, isLeaveMode = false)
                                },
                                onQuickAddLeave = { date ->
                                    audioManager.playClick()
                                    editorSession = EditorSession(null, date, isLeaveMode = true)
                                },
                                onEditRecord = { record ->
                                    audioManager.playClick()
                                    editorSession = EditorSession(
                                        record = record,
                                        initialDate = record.date,
                                        isLeaveMode = record.recordType.name != "WORK"
                                    )
                                },
                                onDeleteRecord = { id ->
                                    viewModel.deleteRecord(id) {
                                        audioManager.playWarning()
                                        scope.launch { snackbarHostState.showSnackbar("رکورد حذف شد.") }
                                    }
                                },
                                onEnableDemoMode = {
                                    viewModel.setDemoMode(true) {
                                        audioManager.playSuccess()
                                        scope.launch {
                                            snackbarHostState.showSnackbar("داده‌های آزمایشی برای ماه جاری اضافه شدند.")
                                        }
                                    }
                                },
                                onOpenCalendar = {
                                    audioManager.playClick()
                                    currentTab = KarbanTab.CALENDAR
                                },
                                onOpenPrayerTimes = {
                                    audioManager.playClick()
                                    secondaryRoute = SecondaryRoute.PRAYER_TIMES
                                },
                                modifier = contentMod
                            )

                            KarbanTab.CALENDAR -> CalendarScreen(
                                uiState = calendarState,
                                onPrevMonth = {
                                    audioManager.playClick()
                                    viewModel.changeCalendarMonth(-1)
                                },
                                onNextMonth = {
                                    audioManager.playClick()
                                    viewModel.changeCalendarMonth(1)
                                },
                                onGoToday = {
                                    audioManager.playClick()
                                    viewModel.goToTodayInCalendar()
                                },
                                onSelectDate = {
                                    audioManager.playClick()
                                    viewModel.selectCalendarDate(it)
                                },
                                onToggleCustomHoliday = {
                                    audioManager.playClick()
                                    viewModel.toggleCustomHoliday(it)
                                },
                                onAddAttendanceForDate = { date ->
                                    audioManager.playClick()
                                    editorSession = EditorSession(null, date, isLeaveMode = false)
                                },
                                onAddLeaveForDate = { date ->
                                    audioManager.playClick()
                                    editorSession = EditorSession(null, date, isLeaveMode = true)
                                },
                                onEditRecord = { record ->
                                    audioManager.playClick()
                                    editorSession = EditorSession(
                                        record = record,
                                        initialDate = record.date,
                                        isLeaveMode = record.recordType.name != "WORK"
                                    )
                                },
                                onDeleteRecord = { id ->
                                    viewModel.deleteRecord(id) {
                                        audioManager.playWarning()
                                        scope.launch { snackbarHostState.showSnackbar("رکورد حذف شد.") }
                                    }
                                },
                                modifier = contentMod
                            )

                            KarbanTab.REPORTS -> ReportsScreen(
                                uiState = reportsState,
                                isProUnlocked = effectiveIsPro,
                                onPrevMonth = {
                                    audioManager.playClick()
                                    viewModel.changeReportMonth(-1)
                                },
                                onNextMonth = {
                                    audioManager.playClick()
                                    viewModel.changeReportMonth(1)
                                },
                                onGoCurrentMonth = {
                                    audioManager.playClick()
                                    viewModel.goToCurrentMonthReport()
                                },
                                onExportCsv = { summary: MonthlyReportSummary ->
                                    audioManager.playClick()
                                    pendingCsvContent = viewModel.buildMonthlyCsv(summary, settings.dateFormat)
                                    val fileName = "karban_report_${summary.year}_${summary.month.toString().padStart(2, '0')}.csv"
                                    createCsvLauncher.launch(fileName)
                                },
                                onEditRecord = { record ->
                                    audioManager.playClick()
                                    editorSession = EditorSession(
                                        record = record,
                                        initialDate = record.date,
                                        isLeaveMode = record.recordType.name != "WORK"
                                    )
                                },
                                onDeleteRecord = { id ->
                                    viewModel.deleteRecord(id) {
                                        audioManager.playWarning()
                                        scope.launch { snackbarHostState.showSnackbar("رکورد حذف شد.") }
                                    }
                                },
                                modifier = contentMod
                            )

                            KarbanTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                today = today,
                                hasNotificationPermission = hasNotificationPermission,
                                canScheduleExactAlarms = canScheduleExactAlarms,
                                billingStoreNameFa = billingGateway.storeChannel.titleFa,
                                isBillingConfigured = billingGateway.isConfigured,
                                missingBillingFieldsFa = billingGateway.missingConfigurationFieldsFa,
                                billingConnectionState = billingConnectionState,
                                isPurchaseInProgress = purchaseFlowState is PurchaseFlowState.InProgress,
                                isProUnlocked = effectiveIsPro,
                                onPurchasePro = {
                                    audioManager.playClick()
                                    billingGateway.launchProPurchase(hostActivity) { verified ->
                                        viewModel.saveVerifiedProEntitlement(verified)
                                    }
                                },
                                onRefreshProPurchases = {
                                    audioManager.playClick()
                                    billingGateway.refreshPurchases { verified ->
                                        viewModel.saveVerifiedProEntitlement(verified)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (verified.isPro) "خرید نسخه حرفه‌ای تایید و فعال شد."
                                                else "خریدی برای این حساب ثبت نشده است."
                                            )
                                        }
                                    }
                                },
                                onRequestNotificationPermission = requestNotificationPermission,
                                onOpenExactAlarmSettings = openExactAlarmSettings,
                                onSelectTheme = { mode ->
                                    audioManager.playClick()
                                    viewModel.setThemeMode(mode)
                                },
                                onSelectVisualTheme = { visualTheme ->
                                    audioManager.playClick()
                                    viewModel.setVisualTheme(visualTheme)
                                },
                                onSelectFontOption = { fontOption ->
                                    audioManager.playClick()
                                    viewModel.setFontOption(fontOption)
                                },
                                onUpdateAudio = viewModel::updateAudioSettings,
                                onUpdateReminders = viewModel::updateReminderSettings,
                                onPreviewSound = { opt, vol ->
                                    audioManager.playAlertPreview(opt, vol)
                                },
                                onOpenPrayerTimes = {
                                    audioManager.playClick()
                                    secondaryRoute = SecondaryRoute.PRAYER_TIMES
                                },
                                onOpenAbout = {
                                    audioManager.playClick()
                                    secondaryRoute = SecondaryRoute.ABOUT
                                },
                                onReplayIntro = {
                                    audioManager.playClick()
                                    secondaryRoute = SecondaryRoute.INTRO_REPLAY
                                },
                                onUpdateDailyRequiredMinutes = viewModel::updateDailyRequiredMinutes,
                                onToggleWorkingDay = viewModel::toggleWorkingDay,
                                onToggleWeekendDay = viewModel::toggleWeekendDay,
                                onSetUseCustomSchedule = viewModel::setUseCustomSchedule,
                                onUpdateCustomScheduleDay = viewModel::updateCustomScheduleDay,
                                onUpdateOvertimeRule = viewModel::updateOvertimeRule,
                                onUpdateOvertimeThreshold = viewModel::updateOvertimeThreshold,
                                onSetCountHolidayAsOvertime = viewModel::setCountHolidayAsOvertime,
                                onUpdateAnnualLeaveQuota = viewModel::updateAnnualLeaveQuota,
                                onUpdateDateFormat = viewModel::updateDateFormat,
                                onExportJsonBackup = {
                                    audioManager.playClick()
                                    val fileName = "karban_backup_${today.key}.json"
                                    createJsonBackupLauncher.launch(fileName)
                                },
                                onRequestJsonRestore = {
                                    audioManager.playClick()
                                    openJsonRestoreLauncher.launch(arrayOf("application/json", "text/*"))
                                },
                                onToggleDemoMode = { enabled ->
                                    viewModel.setDemoMode(enabled) {
                                        if (enabled) audioManager.playSuccess() else audioManager.playWarning()
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (enabled) "حالت آزمایشی فعال شد."
                                                else "داده‌های آزمایشی حذف شدند."
                                            )
                                        }
                                    }
                                },
                                onDeleteAllData = {
                                    viewModel.deleteAllData {
                                        audioManager.playWarning()
                                        scope.launch {
                                            snackbarHostState.showSnackbar("تمام اطلاعات با موفقیت پاکسازی شد.")
                                        }
                                    }
                                },
                                modifier = contentMod
                            )
                        }
                    }
                }
            }
        }
    }
}
