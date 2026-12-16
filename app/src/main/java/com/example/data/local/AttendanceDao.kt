package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance_records ORDER BY jalali_year DESC, jalali_month DESC, jalali_day DESC, id DESC")
    fun observeAllRecords(): Flow<List<AttendanceRecordEntity>>

    @Query(
        "SELECT * FROM attendance_records WHERE jalali_year = :year AND jalali_month = :month ORDER BY jalali_day ASC, id ASC"
    )
    fun observeMonthRecords(year: Int, month: Int): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM attendance_records WHERE jalali_year = :year ORDER BY jalali_month ASC, jalali_day ASC")
    fun observeYearRecords(year: Int): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM attendance_records WHERE jalali_date_key = :dateKey ORDER BY id ASC")
    fun observeRecordsByDate(dateKey: String): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM attendance_records WHERE id = :id LIMIT 1")
    suspend fun getRecordById(id: Long): AttendanceRecordEntity?

    @Query("SELECT * FROM attendance_records ORDER BY jalali_year ASC, jalali_month ASC, jalali_day ASC, id ASC")
    suspend fun getAllRecordsSnapshot(): List<AttendanceRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: AttendanceRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllRecords(records: List<AttendanceRecordEntity>)

    @Update
    suspend fun updateRecord(record: AttendanceRecordEntity)

    @Query("DELETE FROM attendance_records WHERE id = :id")
    suspend fun deleteRecordById(id: Long)

    @Query("DELETE FROM attendance_records WHERE is_demo_data = 1")
    suspend fun deleteDemoRecords()

    @Query("DELETE FROM attendance_records")
    suspend fun deleteAllRecords()

    @Query("SELECT * FROM custom_holidays ORDER BY date_key ASC")
    fun observeCustomHolidays(): Flow<List<CustomHolidayEntity>>

    @Query("SELECT * FROM custom_holidays ORDER BY date_key ASC")
    suspend fun getAllHolidaysSnapshot(): List<CustomHolidayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHoliday(holiday: CustomHolidayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllHolidays(holidays: List<CustomHolidayEntity>)

    @Query("DELETE FROM custom_holidays WHERE date_key = :dateKey")
    suspend fun deleteHoliday(dateKey: String)

    @Query("DELETE FROM custom_holidays")
    suspend fun deleteAllHolidays()

    @Query("SELECT * FROM prayer_times_cache WHERE cache_key = :cacheKey LIMIT 1")
    suspend fun getCachedPrayerTimes(cacheKey: String): PrayerTimesCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrayerTimes(entity: PrayerTimesCacheEntity)

    @Transaction
    suspend fun replaceAllData(
        records: List<AttendanceRecordEntity>,
        holidays: List<CustomHolidayEntity>
    ) {
        deleteAllRecords()
        deleteAllHolidays()
        if (records.isNotEmpty()) insertAllRecords(records)
        if (holidays.isNotEmpty()) insertAllHolidays(holidays)
    }
}
