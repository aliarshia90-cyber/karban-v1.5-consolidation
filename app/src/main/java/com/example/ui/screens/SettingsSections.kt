package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.billing.BillingConnectionState
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.AppFontOption
import com.example.domain.model.AppVisualTheme
import com.example.domain.model.AudioSettings
import com.example.domain.model.PrayerSettings
import com.example.domain.model.ReminderSettings
import com.example.domain.model.ThemeMode
import com.example.ui.components.PersianTimePickerDialog
import com.example.ui.theme.LocalKarbanThemeSpec
import com.example.ui.theme.karbanCardBorder
import com.example.ui.theme.karbanCardElevation
import com.example.ui.theme.toFontFamily

@Composable
fun ThemeSettingsSection(
    themeMode: ThemeMode,
    visualTheme: AppVisualTheme,
    fontOption: AppFontOption,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectVisualTheme: (AppVisualTheme) -> Unit,
    onSelectFontOption: (AppFontOption) -> Unit
) {
    val themeSpec = LocalKarbanThemeSpec.current

    SettingsSectionCard(title = "ظاهر، تم بصری و فونت برنامه", icon = Icons.Outlined.Palette) {
        Text(
            text = "حالت روشنایی",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        ThemeMode.entries.forEach { mode ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectTheme(mode) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = themeMode == mode,
                    onClick = { onSelectTheme(mode) },
                    modifier = Modifier.testTag("theme_radio_${mode.name}")
                )
                Text(
                    text = mode.titleFa,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (themeMode == mode) FontWeight.Bold else FontWeight.Normal
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Text(
            text = "چیدمان و تم بصری (رایگان برای همه کاربران)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "هر تم چیدمان داشبورد، شکل کارت‌ها و فضای کلی برنامه را تغییر می‌دهد.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        AppVisualTheme.entries.forEach { theme ->
            val selected = visualTheme == theme
            Surface(
                onClick = { onSelectVisualTheme(theme) },
                shape = RoundedCornerShape(themeSpec.buttonRadius),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                },
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("visual_theme_${theme.name}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = theme.titleFa,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            if (theme == AppVisualTheme.MODERN_STUDIO) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "پیش‌فرض جدید",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = theme.subtitleFa,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = "انتخاب شده",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.FontDownload,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "فونت برنامه (مستقل از تم)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
        AppFontOption.entries.forEach { font ->
            val selected = fontOption == font
            Surface(
                onClick = { onSelectFontOption(font) },
                shape = RoundedCornerShape(themeSpec.buttonRadius),
                color = if (selected) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                },
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("font_option_${font.name}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { onSelectFontOption(font) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = font.titleFa,
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = font.toFontFamily(),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "نمونه فارسی: کاربان، مدیریت دقیق حضور و ساعات کاری ۱۴۰۵",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = font.toFontFamily(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProBillingSettingsSection(
    storeNameFa: String,
    isConfigured: Boolean,
    missingFieldsFa: List<String>,
    connectionState: BillingConnectionState,
    isPurchaseInProgress: Boolean,
    isProUnlocked: Boolean,
    proProductId: String,
    proOrderId: String,
    onPurchasePro: () -> Unit,
    onRefreshPurchases: () -> Unit
) {
    val themeSpec = LocalKarbanThemeSpec.current

    SettingsSectionCard(
        title = "نسخه حرفه‌ای کاربان ($storeNameFa)",
        icon = Icons.Outlined.WorkspacePremium
    ) {
        Surface(
            color = if (isProUnlocked) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            },
            shape = RoundedCornerShape(themeSpec.buttonRadius),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isProUnlocked) Icons.Outlined.Verified else Icons.Outlined.WorkspacePremium,
                        contentDescription = null,
                        tint = if (isProUnlocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isProUnlocked) "نسخه حرفه‌ای فعال است" else "وضعیت: نسخه رایگان فعال",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (isProUnlocked) {
                        buildString {
                            append("تمامی قابلیت‌های تحلیلی پیشرفته و پشتیبانی از توسعه کاربان برای شما فعال است.")
                            if (proProductId.isNotBlank()) append("\nشناسه محصول: $proProductId")
                            if (proOrderId.isNotBlank()) append("\nکد پیگیری سفارش: $proOrderId")
                        }
                    } else {
                        "ارتقا از طریق درگاه پرداخت رسمی $storeNameFa انجام می‌شود و خریدهای قبلی نیز با تایید امضای دیجیتال فروشگاه بازیابی می‌شوند."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val statusText = when (connectionState) {
            BillingConnectionState.NotConfigured -> "در انتظار تنظیم شناسه محصول و کلید عمومی $storeNameFa"
            BillingConnectionState.Connecting -> "در حال اتصال به سرویس پرداخت $storeNameFa..."
            BillingConnectionState.Connected -> "متصل به درگاه پرداخت رسمی $storeNameFa"
            is BillingConnectionState.Unavailable -> connectionState.messageFa
        }
        Text(
            text = "وضعیت اتصال: $statusText",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("billing_connection_status")
        )

        if (!isConfigured && missingFieldsFa.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(themeSpec.buttonRadius),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("billing_missing_config_box")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "مقادیر مورد نیاز برای فعال‌سازی پرداخت $storeNameFa:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    missingFieldsFa.forEach { field ->
                        Text(
                            text = "• $field",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }

        if (!isProUnlocked) {
            Button(
                onClick = onPurchasePro,
                enabled = isConfigured && !isPurchaseInProgress,
                shape = RoundedCornerShape(themeSpec.buttonRadius),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("purchase_pro_button")
            ) {
                if (isPurchaseInProgress) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("ارتقا به نسخه حرفه‌ای از $storeNameFa")
            }
        }

        OutlinedButton(
            onClick = onRefreshPurchases,
            enabled = isConfigured && !isPurchaseInProgress,
            shape = RoundedCornerShape(themeSpec.buttonRadius),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("refresh_pro_purchases_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("بررسی و بازیابی خریدهای قبلی")
        }
    }
}

@Composable
fun AudioSettingsSection(
    audio: AudioSettings,
    onUpdateAudio: ((AudioSettings) -> AudioSettings) -> Unit
) {
    SettingsSectionCard(title = "موسیقی پس‌زمینه و افکت‌های صوتی", icon = Icons.Outlined.MusicNote) {
        SwitchRow(
            title = "موسیقی آرام پس‌زمینه",
            subtitle = "پخش ملایم هنگام باز بودن برنامه و توقف خودکار در پس‌زمینه",
            checked = audio.ambientEnabled,
            onCheckedChange = { enabled -> onUpdateAudio { it.copy(ambientEnabled = enabled) } },
            testTag = "ambient_audio_switch"
        )
        if (audio.ambientEnabled) {
            Text(
                text = "بلندی موسیقی پس‌زمینه: ${PersianFormatters.toPersianDigits((audio.ambientVolume * 100).toInt())}٪",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = audio.ambientVolume,
                onValueChange = { v -> onUpdateAudio { it.copy(ambientVolume = v) } },
                valueRange = 0f..1f
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        SwitchRow(
            title = "افکت‌های صوتی برنامه",
            subtitle = "پخش صداهای تعاملی دکمه‌ها و اعلان‌های درون‌برنامه‌ای",
            checked = audio.sfxEnabled,
            onCheckedChange = { enabled -> onUpdateAudio { it.copy(sfxEnabled = enabled) } },
            testTag = "sfx_master_switch"
        )

        if (audio.sfxEnabled) {
            SwitchRow(
                title = "صدای کلیک دکمه‌ها",
                subtitle = null,
                checked = audio.clickSfxEnabled,
                onCheckedChange = { v -> onUpdateAudio { it.copy(clickSfxEnabled = v) } },
                testTag = "sfx_click_switch"
            )
            SwitchRow(
                title = "صدای ثبت موفق تردد",
                subtitle = null,
                checked = audio.successSfxEnabled,
                onCheckedChange = { v -> onUpdateAudio { it.copy(successSfxEnabled = v) } },
                testTag = "sfx_success_switch"
            )
            SwitchRow(
                title = "صدای هشدار و خطا",
                subtitle = null,
                checked = audio.warningSfxEnabled,
                onCheckedChange = { v -> onUpdateAudio { it.copy(warningSfxEnabled = v) } },
                testTag = "sfx_warning_switch"
            )
            Text(
                text = "بلندی افکت‌های صوتی: ${PersianFormatters.toPersianDigits((audio.sfxVolume * 100).toInt())}٪",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = audio.sfxVolume,
                onValueChange = { v -> onUpdateAudio { it.copy(sfxVolume = v) } },
                valueRange = 0f..1f
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersSettingsSection(
    reminders: ReminderSettings,
    hasNotificationPermission: Boolean,
    canScheduleExactAlarms: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onUpdateReminders: ((ReminderSettings) -> ReminderSettings) -> Unit,
    onPreviewSound: (AlertSoundOption, Float) -> Unit
) {
    var showArrivalPicker by remember { mutableStateOf(false) }
    var showDeparturePicker by remember { mutableStateOf(false) }

    if (showArrivalPicker) {
        PersianTimePickerDialog(
            title = "زمان یادآور ورود",
            initialMinutes = reminders.arrivalMinutes,
            onConfirm = { mins ->
                onUpdateReminders { it.copy(arrivalMinutes = mins) }
                showArrivalPicker = false
            },
            onDismiss = { showArrivalPicker = false }
        )
    }
    if (showDeparturePicker) {
        PersianTimePickerDialog(
            title = "زمان یادآور خروج",
            initialMinutes = reminders.departureMinutes,
            onConfirm = { mins ->
                onUpdateReminders { it.copy(departureMinutes = mins) }
                showDeparturePicker = false
            },
            onDismiss = { showDeparturePicker = false }
        )
    }

    SettingsSectionCard(title = "یادآورها و اعلان‌ها", icon = Icons.Outlined.NotificationsActive) {
        if (!hasNotificationPermission) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "برای نمایش یادآورها، مجوز اعلان سیستم لازم است.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(onClick = onRequestNotificationPermission, modifier = Modifier.fillMaxWidth()) {
                        Text("اعطای مجوز اعلان")
                    }
                }
            }
        }
        if (!canScheduleExactAlarms) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "برای زنگ دقیق در ساعت تعیین‌شده، مجوز زنگ دقیق اندروید توصیه می‌شود.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(onClick = onOpenExactAlarmSettings, modifier = Modifier.fillMaxWidth()) {
                        Text("تنظیم مجوز زنگ دقیق")
                    }
                }
            }
        }

        SwitchRow(
            title = "فعال‌سازی یادآورهای حضور",
            subtitle = "کلید اصلی خاموش/روشن کردن همه یادآورهای ورود و خروج",
            checked = reminders.masterEnabled,
            onCheckedChange = { enabled ->
                if (enabled && !hasNotificationPermission) onRequestNotificationPermission()
                onUpdateReminders { it.copy(masterEnabled = enabled) }
            },
            testTag = "reminders_master_switch"
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Arrival reminder
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("یادآور ساعت ورود", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                TextButton(
                    onClick = { showArrivalPicker = true },
                    enabled = reminders.masterEnabled,
                    modifier = Modifier.testTag("arrival_reminder_time_btn")
                ) {
                    Icon(Icons.Outlined.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ساعت: ${PersianFormatters.formatTimeOfDay(reminders.arrivalMinutes)}")
                }
            }
            Switch(
                checked = reminders.arrivalEnabled,
                enabled = reminders.masterEnabled,
                onCheckedChange = { v -> onUpdateReminders { it.copy(arrivalEnabled = v) } },
                modifier = Modifier.testTag("arrival_reminder_switch")
            )
        }

        // Departure reminder
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("یادآور ساعت خروج", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                TextButton(
                    onClick = { showDeparturePicker = true },
                    enabled = reminders.masterEnabled,
                    modifier = Modifier.testTag("departure_reminder_time_btn")
                ) {
                    Icon(Icons.Outlined.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ساعت: ${PersianFormatters.formatTimeOfDay(reminders.departureMinutes)}")
                }
            }
            Switch(
                checked = reminders.departureEnabled,
                enabled = reminders.masterEnabled,
                onCheckedChange = { v -> onUpdateReminders { it.copy(departureEnabled = v) } },
                modifier = Modifier.testTag("departure_reminder_switch")
            )
        }

        Text("روزهای فعال یادآور", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            JalaliDate.WEEKDAY_NAMES.forEachIndexed { idx, name ->
                FilterChip(
                    selected = reminders.activeWeekdays.contains(idx),
                    enabled = reminders.masterEnabled,
                    onClick = {
                        onUpdateReminders { current ->
                            val set = current.activeWeekdays.toMutableSet()
                            if (set.contains(idx)) set.remove(idx) else set.add(idx)
                            current.copy(activeWeekdays = set)
                        }
                    },
                    label = { Text(name) }
                )
            }
        }

        Text("صدای یادآور", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AlertSoundOption.entries.forEach { opt ->
                FilterChip(
                    selected = reminders.sound == opt,
                    onClick = { onUpdateReminders { it.copy(sound = opt) } },
                    label = { Text(opt.titleFa) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    text = "بلندی صدا: ${PersianFormatters.toPersianDigits((reminders.volume * 100).toInt())}٪",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            TextButton(onClick = { onPreviewSound(reminders.sound, reminders.volume) }) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("تست صدا")
            }
        }
        Slider(
            value = reminders.volume,
            onValueChange = { vol -> onUpdateReminders { it.copy(volume = vol) } },
            valueRange = 0f..1f
        )
    }
}

@Composable
fun PrayerAndAboutLinksSection(
    prayerSettings: PrayerSettings,
    onOpenPrayerTimes: () -> Unit,
    onOpenAbout: () -> Unit,
    onReplayIntro: () -> Unit
) {
    SettingsSectionCard(title = "اوقات شرعی و معرفی برنامه", icon = Icons.Outlined.Mosque) {
        Text(
            text = "شهر فعلی: ${prayerSettings.cityName} • روش: ${prayerSettings.method.titleFa}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(
            onClick = onOpenPrayerTimes,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_open_prayer_btn")
        ) {
            Icon(Icons.Outlined.Mosque, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("تنظیمات اوقات شرعی و اعلان اذان")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onOpenAbout,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("settings_open_about_btn")
            ) {
                Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("درباره کاربان")
            }
            OutlinedButton(
                onClick = onReplayIntro,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("settings_replay_intro_btn")
            ) {
                Text("معرفی برنامه")
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
