package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.jalali.JalaliDate
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CustomHoliday
import com.example.domain.model.DailyPrayerTimes
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.RecordType

@Entity(
    tableName = "attendance_records",
    indices = [
        Index(value = ["jalali_year", "jalali_month"]),
        Index(value = ["jalali_date_key"])
    ]
)
data class AttendanceRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "jalali_year")
    val jalaliYear: Int,
    @ColumnInfo(name = "jalali_month")
    val jalaliMonth: Int,
    @ColumnInfo(name = "jalali_day")
    val jalaliDay: Int,
    @ColumnInfo(name = "jalali_date_key")
    val jalaliDateKey: String,
    @ColumnInfo(name = "record_type")
    val recordType: String,
    @ColumnInfo(name = "arrival_minutes")
    val arrivalMinutes: Int?,
    @ColumnInfo(name = "departure_minutes")
    val departureMinutes: Int?,
    @ColumnInfo(name = "break_minutes")
    val breakMinutes: Int,
    @ColumnInfo(name = "is_overnight")
    val isOvernight: Boolean,
    @ColumnInfo(name = "leave_minutes")
    val leaveMinutes: Int,
    @ColumnInfo(name = "net_minutes")
    val netMinutes: Int,
    @ColumnInfo(name = "overtime_minutes")
    val overtimeMinutes: Int,
    @ColumnInfo(name = "shortage_minutes")
    val shortageMinutes: Int,
    @ColumnInfo(name = "is_manual_override")
    val isManualOverride: Boolean,
    @ColumnInfo(name = "notes")
    val notes: String,
    @ColumnInfo(name = "is_demo_data")
    val isDemoData: Boolean,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
) {
    fun toDomain(): AttendanceRecord = AttendanceRecord(
        id = id,
        date = JalaliDate(jalaliYear, jalaliMonth, jalaliDay),
        recordType = runCatching { RecordType.valueOf(recordType) }.getOrDefault(RecordType.WORK),
        arrivalMinutes = arrivalMinutes,
        departureMinutes = departureMinutes,
        breakMinutes = breakMinutes,
        isOvernight = isOvernight,
        leaveMinutes = leaveMinutes,
        netMinutes = netMinutes,
        overtimeMinutes = overtimeMinutes,
        shortageMinutes = shortageMinutes,
        isManualOverride = isManualOverride,
        notes = notes,
        isDemoData = isDemoData,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(record: AttendanceRecord): AttendanceRecordEntity = AttendanceRecordEntity(
            id = record.id,
            jalaliYear = record.date.year,
            jalaliMonth = record.date.month,
            jalaliDay = record.date.day,
            jalaliDateKey = record.date.key,
            recordType = record.recordType.name,
            arrivalMinutes = record.arrivalMinutes,
            departureMinutes = record.departureMinutes,
            breakMinutes = record.breakMinutes,
            isOvernight = record.isOvernight,
            leaveMinutes = record.leaveMinutes,
            netMinutes = record.netMinutes,
            overtimeMinutes = record.overtimeMinutes,
            shortageMinutes = record.shortageMinutes,
            isManualOverride = record.isManualOverride,
            notes = record.notes,
            isDemoData = record.isDemoData,
            createdAt = record.createdAt,
            updatedAt = record.updatedAt
        )
    }
}

@Entity(tableName = "custom_holidays")
data class CustomHolidayEntity(
    @PrimaryKey
    @ColumnInfo(name = "date_key")
    val dateKey: String,
    @ColumnInfo(name = "title")
    val title: String
) {
    fun toDomain(): CustomHoliday = CustomHoliday(dateKey = dateKey, title = title)
}

@Entity(tableName = "prayer_times_cache")
data class PrayerTimesCacheEntity(
    @PrimaryKey
    @ColumnInfo(name = "cache_key")
    val cacheKey: String,
    @ColumnInfo(name = "date_key")
    val dateKey: String,
    @ColumnInfo(name = "city_id")
    val cityId: String,
    @ColumnInfo(name = "city_name")
    val cityName: String,
    @ColumnInfo(name = "method_name")
    val methodName: String,
    @ColumnInfo(name = "fajr_minutes")
    val fajrMinutes: Int,
    @ColumnInfo(name = "sunrise_minutes")
    val sunriseMinutes: Int,
    @ColumnInfo(name = "dhuhr_minutes")
    val dhuhrMinutes: Int,
    @ColumnInfo(name = "sunset_minutes")
    val sunsetMinutes: Int,
    @ColumnInfo(name = "maghrib_minutes")
    val maghribMinutes: Int,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
) {
    fun toDomain(): DailyPrayerTimes = DailyPrayerTimes(
        dateKey = dateKey,
        cityId = cityId,
        cityName = cityName,
        method = runCatching { PrayerCalculationMethod.valueOf(methodName) }
            .getOrDefault(PrayerCalculationMethod.TEHRAN),
        fajrMinutes = fajrMinutes,
        sunriseMinutes = sunriseMinutes,
        dhuhrMinutes = dhuhrMinutes,
        sunsetMinutes = sunsetMinutes,
        maghribMinutes = maghribMinutes,
        isFromCache = true
    )

    companion object {
        fun buildKey(dateKey: String, cityId: String, method: PrayerCalculationMethod): String =
            "${dateKey}_${cityId}_${method.name}"

        fun fromDomain(times: DailyPrayerTimes): PrayerTimesCacheEntity = PrayerTimesCacheEntity(
            cacheKey = buildKey(times.dateKey, times.cityId, times.method),
            dateKey = times.dateKey,
            cityId = times.cityId,
            cityName = times.cityName,
            methodName = times.method.name,
            fajrMinutes = times.fajrMinutes,
            sunriseMinutes = times.sunriseMinutes,
            dhuhrMinutes = times.dhuhrMinutes,
            sunsetMinutes = times.sunsetMinutes,
            maghribMinutes = times.maghribMinutes,
            updatedAt = System.currentTimeMillis()
        )
    }
}
