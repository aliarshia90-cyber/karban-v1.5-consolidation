package com.example.domain.model

import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat

enum class ThemeMode(val titleFa: String) {
    SYSTEM("خودکار سیستم"),
    LIGHT("روشن"),
    DARK("تیره")
}

enum class AppVisualTheme(
    val titleFa: String,
    val subtitleFa: String
) {
    MODERN_STUDIO(
        titleFa = "استودیو مدرن",
        subtitleFa = "طراحی مینیمال با کارت‌های شفاف، اولویت‌بندی هوشمند و چیدمان آزاد"
    ),
    CLASSIC_NAVY(
        titleFa = "کلاسیک کاربان",
        subtitleFa = "چیدمان اصیل سرمه‌ای‌فیروزه‌ای با کارت اصلی برجسته و شبکه منظم"
    ),
    WARM_PAPER(
        titleFa = "کاغذی و آرام",
        subtitleFa = "چیدمان دستورکاری با پس‌زمینه گرم و تمرکز مستقیم بر ثبت‌های روزانه"
    ),
    COMPACT_FOCUS(
        titleFa = "تمرکز فشرده",
        subtitleFa = "نمایش یک‌جا و متراکم آمار ماهانه به همراه خط زمانی ترددها"
    )
}

enum class AppFontOption(
    val titleFa: String,
    val subtitleFa: String
) {
    IBM_PLEX(
        titleFa = "آی‌بی‌ام پلکس",
        subtitleFa = "فونت مدرن و متعادل (پیش‌فرض)"
    ),
    VAZIRMATN(
        titleFa = "وزیرمتن",
        subtitleFa = "فونت استاندارد و آشنای فارسی"
    ),
    READEX_PRO(
        titleFa = "ریدکس پرو",
        subtitleFa = "فونت هندسی خوانا و امروزی"
    ),
    RUBIK(
        titleFa = "روبیک",
        subtitleFa = "فونت نرم و متراکم با خوانایی بالا"
    ),
    SYSTEM_DEFAULT(
        titleFa = "فونت پیش‌فرض سیستم",
        subtitleFa = "استفاده از فونت پیش‌فرض دستگاه"
    )
}

enum class AlertSoundOption(val titleFa: String) {
    SOFT_CHIME("آوای ملایم"),
    ADHAN_CHIME("ندای آرام معنوی"),
    SYSTEM_DEFAULT("صدای اعلان سیستم"),
    SILENT("بی‌صدا")
}

enum class PrayerCalculationMethod(
    val titleFa: String,
    val descriptionFa: String,
    val fajrAngle: Double,
    val maghribAngle: Double? // null means sunset (0.833 deg)
) {
    TEHRAN(
        titleFa = "مؤسسه ژئوفیزیک دانشگاه تهران",
        descriptionFa = "روش رسمی رایج در ایران (زاویه فجر ۱۷٫۷° و مغرب ۴٫۵°)",
        fajrAngle = 17.7,
        maghribAngle = 4.5
    ),
    QOM_JAFARI(
        titleFa = "مرکز تحقیقات لوا (قم)",
        descriptionFa = "روش فقه جعفری (زاویه فجر ۱۶° و مغرب ۴°)",
        fajrAngle = 16.0,
        maghribAngle = 4.0
    ),
    MWL(
        titleFa = "اتحادیه جهانی اسلام (MWL)",
        descriptionFa = "زاویه فجر ۱۸° و مغرب هم‌زمان با غروب آفتاب",
        fajrAngle = 18.0,
        maghribAngle = null
    ),
    ISNA(
        titleFa = "انجمن اسلامی آمریکای شمالی (ISNA)",
        descriptionFa = "زاویه فجر ۱۵° و مغرب هم‌زمان با غروب آفتاب",
        fajrAngle = 15.0,
        maghribAngle = null
    )
}

enum class PrayerKey(val titleFa: String, val notificationId: Int, val requestCode: Int) {
    FAJR("اذان صبح", 2001, 2001),
    SUNRISE("طلوع آفتاب", 2002, 2002),
    DHUHR("اذان ظهر", 2003, 2003),
    SUNSET("غروب آفتاب", 2004, 2004),
    MAGHRIB("اذان مغرب", 2005, 2005)
}

data class PrayerCity(
    val id: String,
    val nameFa: String,
    val provinceFa: String,
    val latitude: Double,
    val longitude: Double
) {
    val fullNameFa: String
        get() = if (provinceFa.isBlank()) nameFa else "$nameFa، $provinceFa"
}

data class DailyPrayerTimes(
    val dateKey: String,
    val cityId: String,
    val cityName: String,
    val method: PrayerCalculationMethod,
    val fajrMinutes: Int,
    val sunriseMinutes: Int,
    val dhuhrMinutes: Int,
    val sunsetMinutes: Int,
    val maghribMinutes: Int,
    val isFromCache: Boolean = false
) {
    fun minutesFor(key: PrayerKey): Int = when (key) {
        PrayerKey.FAJR -> fajrMinutes
        PrayerKey.SUNRISE -> sunriseMinutes
        PrayerKey.DHUHR -> dhuhrMinutes
        PrayerKey.SUNSET -> sunsetMinutes
        PrayerKey.MAGHRIB -> maghribMinutes
    }
}

enum class RecordType(
    val titleFa: String,
    val shortLabelFa: String,
    val countsAsWorkHours: Boolean,
    val countsAsAbsenceDay: Boolean,
    val isLeaveType: Boolean
) {
    WORK(
        titleFa = "حضور کاری",
        shortLabelFa = "حضور",
        countsAsWorkHours = true,
        countsAsAbsenceDay = false,
        isLeaveType = false
    ),
    ANNUAL_LEAVE(
        titleFa = "مرخصی استحقاقی",
        shortLabelFa = "استحقاقی",
        countsAsWorkHours = false,
        countsAsAbsenceDay = false,
        isLeaveType = true
    ),
    MEDICAL_LEAVE(
        titleFa = "مرخصی استعلاجی",
        shortLabelFa = "استعلاجی",
        countsAsWorkHours = false,
        countsAsAbsenceDay = false,
        isLeaveType = true
    ),
    HOURLY_LEAVE(
        titleFa = "مرخصی ساعتی",
        shortLabelFa = "ساعتی",
        countsAsWorkHours = false,
        countsAsAbsenceDay = false,
        isLeaveType = true
    ),
    AUTHORIZED_ABSENCE(
        titleFa = "غیبت موجه",
        shortLabelFa = "غیبت موجه",
        countsAsWorkHours = false,
        countsAsAbsenceDay = true,
        isLeaveType = false
    ),
    UNAUTHORIZED_ABSENCE(
        titleFa = "غیبت غیرموجه",
        shortLabelFa = "غیبت غیرموجه",
        countsAsWorkHours = false,
        countsAsAbsenceDay = true,
        isLeaveType = false
    ),
    BUSINESS_TRIP(
        titleFa = "ماموریت کاری",
        shortLabelFa = "ماموریت",
        countsAsWorkHours = false,
        countsAsAbsenceDay = false,
        isLeaveType = false
    )
}

enum class OvertimeRule(val titleFa: String, val descriptionFa: String) {
    STANDARD_EXCESS(
        titleFa = "مازاد بر ساعت موظف",
        descriptionFa = "هر مقدار کارکرد بیشتر از ساعت موظف روزانه به عنوان اضافه‌کاری محاسبه می‌شود."
    ),
    THRESHOLD_EXCESS(
        titleFa = "با آستانه حداقل اضافه‌کاری",
        descriptionFa = "اضافه‌کاری تنها در صورتی ثبت می‌شود که مازاد کارکرد حداقل به آستانه تعیین‌شده برسد."
    ),
    MANUAL_ONLY(
        titleFa = "محاسبه نشدن خودکار اضافه‌کاری",
        descriptionFa = "اضافه‌کاری به صورت خودکار ۰ در نظر گرفته می‌شود و فقط در اصلاح دستی ثبت می‌گردد."
    )
}

data class AudioSettings(
    val ambientEnabled: Boolean = false,
    val ambientVolume: Float = 0.35f,
    val sfxEnabled: Boolean = true,
    val clickSfxEnabled: Boolean = true,
    val successSfxEnabled: Boolean = true,
    val warningSfxEnabled: Boolean = true,
    val sfxVolume: Float = 0.7f
)

data class ReminderSettings(
    val masterEnabled: Boolean = false,
    val arrivalEnabled: Boolean = false,
    val arrivalMinutes: Int = 8 * 60,
    val departureEnabled: Boolean = false,
    val departureMinutes: Int = 17 * 60,
    val activeWeekdays: Set<Int> = setOf(0, 1, 2, 3, 4),
    val sound: AlertSoundOption = AlertSoundOption.SOFT_CHIME,
    val volume: Float = 0.8f
)

data class PrayerSettings(
    val cityId: String = "amol",
    val cityName: String = "آمل، مازندران",
    val latitude: Double = 36.4696,
    val longitude: Double = 52.3507,
    val method: PrayerCalculationMethod = PrayerCalculationMethod.TEHRAN,
    val adhanMasterEnabled: Boolean = false,
    val fajrEnabled: Boolean = true,
    val sunriseEnabled: Boolean = false,
    val dhuhrEnabled: Boolean = true,
    val sunsetEnabled: Boolean = false,
    val maghribEnabled: Boolean = true,
    val sound: AlertSoundOption = AlertSoundOption.ADHAN_CHIME,
    val volume: Float = 0.85f
) {
    fun isPrayerEnabled(key: PrayerKey): Boolean = when (key) {
        PrayerKey.FAJR -> fajrEnabled
        PrayerKey.SUNRISE -> sunriseEnabled
        PrayerKey.DHUHR -> dhuhrEnabled
        PrayerKey.SUNSET -> sunsetEnabled
        PrayerKey.MAGHRIB -> maghribEnabled
    }
}

data class WorkSettings(
    val dailyRequiredMinutes: Int = 480,
    val workingDays: Set<Int> = setOf(0, 1, 2, 3, 4), // شنبه تا چهارشنبه
    val weekendDays: Set<Int> = setOf(5, 6), // پنج‌شنبه و جمعه
    val useCustomSchedule: Boolean = false,
    val customScheduleMinutes: Map<Int, Int> = mapOf(
        0 to 480,
        1 to 480,
        2 to 480,
        3 to 480,
        4 to 480,
        5 to 240,
        6 to 0
    ),
    val overtimeRule: OvertimeRule = OvertimeRule.STANDARD_EXCESS,
    val overtimeThresholdMinutes: Int = 15,
    val countHolidayWorkAsOvertime: Boolean = true,
    val annualLeaveQuotaDays: Int = 26,
    val dateFormat: JalaliDateFormat = JalaliDateFormat.WEEKDAY_FULL,
    val isDemoModeEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val visualTheme: AppVisualTheme = AppVisualTheme.MODERN_STUDIO,
    val fontOption: AppFontOption = AppFontOption.IBM_PLEX,
    val hasSeenIntro: Boolean = false,
    val isProUnlocked: Boolean = false,
    val proStoreChannelId: String = "",
    val proProductId: String = "",
    val proOrderId: String = "",
    val proVerifiedAtMillis: Long = 0L,
    val audio: AudioSettings = AudioSettings(),
    val reminders: ReminderSettings = ReminderSettings(),
    val prayer: PrayerSettings = PrayerSettings()
) {
    fun requiredMinutesForDay(date: JalaliDate, isOfficialOrCustomHoliday: Boolean): Int {
        if (isOfficialOrCustomHoliday) return 0
        val dow = date.persianDayOfWeek()
        if (weekendDays.contains(dow) || !workingDays.contains(dow)) return 0
        return if (useCustomSchedule) {
            (customScheduleMinutes[dow] ?: dailyRequiredMinutes).coerceAtLeast(0)
        } else {
            dailyRequiredMinutes.coerceAtLeast(0)
        }
    }

    fun isNonWorkingDay(date: JalaliDate, isOfficialOrCustomHoliday: Boolean): Boolean {
        val dow = date.persianDayOfWeek()
        return isOfficialOrCustomHoliday || weekendDays.contains(dow) || !workingDays.contains(dow)
    }
}

data class AttendanceRecord(
    val id: Long = 0L,
    val date: JalaliDate,
    val recordType: RecordType,
    val arrivalMinutes: Int? = null,
    val departureMinutes: Int? = null,
    val breakMinutes: Int = 0,
    val isOvernight: Boolean = false,
    val leaveMinutes: Int = 0,
    val netMinutes: Int = 0,
    val overtimeMinutes: Int = 0,
    val shortageMinutes: Int = 0,
    val isManualOverride: Boolean = false,
    val notes: String = "",
    val isDemoData: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class CustomHoliday(
    val dateKey: String,
    val title: String
)

data class MonthlyReportSummary(
    val year: Int,
    val month: Int,
    val totalWorkMinutes: Int,
    val totalOvertimeMinutes: Int,
    val totalShortageMinutes: Int,
    val attendanceDays: Int,
    val authorizedAbsenceDays: Int,
    val unauthorizedAbsenceDays: Int,
    val annualLeaveDays: Int,
    val medicalLeaveDays: Int,
    val hourlyLeaveMinutes: Int,
    val businessTripDays: Int,
    val records: List<AttendanceRecord>
) {
    val totalAbsenceDays: Int
        get() = authorizedAbsenceDays + unauthorizedAbsenceDays
}
