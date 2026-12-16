package com.example.data.repository

import com.example.data.local.AttendanceDao
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.CustomHolidayEntity
import com.example.data.local.PrayerTimesCacheEntity
import com.example.data.preferences.SettingsRepository
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.JalaliDate
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CustomHoliday
import com.example.domain.model.DailyPrayerTimes
import com.example.domain.model.PrayerSettings
import com.example.domain.model.RecordType
import com.example.domain.model.WorkSettings
import com.example.domain.prayer.PrayerTimesCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AttendanceRepository(
    private val dao: AttendanceDao,
    private val settingsRepository: SettingsRepository
) {
    val settingsFlow: Flow<WorkSettings> = settingsRepository.settingsFlow

    fun observeAllRecords(): Flow<List<AttendanceRecord>> =
        dao.observeAllRecords().map { list -> list.map { it.toDomain() } }

    fun observeMonthRecords(year: Int, month: Int): Flow<List<AttendanceRecord>> =
        dao.observeMonthRecords(year, month).map { list -> list.map { it.toDomain() } }

    fun observeYearRecords(year: Int): Flow<List<AttendanceRecord>> =
        dao.observeYearRecords(year).map { list -> list.map { it.toDomain() } }

    fun observeRecordsByDate(dateKey: String): Flow<List<AttendanceRecord>> =
        dao.observeRecordsByDate(dateKey).map { list -> list.map { it.toDomain() } }

    fun observeCustomHolidays(): Flow<List<CustomHoliday>> =
        dao.observeCustomHolidays().map { list -> list.map { it.toDomain() } }

    suspend fun getOrCalculatePrayerTimes(
        date: JalaliDate,
        prayerSettings: PrayerSettings
    ): DailyPrayerTimes {
        val key = PrayerTimesCacheEntity.buildKey(date.key, prayerSettings.cityId, prayerSettings.method)
        dao.getCachedPrayerTimes(key)?.let { return it.toDomain() }
        val calculated = PrayerTimesCalculator.calculateForDate(
            date = date,
            cityId = prayerSettings.cityId,
            cityName = prayerSettings.cityName,
            latitude = prayerSettings.latitude,
            longitude = prayerSettings.longitude,
            method = prayerSettings.method
        )
        dao.upsertPrayerTimes(PrayerTimesCacheEntity.fromDomain(calculated))
        return calculated
    }

    suspend fun getRecordById(id: Long): AttendanceRecord? =
        dao.getRecordById(id)?.toDomain()

    suspend fun saveRecord(record: AttendanceRecord): Long {
        val now = System.currentTimeMillis()
        val entity = AttendanceRecordEntity.fromDomain(
            record.copy(
                createdAt = if (record.id == 0L) now else record.createdAt,
                updatedAt = now
            )
        )
        return dao.insertRecord(entity)
    }

    suspend fun deleteRecord(id: Long) {
        dao.deleteRecordById(id)
    }

    suspend fun setCustomHoliday(dateKey: String, title: String) {
        dao.upsertHoliday(CustomHolidayEntity(dateKey = dateKey, title = title.ifBlank { "تعطیل رسمی" }))
    }

    suspend fun removeCustomHoliday(dateKey: String) {
        dao.deleteHoliday(dateKey)
    }

    suspend fun updateSettings(transform: (WorkSettings) -> WorkSettings) {
        settingsRepository.updateSettings(transform)
    }

    suspend fun getAllRecordsSnapshot(): List<AttendanceRecord> =
        dao.getAllRecordsSnapshot().map { it.toDomain() }

    suspend fun getAllHolidaysSnapshot(): List<CustomHoliday> =
        dao.getAllHolidaysSnapshot().map { it.toDomain() }

    suspend fun getSettingsSnapshot(): WorkSettings =
        settingsRepository.getSnapshot()

    suspend fun restoreBackup(
        records: List<AttendanceRecord>,
        holidays: List<CustomHoliday>,
        settings: WorkSettings?
    ) {
        dao.replaceAllData(
            records = records.map { AttendanceRecordEntity.fromDomain(it.copy(id = 0L)) },
            holidays = holidays.map { CustomHolidayEntity(dateKey = it.dateKey, title = it.title) }
        )
        if (settings != null) {
            val current = settingsRepository.getSnapshot()
            settingsRepository.replaceSettings(
                settings.copy(
                    themeMode = current.themeMode,
                    visualTheme = current.visualTheme,
                    fontOption = current.fontOption,
                    hasSeenIntro = current.hasSeenIntro,
                    isProUnlocked = current.isProUnlocked,
                    proStoreChannelId = current.proStoreChannelId,
                    proProductId = current.proProductId,
                    proOrderId = current.proOrderId,
                    proVerifiedAtMillis = current.proVerifiedAtMillis,
                    audio = current.audio,
                    reminders = current.reminders,
                    prayer = current.prayer
                )
            )
        }
    }

    suspend fun deleteAllUserData() {
        dao.replaceAllData(emptyList(), emptyList())
        settingsRepository.updateSettings { it.copy(isDemoModeEnabled = false) }
    }

    suspend fun setDemoMode(enabled: Boolean, referenceToday: JalaliDate) {
        if (enabled) {
            dao.deleteDemoRecords()
            val settings = settingsRepository.getSnapshot()
            val sampleRecords = generateSampleMonthRecords(referenceToday, settings)
            dao.insertAllRecords(sampleRecords.map { AttendanceRecordEntity.fromDomain(it) })
            settingsRepository.updateSettings { it.copy(isDemoModeEnabled = true) }
        } else {
            dao.deleteDemoRecords()
            settingsRepository.updateSettings { it.copy(isDemoModeEnabled = false) }
        }
    }

    private fun generateSampleMonthRecords(
        today: JalaliDate,
        settings: WorkSettings
    ): List<AttendanceRecord> {
        val list = mutableListOf<AttendanceRecord>()
        val maxDay = today.day.coerceAtLeast(1)
        var workCount = 0

        for (d in 1..maxDay) {
            val date = JalaliDate(today.year, today.month, d)
            if (settings.isNonWorkingDay(date, isOfficialOrCustomHoliday = false)) continue
            workCount++
            when (workCount) {
                3 -> {
                    // Annual leave sample
                    list.add(
                        AttendanceRecord(
                            date = date,
                            recordType = RecordType.ANNUAL_LEAVE,
                            notes = "مرخصی روزانه (داده آزمایشی)",
                            isDemoData = true
                        )
                    )
                }
                5 -> {
                    // Short day + Hourly leave sample
                    val calc = WorkCalculator.calculateWorkMetrics(
                        date = date,
                        arrivalMinutes = 8 * 60 + 30,
                        departureMinutes = 15 * 60 + 0,
                        breakMinutes = 30,
                        isOvernight = false,
                        isCustomHoliday = false,
                        settings = settings
                    )
                    list.add(
                        AttendanceRecord(
                            date = date,
                            recordType = RecordType.WORK,
                            arrivalMinutes = 8 * 60 + 30,
                            departureMinutes = 15 * 60 + 0,
                            breakMinutes = 30,
                            netMinutes = calc.netMinutes,
                            overtimeMinutes = calc.overtimeMinutes,
                            shortageMinutes = calc.shortageMinutes,
                            notes = "خروج زودتر با مرخصی ساعتی",
                            isDemoData = true
                        )
                    )
                    list.add(
                        AttendanceRecord(
                            date = date,
                            recordType = RecordType.HOURLY_LEAVE,
                            leaveMinutes = 120,
                            notes = "۲ ساعت مرخصی امور شخصی",
                            isDemoData = true
                        )
                    )
                }
                7 -> {
                    // Business trip sample
                    list.add(
                        AttendanceRecord(
                            date = date,
                            recordType = RecordType.BUSINESS_TRIP,
                            notes = "ماموریت بازدید پروژه",
                            isDemoData = true
                        )
                    )
                }
                8 -> {
                    // Overnight shift sample
                    val calc = WorkCalculator.calculateWorkMetrics(
                        date = date,
                        arrivalMinutes = 20 * 60,
                        departureMinutes = 5 * 60 + 30,
                        breakMinutes = 45,
                        isOvernight = true,
                        isCustomHoliday = false,
                        settings = settings
                    )
                    list.add(
                        AttendanceRecord(
                            date = date,
                            recordType = RecordType.WORK,
                            arrivalMinutes = 20 * 60,
                            departureMinutes = 5 * 60 + 30,
                            breakMinutes = 45,
                            isOvernight = true,
                            netMinutes = calc.netMinutes,
                            overtimeMinutes = calc.overtimeMinutes,
                            shortageMinutes = calc.shortageMinutes,
                            notes = "شیفت شبانه نگهداری سیستم",
                            isDemoData = true
                        )
                    )
                }
                10 -> {
                    // Authorized absence sample
                    list.add(
                        AttendanceRecord(
                            date = date,
                            recordType = RecordType.AUTHORIZED_ABSENCE,
                            notes = "غیبت با هماهنگی قبلی",
                            isDemoData = true
                        )
                    )
                }
                else -> {
                    // Regular workday with slight overtime or exact
                    val departureMin = if (workCount % 2 == 0) 17 * 60 + 45 else 16 * 60 + 30
                    val calc = WorkCalculator.calculateWorkMetrics(
                        date = date,
                        arrivalMinutes = 8 * 60,
                        departureMinutes = departureMin,
                        breakMinutes = 30,
                        isOvernight = false,
                        isCustomHoliday = false,
                        settings = settings
                    )
                    list.add(
                        AttendanceRecord(
                            date = date,
                            recordType = RecordType.WORK,
                            arrivalMinutes = 8 * 60,
                            departureMinutes = departureMin,
                            breakMinutes = 30,
                            netMinutes = calc.netMinutes,
                            overtimeMinutes = calc.overtimeMinutes,
                            shortageMinutes = calc.shortageMinutes,
                            notes = if (workCount == 1) "روز عادی کاری" else "",
                            isDemoData = true
                        )
                    )
                }
            }
        }
        return list
    }
}
