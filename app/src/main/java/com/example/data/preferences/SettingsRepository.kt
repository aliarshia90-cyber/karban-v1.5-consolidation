package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.AppFontOption
import com.example.domain.model.AppVisualTheme
import com.example.domain.model.AudioSettings
import com.example.domain.model.OvertimeRule
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.PrayerSettings
import com.example.domain.model.ReminderSettings
import com.example.domain.model.ThemeMode
import com.example.domain.model.WorkSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.karbanDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "karban_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        // Existing preserved keys
        val DAILY_REQUIRED_MINUTES = intPreferencesKey("daily_required_minutes")
        val WORKING_DAYS = stringPreferencesKey("working_days")
        val WEEKEND_DAYS = stringPreferencesKey("weekend_days")
        val USE_CUSTOM_SCHEDULE = booleanPreferencesKey("use_custom_schedule")
        val CUSTOM_SCHEDULE = stringPreferencesKey("custom_schedule")
        val OVERTIME_RULE = stringPreferencesKey("overtime_rule")
        val OVERTIME_THRESHOLD_MINUTES = intPreferencesKey("overtime_threshold_minutes")
        val COUNT_HOLIDAY_AS_OVERTIME = booleanPreferencesKey("count_holiday_as_overtime")
        val ANNUAL_LEAVE_QUOTA_DAYS = intPreferencesKey("annual_leave_quota_days")
        val JALALI_DATE_FORMAT = stringPreferencesKey("jalali_date_format")
        val DEMO_MODE_ENABLED = booleanPreferencesKey("demo_mode_enabled")

        // New upgrade keys
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val VISUAL_THEME = stringPreferencesKey("visual_theme")
        val FONT_OPTION = stringPreferencesKey("font_option")
        val HAS_SEEN_INTRO = booleanPreferencesKey("has_seen_intro")

        // Pro billing entitlement cache
        val PRO_UNLOCKED = booleanPreferencesKey("pro_unlocked")
        val PRO_STORE_CHANNEL = stringPreferencesKey("pro_store_channel")
        val PRO_PRODUCT_ID = stringPreferencesKey("pro_product_id")
        val PRO_ORDER_ID = stringPreferencesKey("pro_order_id")
        val PRO_VERIFIED_AT = longPreferencesKey("pro_verified_at")

        // Audio
        val AMBIENT_ENABLED = booleanPreferencesKey("ambient_audio_enabled")
        val AMBIENT_VOLUME = floatPreferencesKey("ambient_volume")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val SFX_CLICK_ENABLED = booleanPreferencesKey("sfx_click_enabled")
        val SFX_SUCCESS_ENABLED = booleanPreferencesKey("sfx_success_enabled")
        val SFX_WARNING_ENABLED = booleanPreferencesKey("sfx_warning_enabled")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")

        // Reminders
        val REMINDERS_MASTER_ENABLED = booleanPreferencesKey("reminders_master_enabled")
        val ARRIVAL_REMINDER_ENABLED = booleanPreferencesKey("arrival_reminder_enabled")
        val ARRIVAL_REMINDER_MINUTES = intPreferencesKey("arrival_reminder_minutes")
        val DEPARTURE_REMINDER_ENABLED = booleanPreferencesKey("departure_reminder_enabled")
        val DEPARTURE_REMINDER_MINUTES = intPreferencesKey("departure_reminder_minutes")
        val REMINDER_WEEKDAYS = stringPreferencesKey("reminder_weekdays")
        val REMINDER_SOUND = stringPreferencesKey("reminder_sound")
        val REMINDER_VOLUME = floatPreferencesKey("reminder_volume")

        // Prayer Times & Adhan
        val PRAYER_CITY_ID = stringPreferencesKey("prayer_city_id")
        val PRAYER_CITY_NAME = stringPreferencesKey("prayer_city_name")
        val PRAYER_LATITUDE = doublePreferencesKey("prayer_latitude")
        val PRAYER_LONGITUDE = doublePreferencesKey("prayer_longitude")
        val PRAYER_METHOD = stringPreferencesKey("prayer_method")
        val ADHAN_MASTER_ENABLED = booleanPreferencesKey("adhan_master_enabled")
        val ADHAN_FAJR_ENABLED = booleanPreferencesKey("adhan_fajr_enabled")
        val ADHAN_SUNRISE_ENABLED = booleanPreferencesKey("adhan_sunrise_enabled")
        val ADHAN_DHUHR_ENABLED = booleanPreferencesKey("adhan_dhuhr_enabled")
        val ADHAN_SUNSET_ENABLED = booleanPreferencesKey("adhan_sunset_enabled")
        val ADHAN_MAGHRIB_ENABLED = booleanPreferencesKey("adhan_maghrib_enabled")
        val ADHAN_SOUND = stringPreferencesKey("adhan_sound")
        val ADHAN_VOLUME = floatPreferencesKey("adhan_volume")
    }

    val settingsFlow: Flow<WorkSettings> = context.karbanDataStore.data.map { prefs ->
        fromPreferences(prefs)
    }

    suspend fun getSnapshot(): WorkSettings = settingsFlow.first()

    suspend fun updateSettings(transform: (WorkSettings) -> WorkSettings) {
        context.karbanDataStore.edit { prefs ->
            val current = fromPreferences(prefs)
            val updated = transform(current)
            writeToPreferences(prefs, updated)
        }
    }

    suspend fun replaceSettings(settings: WorkSettings) {
        context.karbanDataStore.edit { prefs ->
            writeToPreferences(prefs, settings)
        }
    }

    private fun fromPreferences(prefs: Preferences): WorkSettings {
        val defaults = WorkSettings()
        val workingDays = prefs[Keys.WORKING_DAYS]
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull() }
            ?.filter { it in 0..6 }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: defaults.workingDays

        val weekendDays = prefs[Keys.WEEKEND_DAYS]
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull() }
            ?.filter { it in 0..6 }
            ?.toSet()
            ?: defaults.weekendDays

        val customSchedule = prefs[Keys.CUSTOM_SCHEDULE]
            ?.split(";")
            ?.mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) {
                    val day = parts[0].toIntOrNull()
                    val mins = parts[1].toIntOrNull()
                    if (day != null && mins != null && day in 0..6) day to mins else null
                } else null
            }
            ?.toMap()
            ?.takeIf { it.isNotEmpty() }
            ?: defaults.customScheduleMinutes

        val overtimeRule = prefs[Keys.OVERTIME_RULE]
            ?.let { runCatching { OvertimeRule.valueOf(it) }.getOrNull() }
            ?: defaults.overtimeRule

        val dateFormat = prefs[Keys.JALALI_DATE_FORMAT]
            ?.let { runCatching { JalaliDateFormat.valueOf(it) }.getOrNull() }
            ?: defaults.dateFormat

        val themeMode = prefs[Keys.THEME_MODE]
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: defaults.themeMode

        val visualTheme = prefs[Keys.VISUAL_THEME]
            ?.let { runCatching { AppVisualTheme.valueOf(it) }.getOrNull() }
            ?: defaults.visualTheme

        val fontOption = prefs[Keys.FONT_OPTION]
            ?.let { runCatching { AppFontOption.valueOf(it) }.getOrNull() }
            ?: defaults.fontOption

        val audioDefaults = defaults.audio
        val audio = AudioSettings(
            ambientEnabled = prefs[Keys.AMBIENT_ENABLED] ?: audioDefaults.ambientEnabled,
            ambientVolume = (prefs[Keys.AMBIENT_VOLUME] ?: audioDefaults.ambientVolume).coerceIn(0f, 1f),
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: audioDefaults.sfxEnabled,
            clickSfxEnabled = prefs[Keys.SFX_CLICK_ENABLED] ?: audioDefaults.clickSfxEnabled,
            successSfxEnabled = prefs[Keys.SFX_SUCCESS_ENABLED] ?: audioDefaults.successSfxEnabled,
            warningSfxEnabled = prefs[Keys.SFX_WARNING_ENABLED] ?: audioDefaults.warningSfxEnabled,
            sfxVolume = (prefs[Keys.SFX_VOLUME] ?: audioDefaults.sfxVolume).coerceIn(0f, 1f)
        )

        val remDefaults = defaults.reminders
        val reminderWeekdays = prefs[Keys.REMINDER_WEEKDAYS]
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull() }
            ?.filter { it in 0..6 }
            ?.toSet()
            ?: remDefaults.activeWeekdays
        val reminderSound = prefs[Keys.REMINDER_SOUND]
            ?.let { runCatching { AlertSoundOption.valueOf(it) }.getOrNull() }
            ?: remDefaults.sound
        val reminders = ReminderSettings(
            masterEnabled = prefs[Keys.REMINDERS_MASTER_ENABLED] ?: remDefaults.masterEnabled,
            arrivalEnabled = prefs[Keys.ARRIVAL_REMINDER_ENABLED] ?: remDefaults.arrivalEnabled,
            arrivalMinutes = (prefs[Keys.ARRIVAL_REMINDER_MINUTES] ?: remDefaults.arrivalMinutes).coerceIn(0, 1439),
            departureEnabled = prefs[Keys.DEPARTURE_REMINDER_ENABLED] ?: remDefaults.departureEnabled,
            departureMinutes = (prefs[Keys.DEPARTURE_REMINDER_MINUTES] ?: remDefaults.departureMinutes).coerceIn(0, 1439),
            activeWeekdays = reminderWeekdays,
            sound = reminderSound,
            volume = (prefs[Keys.REMINDER_VOLUME] ?: remDefaults.volume).coerceIn(0f, 1f)
        )

        val prayerDefaults = defaults.prayer
        val prayerMethod = prefs[Keys.PRAYER_METHOD]
            ?.let { runCatching { PrayerCalculationMethod.valueOf(it) }.getOrNull() }
            ?: prayerDefaults.method
        val adhanSound = prefs[Keys.ADHAN_SOUND]
            ?.let { runCatching { AlertSoundOption.valueOf(it) }.getOrNull() }
            ?: prayerDefaults.sound
        val prayer = PrayerSettings(
            cityId = prefs[Keys.PRAYER_CITY_ID] ?: prayerDefaults.cityId,
            cityName = prefs[Keys.PRAYER_CITY_NAME] ?: prayerDefaults.cityName,
            latitude = prefs[Keys.PRAYER_LATITUDE] ?: prayerDefaults.latitude,
            longitude = prefs[Keys.PRAYER_LONGITUDE] ?: prayerDefaults.longitude,
            method = prayerMethod,
            adhanMasterEnabled = prefs[Keys.ADHAN_MASTER_ENABLED] ?: prayerDefaults.adhanMasterEnabled,
            fajrEnabled = prefs[Keys.ADHAN_FAJR_ENABLED] ?: prayerDefaults.fajrEnabled,
            sunriseEnabled = prefs[Keys.ADHAN_SUNRISE_ENABLED] ?: prayerDefaults.sunriseEnabled,
            dhuhrEnabled = prefs[Keys.ADHAN_DHUHR_ENABLED] ?: prayerDefaults.dhuhrEnabled,
            sunsetEnabled = prefs[Keys.ADHAN_SUNSET_ENABLED] ?: prayerDefaults.sunsetEnabled,
            maghribEnabled = prefs[Keys.ADHAN_MAGHRIB_ENABLED] ?: prayerDefaults.maghribEnabled,
            sound = adhanSound,
            volume = (prefs[Keys.ADHAN_VOLUME] ?: prayerDefaults.volume).coerceIn(0f, 1f)
        )

        return WorkSettings(
            dailyRequiredMinutes = prefs[Keys.DAILY_REQUIRED_MINUTES] ?: defaults.dailyRequiredMinutes,
            workingDays = workingDays,
            weekendDays = weekendDays,
            useCustomSchedule = prefs[Keys.USE_CUSTOM_SCHEDULE] ?: defaults.useCustomSchedule,
            customScheduleMinutes = customSchedule,
            overtimeRule = overtimeRule,
            overtimeThresholdMinutes = prefs[Keys.OVERTIME_THRESHOLD_MINUTES] ?: defaults.overtimeThresholdMinutes,
            countHolidayWorkAsOvertime = prefs[Keys.COUNT_HOLIDAY_AS_OVERTIME] ?: defaults.countHolidayWorkAsOvertime,
            annualLeaveQuotaDays = prefs[Keys.ANNUAL_LEAVE_QUOTA_DAYS] ?: defaults.annualLeaveQuotaDays,
            dateFormat = dateFormat,
            isDemoModeEnabled = prefs[Keys.DEMO_MODE_ENABLED] ?: defaults.isDemoModeEnabled,
            themeMode = themeMode,
            visualTheme = visualTheme,
            fontOption = fontOption,
            hasSeenIntro = prefs[Keys.HAS_SEEN_INTRO] ?: defaults.hasSeenIntro,
            isProUnlocked = prefs[Keys.PRO_UNLOCKED] ?: defaults.isProUnlocked,
            proStoreChannelId = prefs[Keys.PRO_STORE_CHANNEL] ?: defaults.proStoreChannelId,
            proProductId = prefs[Keys.PRO_PRODUCT_ID] ?: defaults.proProductId,
            proOrderId = prefs[Keys.PRO_ORDER_ID] ?: defaults.proOrderId,
            proVerifiedAtMillis = prefs[Keys.PRO_VERIFIED_AT] ?: defaults.proVerifiedAtMillis,
            audio = audio,
            reminders = reminders,
            prayer = prayer
        )
    }

    private fun writeToPreferences(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        settings: WorkSettings
    ) {
        // Existing keys
        prefs[Keys.DAILY_REQUIRED_MINUTES] = settings.dailyRequiredMinutes.coerceIn(60, 960)
        prefs[Keys.WORKING_DAYS] = settings.workingDays.sorted().joinToString(",")
        prefs[Keys.WEEKEND_DAYS] = settings.weekendDays.sorted().joinToString(",")
        prefs[Keys.USE_CUSTOM_SCHEDULE] = settings.useCustomSchedule
        prefs[Keys.CUSTOM_SCHEDULE] = settings.customScheduleMinutes.entries
            .sortedBy { it.key }
            .joinToString(";") { "${it.key}:${it.value}" }
        prefs[Keys.OVERTIME_RULE] = settings.overtimeRule.name
        prefs[Keys.OVERTIME_THRESHOLD_MINUTES] = settings.overtimeThresholdMinutes.coerceIn(0, 240)
        prefs[Keys.COUNT_HOLIDAY_AS_OVERTIME] = settings.countHolidayWorkAsOvertime
        prefs[Keys.ANNUAL_LEAVE_QUOTA_DAYS] = settings.annualLeaveQuotaDays.coerceIn(0, 120)
        prefs[Keys.JALALI_DATE_FORMAT] = settings.dateFormat.name
        prefs[Keys.DEMO_MODE_ENABLED] = settings.isDemoModeEnabled

        // New keys
        prefs[Keys.THEME_MODE] = settings.themeMode.name
        prefs[Keys.VISUAL_THEME] = settings.visualTheme.name
        prefs[Keys.FONT_OPTION] = settings.fontOption.name
        prefs[Keys.HAS_SEEN_INTRO] = settings.hasSeenIntro
        prefs[Keys.PRO_UNLOCKED] = settings.isProUnlocked
        prefs[Keys.PRO_STORE_CHANNEL] = settings.proStoreChannelId
        prefs[Keys.PRO_PRODUCT_ID] = settings.proProductId
        prefs[Keys.PRO_ORDER_ID] = settings.proOrderId
        prefs[Keys.PRO_VERIFIED_AT] = settings.proVerifiedAtMillis

        prefs[Keys.AMBIENT_ENABLED] = settings.audio.ambientEnabled
        prefs[Keys.AMBIENT_VOLUME] = settings.audio.ambientVolume.coerceIn(0f, 1f)
        prefs[Keys.SFX_ENABLED] = settings.audio.sfxEnabled
        prefs[Keys.SFX_CLICK_ENABLED] = settings.audio.clickSfxEnabled
        prefs[Keys.SFX_SUCCESS_ENABLED] = settings.audio.successSfxEnabled
        prefs[Keys.SFX_WARNING_ENABLED] = settings.audio.warningSfxEnabled
        prefs[Keys.SFX_VOLUME] = settings.audio.sfxVolume.coerceIn(0f, 1f)

        prefs[Keys.REMINDERS_MASTER_ENABLED] = settings.reminders.masterEnabled
        prefs[Keys.ARRIVAL_REMINDER_ENABLED] = settings.reminders.arrivalEnabled
        prefs[Keys.ARRIVAL_REMINDER_MINUTES] = settings.reminders.arrivalMinutes.coerceIn(0, 1439)
        prefs[Keys.DEPARTURE_REMINDER_ENABLED] = settings.reminders.departureEnabled
        prefs[Keys.DEPARTURE_REMINDER_MINUTES] = settings.reminders.departureMinutes.coerceIn(0, 1439)
        prefs[Keys.REMINDER_WEEKDAYS] = settings.reminders.activeWeekdays.sorted().joinToString(",")
        prefs[Keys.REMINDER_SOUND] = settings.reminders.sound.name
        prefs[Keys.REMINDER_VOLUME] = settings.reminders.volume.coerceIn(0f, 1f)

        prefs[Keys.PRAYER_CITY_ID] = settings.prayer.cityId
        prefs[Keys.PRAYER_CITY_NAME] = settings.prayer.cityName
        prefs[Keys.PRAYER_LATITUDE] = settings.prayer.latitude
        prefs[Keys.PRAYER_LONGITUDE] = settings.prayer.longitude
        prefs[Keys.PRAYER_METHOD] = settings.prayer.method.name
        prefs[Keys.ADHAN_MASTER_ENABLED] = settings.prayer.adhanMasterEnabled
        prefs[Keys.ADHAN_FAJR_ENABLED] = settings.prayer.fajrEnabled
        prefs[Keys.ADHAN_SUNRISE_ENABLED] = settings.prayer.sunriseEnabled
        prefs[Keys.ADHAN_DHUHR_ENABLED] = settings.prayer.dhuhrEnabled
        prefs[Keys.ADHAN_SUNSET_ENABLED] = settings.prayer.sunsetEnabled
        prefs[Keys.ADHAN_MAGHRIB_ENABLED] = settings.prayer.maghribEnabled
        prefs[Keys.ADHAN_SOUND] = settings.prayer.sound.name
        prefs[Keys.ADHAN_VOLUME] = settings.prayer.volume.coerceIn(0f, 1f)
    }
}
