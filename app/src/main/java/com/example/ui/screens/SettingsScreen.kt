package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.billing.BillingConnectionState
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.AppFontOption
import com.example.domain.model.AppVisualTheme
import com.example.domain.model.AudioSettings
import com.example.domain.model.OvertimeRule
import com.example.domain.model.ReminderSettings
import com.example.domain.model.ThemeMode
import com.example.domain.model.WorkSettings
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.theme.LocalKarbanThemeSpec
import com.example.ui.theme.karbanCardBorder
import com.example.ui.theme.karbanCardElevation

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: WorkSettings,
    today: JalaliDate,
    hasNotificationPermission: Boolean,
    canScheduleExactAlarms: Boolean,
    billingStoreNameFa: String,
    isBillingConfigured: Boolean,
    missingBillingFieldsFa: List<String>,
    billingConnectionState: BillingConnectionState,
    isPurchaseInProgress: Boolean,
    isProUnlocked: Boolean,
    onPurchasePro: () -> Unit,
    onRefreshProPurchases: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectVisualTheme: (AppVisualTheme) -> Unit,
    onSelectFontOption: (AppFontOption) -> Unit,
    onUpdateAudio: ((AudioSettings) -> AudioSettings) -> Unit,
    onUpdateReminders: ((ReminderSettings) -> ReminderSettings) -> Unit,
    onPreviewSound: (AlertSoundOption, Float) -> Unit,
    onOpenPrayerTimes: () -> Unit,
    onOpenAbout: () -> Unit,
    onReplayIntro: () -> Unit,
    onUpdateDailyRequiredMinutes: (Int) -> Unit,
    onToggleWorkingDay: (Int) -> Unit,
    onToggleWeekendDay: (Int) -> Unit,
    onSetUseCustomSchedule: (Boolean) -> Unit,
    onUpdateCustomScheduleDay: (Int, Int) -> Unit,
    onUpdateOvertimeRule: (OvertimeRule) -> Unit,
    onUpdateOvertimeThreshold: (Int) -> Unit,
    onSetCountHolidayAsOvertime: (Boolean) -> Unit,
    onUpdateAnnualLeaveQuota: (Int) -> Unit,
    onUpdateDateFormat: (JalaliDateFormat) -> Unit,
    onExportJsonBackup: () -> Unit,
    onRequestJsonRestore: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onDeleteAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDisableDemoConfirm by remember { mutableStateOf(false) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }

    if (showDisableDemoConfirm) {
        ConfirmActionDialog(
            title = "خروج از حالت آزمایشی",
            message = "با غیرفعال کردن حالت آزمایشی، فقط رکوردهای نمونه حذف می‌شوند و اطلاعات شخصی شما دست‌نخورده باقی می‌ماند. ادامه می‌دهید؟",
            confirmText = "حذف داده‌های نمونه",
            onConfirm = {
                showDisableDemoConfirm = false
                onToggleDemoMode(false)
            },
            onDismiss = { showDisableDemoConfirm = false }
        )
    }

    if (showDeleteAllConfirm) {
        ConfirmActionDialog(
            title = "حذف کامل تمام اطلاعات",
            message = "تمام رکوردهای حضور، مرخصی‌ها و تعطیلات ثبت‌شده برای همیشه پاک می‌شوند. آیا مطمئن هستید؟",
            confirmText = "حذف کامل",
            onConfirm = {
                showDeleteAllConfirm = false
                onDeleteAllData()
            },
            onDismiss = { showDeleteAllConfirm = false }
        )
    }

    val themeSpec = LocalKarbanThemeSpec.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(themeSpec.contentPadding),
        verticalArrangement = Arrangement.spacedBy(themeSpec.sectionSpacing)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تنظیمات کاربان",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("settings_version_badge")
                ) {
                    Text(
                        text = "نسخه ${PersianFormatters.toPersianDigits(BuildConfig.VERSION_NAME)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Theme, Visual Layout & Font Selection
        item {
            ThemeSettingsSection(
                themeMode = settings.themeMode,
                visualTheme = settings.visualTheme,
                fontOption = settings.fontOption,
                onSelectTheme = onSelectTheme,
                onSelectVisualTheme = onSelectVisualTheme,
                onSelectFontOption = onSelectFontOption
            )
        }

        // Pro Store Upgrade & Purchase Verification
        item {
            ProBillingSettingsSection(
                storeNameFa = billingStoreNameFa,
                isConfigured = isBillingConfigured,
                missingFieldsFa = missingBillingFieldsFa,
                connectionState = billingConnectionState,
                isPurchaseInProgress = isPurchaseInProgress,
                isProUnlocked = isProUnlocked,
                proProductId = settings.proProductId,
                proOrderId = settings.proOrderId,
                onPurchasePro = onPurchasePro,
                onRefreshPurchases = onRefreshProPurchases
            )
        }

        // Audio & Sound Effects
        item {
            AudioSettingsSection(
                audio = settings.audio,
                onUpdateAudio = onUpdateAudio
            )
        }

        // Reminders and Notifications
        item {
            RemindersSettingsSection(
                reminders = settings.reminders,
                hasNotificationPermission = hasNotificationPermission,
                canScheduleExactAlarms = canScheduleExactAlarms,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                onUpdateReminders = onUpdateReminders,
                onPreviewSound = onPreviewSound
            )
        }

        // Prayer Times & About Us links
        item {
            PrayerAndAboutLinksSection(
                prayerSettings = settings.prayer,
                onOpenPrayerTimes = onOpenPrayerTimes,
                onOpenAbout = onOpenAbout,
                onReplayIntro = onReplayIntro
            )
        }

        // Work Hours & Schedule
        item {
            SettingsCard(title = "ساعات موظف و برنامه کاری") {
                StepperRow(
                    label = "ساعت موظف روزانه",
                    valueText = PersianFormatters.formatDurationWords(settings.dailyRequiredMinutes),
                    onDecrement = { onUpdateDailyRequiredMinutes(settings.dailyRequiredMinutes - 15) },
                    onIncrement = { onUpdateDailyRequiredMinutes(settings.dailyRequiredMinutes + 15) },
                    testTagPrefix = "daily_required"
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "روزهای کاری هفته",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    JalaliDate.WEEKDAY_NAMES.forEachIndexed { idx, name ->
                        FilterChip(
                            selected = settings.workingDays.contains(idx),
                            onClick = { onToggleWorkingDay(idx) },
                            label = { Text(name) },
                            modifier = Modifier.testTag("working_day_chip_$idx")
                        )
                    }
                }

                Text(
                    text = "روزهای تعطیل پایان هفته",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    JalaliDate.WEEKDAY_NAMES.forEachIndexed { idx, name ->
                        FilterChip(
                            selected = settings.weekendDays.contains(idx),
                            onClick = { onToggleWeekendDay(idx) },
                            label = { Text(name) },
                            modifier = Modifier.testTag("weekend_day_chip_$idx")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "برنامه ساعتی سفارشی روزهای هفته",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "تعیین ساعت موظف متفاوت برای هر روز (مثلاً پنج‌شنبه ۴ ساعت)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.useCustomSchedule,
                        onCheckedChange = onSetUseCustomSchedule,
                        modifier = Modifier.testTag("custom_schedule_switch")
                    )
                }

                if (settings.useCustomSchedule) {
                    settings.workingDays.sorted().forEach { dayIdx ->
                        val mins = settings.customScheduleMinutes[dayIdx] ?: settings.dailyRequiredMinutes
                        StepperRow(
                            label = JalaliDate.WEEKDAY_NAMES[dayIdx],
                            valueText = PersianFormatters.formatDurationCompact(mins),
                            onDecrement = { onUpdateCustomScheduleDay(dayIdx, mins - 30) },
                            onIncrement = { onUpdateCustomScheduleDay(dayIdx, mins + 30) },
                            testTagPrefix = "custom_day_$dayIdx"
                        )
                    }
                }
            }
        }

        // Overtime Rules
        item {
            SettingsCard(title = "قوانین محاسبه اضافه‌کاری") {
                OvertimeRule.entries.forEach { rule ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUpdateOvertimeRule(rule) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        RadioButton(
                            selected = settings.overtimeRule == rule,
                            onClick = { onUpdateOvertimeRule(rule) }
                        )
                        Column(modifier = Modifier.padding(top = 6.dp)) {
                            Text(
                                text = rule.titleFa,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = rule.descriptionFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (settings.overtimeRule == OvertimeRule.THRESHOLD_EXCESS) {
                    StepperRow(
                        label = "آستانه حداقل اضافه‌کاری",
                        valueText = "${PersianFormatters.toPersianDigits(settings.overtimeThresholdMinutes)} دقیقه",
                        onDecrement = { onUpdateOvertimeThreshold(settings.overtimeThresholdMinutes - 5) },
                        onIncrement = { onUpdateOvertimeThreshold(settings.overtimeThresholdMinutes + 5) },
                        testTagPrefix = "overtime_threshold"
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "کارکرد در تعطیلات = اضافه‌کاری",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "تمام ساعات کارکرد در روزهای تعطیل و آخر هفته به عنوان اضافه‌کاری ثبت شود",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.countHolidayWorkAsOvertime,
                        onCheckedChange = onSetCountHolidayAsOvertime
                    )
                }
            }
        }

        // Leave Quota & Jalali Format
        item {
            SettingsCard(title = "سهمیه مرخصی و قالب تاریخ") {
                StepperRow(
                    label = "سقف مرخصی استحقاقی سالانه",
                    valueText = "${PersianFormatters.toPersianDigits(settings.annualLeaveQuotaDays)} روز",
                    onDecrement = { onUpdateAnnualLeaveQuota(settings.annualLeaveQuotaDays - 1) },
                    onIncrement = { onUpdateAnnualLeaveQuota(settings.annualLeaveQuotaDays + 1) },
                    testTagPrefix = "leave_quota"
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "قالب نمایش تاریخ جلالی",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                JalaliDateFormat.entries.forEach { fmt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUpdateDateFormat(fmt) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.dateFormat == fmt,
                            onClick = { onUpdateDateFormat(fmt) }
                        )
                        Column {
                            Text(
                                text = fmt.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = today.format(fmt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }

        // Backup, Restore & Demo Mode
        item {
            SettingsCard(title = "پشتیبان‌گیری، بازیابی و داده‌ها") {
                Text(
                    text = "تمام اطلاعات به صورت آفلاین در حافظه گوشی نگهداری می‌شوند. می‌توانید نسخه پشتیبان JSON تهیه یا بازیابی کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onExportJsonBackup,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("backup_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Backup,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("پشتیبان JSON")
                    }
                    OutlinedButton(
                        onClick = onRequestJsonRestore,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("restore_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("بازیابی JSON")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "حالت آزمایشی (داده‌های نمونه)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "افزودن رکوردهای نمونه برای مشاهده گزارش‌ها و تقویم",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.isDemoModeEnabled,
                        onCheckedChange = { enable ->
                            if (enable) onToggleDemoMode(true)
                            else showDisableDemoConfirm = true
                        },
                        modifier = Modifier.testTag("settings_demo_switch")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                OutlinedButton(
                    onClick = { showDeleteAllConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_all_data_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("پاکسازی کامل تمام اطلاعات")
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_developer_footer")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "کاربان • نسخه ${PersianFormatters.toPersianDigits(BuildConfig.VERSION_NAME)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "سازنده: جابر وجدانی",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("settings_developer_credit")
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    val themeSpec = LocalKarbanThemeSpec.current
    Card(
        shape = RoundedCornerShape(themeSpec.cardRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = karbanCardBorder(),
        elevation = karbanCardElevation(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    testTagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onDecrement,
                modifier = Modifier.testTag("${testTagPrefix}_dec")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Remove,
                    contentDescription = "کاهش $label"
                )
            }
            IconButton(
                onClick = onIncrement,
                modifier = Modifier.testTag("${testTagPrefix}_inc")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "افزایش $label"
                )
            }
        }
    }
}
