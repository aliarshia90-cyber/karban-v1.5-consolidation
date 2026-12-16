package com.example

import com.example.billing.StoreChannel
import com.example.data.export.BackupAndExportManager
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.IranianHolidaysCatalog
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.model.AppFontOption
import com.example.domain.model.AppVisualTheme
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.OvertimeRule
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.RecordType
import com.example.domain.model.ThemeMode
import com.example.domain.model.WorkSettings
import com.example.domain.prayer.PrayerTimesCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `jalali conversion matches known dates and leap years`() {
        val dec7 = JalaliDate.fromGregorian(2026, 12, 7)
        assertEquals(JalaliDate(1405, 9, 16), dec7)
        assertEquals(2, dec7.persianDayOfWeek())
        assertEquals("دوشنبه", dec7.weekdayName())
        assertEquals(Triple(2026, 12, 7), dec7.toGregorianTriple())

        assertTrue(JalaliDate.isLeapYear(1403))
        assertEquals(30, JalaliDate.daysInMonth(1403, 12))
        val esfand30 = JalaliDate(1403, 12, 30)
        assertEquals(Triple(2025, 3, 20), esfand30.toGregorianTriple())
        assertEquals(esfand30, JalaliDate.fromGregorian(2025, 3, 20))
    }

    @Test
    fun `iranian holidays catalog detects fixed holidays, occasions, and fridays`() {
        val nowruz = IranianHolidaysCatalog.evaluateDay(JalaliDate(1405, 1, 1), null)
        assertTrue(nowruz.isOfficialHoliday)
        assertTrue(nowruz.occasions.any { it.title.contains("نوروز") })

        val studentDay = IranianHolidaysCatalog.evaluateDay(JalaliDate(1405, 9, 16), null)
        assertFalse(studentDay.isOfficialHoliday)
        assertTrue(studentDay.occasions.any { it.title.contains("دانشجو") })

        val friday = IranianHolidaysCatalog.evaluateDay(JalaliDate(1405, 9, 20), null)
        assertTrue(friday.isFriday)
    }

    @Test
    fun `prayer times for Amol follow accurate chronological order`() {
        val times = PrayerTimesCalculator.calculateForDate(
            date = JalaliDate(1405, 9, 16),
            cityId = "amol",
            cityName = "آمل، مازندران",
            latitude = 36.4696,
            longitude = 52.3507,
            method = PrayerCalculationMethod.TEHRAN
        )
        assertTrue(times.fajrMinutes in 250..360)
        assertTrue(times.fajrMinutes < times.sunriseMinutes)
        assertTrue(times.sunriseMinutes < times.dhuhrMinutes)
        assertTrue(times.dhuhrMinutes < times.sunsetMinutes)
        assertTrue(times.sunsetMinutes < times.maghribMinutes)
    }

    @Test
    fun `work calculator handles standard, overnight, shortage, and invalid entries`() {
        val settings = WorkSettings(dailyRequiredMinutes = 480)
        val monday = JalaliDate(1405, 9, 16)

        val standard = WorkCalculator.calculateWorkMetrics(
            date = monday,
            arrivalMinutes = 8 * 60,
            departureMinutes = 17 * 60,
            breakMinutes = 30,
            isOvernight = false,
            isCustomHoliday = false,
            settings = settings
        )
        assertTrue(standard.isValid)
        assertEquals(510, standard.netMinutes)
        assertEquals(30, standard.overtimeMinutes)
        assertEquals(0, standard.shortageMinutes)

        val overnight = WorkCalculator.calculateWorkMetrics(
            date = monday,
            arrivalMinutes = 22 * 60,
            departureMinutes = 6 * 60 + 30,
            breakMinutes = 30,
            isOvernight = true,
            isCustomHoliday = false,
            settings = settings
        )
        assertTrue(overnight.isValid)
        assertEquals(480, overnight.netMinutes)
        assertEquals(0, overnight.overtimeMinutes)
        assertEquals(0, overnight.shortageMinutes)

        val invalidOrder = WorkCalculator.calculateWorkMetrics(
            date = monday,
            arrivalMinutes = 17 * 60,
            departureMinutes = 8 * 60,
            breakMinutes = 0,
            isOvernight = false,
            isCustomHoliday = false,
            settings = settings
        )
        assertFalse(invalidOrder.isValid)

        val invalidBreak = WorkCalculator.calculateWorkMetrics(
            date = monday,
            arrivalMinutes = 8 * 60,
            departureMinutes = 10 * 60,
            breakMinutes = 120,
            isOvernight = false,
            isCustomHoliday = false,
            settings = settings
        )
        assertFalse(invalidBreak.isValid)
    }

    @Test
    fun `overtime threshold and holiday rules work properly`() {
        val settings = WorkSettings(
            dailyRequiredMinutes = 480,
            overtimeRule = OvertimeRule.THRESHOLD_EXCESS,
            overtimeThresholdMinutes = 30,
            countHolidayWorkAsOvertime = true
        )
        val monday = JalaliDate(1405, 9, 16)
        val friday = JalaliDate(1405, 9, 20)

        val belowThreshold = WorkCalculator.calculateWorkMetrics(
            date = monday,
            arrivalMinutes = 8 * 60,
            departureMinutes = 16 * 60 + 15,
            breakMinutes = 0,
            isOvernight = false,
            isCustomHoliday = false,
            settings = settings
        )
        assertEquals(495, belowThreshold.netMinutes)
        assertEquals(0, belowThreshold.overtimeMinutes)

        val holidayWork = WorkCalculator.calculateWorkMetrics(
            date = friday,
            arrivalMinutes = 9 * 60,
            departureMinutes = 13 * 60,
            breakMinutes = 0,
            isOvernight = false,
            isCustomHoliday = false,
            settings = settings
        )
        assertEquals(240, holidayWork.netMinutes)
        assertEquals(240, holidayWork.overtimeMinutes)
        assertEquals(0, holidayWork.shortageMinutes)
    }

    @Test
    fun `monthly summary excludes leave and absence from working hours`() {
        val records = listOf(
            AttendanceRecord(
                id = 1,
                date = JalaliDate(1405, 9, 16),
                recordType = RecordType.WORK,
                arrivalMinutes = 480,
                departureMinutes = 990,
                netMinutes = 480
            ),
            AttendanceRecord(
                id = 2,
                date = JalaliDate(1405, 9, 17),
                recordType = RecordType.ANNUAL_LEAVE,
                netMinutes = 999
            ),
            AttendanceRecord(
                id = 3,
                date = JalaliDate(1405, 9, 18),
                recordType = RecordType.UNAUTHORIZED_ABSENCE
            ),
            AttendanceRecord(
                id = 4,
                date = JalaliDate(1405, 9, 19),
                recordType = RecordType.HOURLY_LEAVE,
                leaveMinutes = 90
            )
        )

        val summary = WorkCalculator.summarizeMonth(1405, 9, records)
        assertEquals(480, summary.totalWorkMinutes)
        assertEquals(1, summary.attendanceDays)
        assertEquals(1, summary.annualLeaveDays)
        assertEquals(1, summary.unauthorizedAbsenceDays)
        assertEquals(90, summary.hourlyLeaveMinutes)
    }

    @Test
    fun `csv export includes utf8 bom and record notes`() {
        val records = listOf(
            AttendanceRecord(
                id = 10,
                date = JalaliDate(1405, 9, 16),
                recordType = RecordType.WORK,
                arrivalMinutes = 480,
                departureMinutes = 1020,
                breakMinutes = 30,
                netMinutes = 510,
                overtimeMinutes = 30,
                notes = "گزارش تست"
            )
        )
        val summary = WorkCalculator.summarizeMonth(1405, 9, records)
        val csv = BackupAndExportManager.exportMonthlyReportCsv(summary, JalaliDateFormat.NUMERIC_SLASH)
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("گزارش تست"))
    }

    @Test
    fun `default theme is modern studio and default font is ibm plex with vazirmatn preserved`() {
        val defaults = WorkSettings()
        assertEquals(AppVisualTheme.MODERN_STUDIO, defaults.visualTheme)
        assertEquals(AppFontOption.IBM_PLEX, defaults.fontOption)
        assertTrue(AppFontOption.entries.contains(AppFontOption.VAZIRMATN))
        assertEquals(4, AppVisualTheme.entries.size)
        assertEquals(5, AppFontOption.entries.size)

        val updated = defaults.copy(fontOption = AppFontOption.VAZIRMATN)
            .copy(visualTheme = AppVisualTheme.COMPACT_FOCUS, themeMode = ThemeMode.DARK)
        assertEquals(AppVisualTheme.COMPACT_FOCUS, updated.visualTheme)
        assertEquals(AppFontOption.VAZIRMATN, updated.fontOption)
    }

    @Test
    fun `store channel parsing and custom theme settings helpers work cleanly`() {
        assertEquals(StoreChannel.MYKET, StoreChannel.fromId("myket"))
        assertEquals(StoreChannel.MYKET, StoreChannel.fromId("MYKET"))
        assertEquals(StoreChannel.MYKET, StoreChannel.fromId(null))
        assertEquals(StoreChannel.BAZAAR, StoreChannel.fromId("bazaar"))
        assertEquals(StoreChannel.BAZAAR, StoreChannel.fromId("BAZAAR"))

        val settings = WorkSettings(
            dailyRequiredMinutes = 450,
            visualTheme = AppVisualTheme.WARM_PAPER,
            fontOption = AppFontOption.READEX_PRO,
            isProUnlocked = true,
            proStoreChannelId = "myket",
            proProductId = "pro_lifetime"
        )
        assertEquals(450, settings.dailyRequiredMinutes)
        assertEquals(AppVisualTheme.WARM_PAPER, settings.visualTheme)
        assertEquals(AppFontOption.READEX_PRO, settings.fontOption)
        assertTrue(settings.isProUnlocked)
    }
}
