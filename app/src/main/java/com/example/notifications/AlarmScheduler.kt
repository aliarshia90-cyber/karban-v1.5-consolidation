package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.domain.jalali.JalaliDate
import com.example.domain.model.PrayerKey
import com.example.domain.model.PrayerSettings
import com.example.domain.model.ReminderSettings
import com.example.domain.prayer.PrayerTimesCalculator
import java.util.Calendar
import java.util.TimeZone

object AlarmScheduler {

    const val EXTRA_REMINDER_KIND = "extra_reminder_kind"
    const val KIND_ARRIVAL = "arrival"
    const val KIND_DEPARTURE = "departure"
    const val EXTRA_PRAYER_KEY = "extra_prayer_key"

    private const val REQ_ARRIVAL = 1001
    private const val REQ_DEPARTURE = 1002

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun syncAttendanceReminders(context: Context, settings: ReminderSettings) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Always cancel first to avoid duplicate alarms
        cancelReminder(context, am, REQ_ARRIVAL, KIND_ARRIVAL)
        cancelReminder(context, am, REQ_DEPARTURE, KIND_DEPARTURE)

        if (!settings.masterEnabled || settings.activeWeekdays.isEmpty()) return

        if (settings.arrivalEnabled) {
            nextWeeklyOccurrenceMillis(
                minutesOfDay = settings.arrivalMinutes,
                activePersianWeekdays = settings.activeWeekdays
            )?.let { triggerMillis ->
                val pi = reminderPendingIntent(context, REQ_ARRIVAL, KIND_ARRIVAL)
                scheduleExactOrInexact(context, am, triggerMillis, pi)
            }
        }

        if (settings.departureEnabled) {
            nextWeeklyOccurrenceMillis(
                minutesOfDay = settings.departureMinutes,
                activePersianWeekdays = settings.activeWeekdays
            )?.let { triggerMillis ->
                val pi = reminderPendingIntent(context, REQ_DEPARTURE, KIND_DEPARTURE)
                scheduleExactOrInexact(context, am, triggerMillis, pi)
            }
        }
    }

    fun syncPrayerAlarms(context: Context, settings: PrayerSettings) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        PrayerKey.entries.forEach { key ->
            cancelPrayer(context, am, key)
        }

        if (!settings.adhanMasterEnabled) return

        val tehranTz = TimeZone.getTimeZone("Asia/Tehran")
        val nowMillis = System.currentTimeMillis()
        val today = JalaliDate.today(tehranTz)
        val tomorrow = today.plusDays(1)

        val todayTimes = PrayerTimesCalculator.calculateForDate(
            date = today,
            cityId = settings.cityId,
            cityName = settings.cityName,
            latitude = settings.latitude,
            longitude = settings.longitude,
            method = settings.method
        )
        val tomorrowTimes = PrayerTimesCalculator.calculateForDate(
            date = tomorrow,
            cityId = settings.cityId,
            cityName = settings.cityName,
            latitude = settings.latitude,
            longitude = settings.longitude,
            method = settings.method
        )

        PrayerKey.entries.forEach { key ->
            if (settings.isPrayerEnabled(key)) {
                val todayTrigger = jalaliAndMinutesToEpochMillis(today, todayTimes.minutesFor(key), tehranTz)
                val targetTrigger = if (todayTrigger > nowMillis + 10_000L) {
                    todayTrigger
                } else {
                    jalaliAndMinutesToEpochMillis(tomorrow, tomorrowTimes.minutesFor(key), tehranTz)
                }
                val pi = prayerPendingIntent(context, key)
                scheduleExactOrInexact(context, am, targetTrigger, pi)
            }
        }
    }

    private fun scheduleExactOrInexact(
        context: Context,
        am: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        if (canScheduleExactAlarms(context)) {
            runCatching {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }.onFailure {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun cancelReminder(context: Context, am: AlarmManager, reqCode: Int, kind: String) {
        val pi = reminderPendingIntent(context, reqCode, kind)
        am.cancel(pi)
    }

    private fun cancelPrayer(context: Context, am: AlarmManager, key: PrayerKey) {
        val pi = prayerPendingIntent(context, key)
        am.cancel(pi)
    }

    private fun reminderPendingIntent(context: Context, reqCode: Int, kind: String): PendingIntent {
        val intent = Intent(context, AttendanceAlarmReceiver::class.java).apply {
            action = "com.example.karban.REMINDER_$kind"
            putExtra(EXTRA_REMINDER_KIND, kind)
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun prayerPendingIntent(context: Context, key: PrayerKey): PendingIntent {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = "com.example.karban.PRAYER_${key.name}"
            putExtra(EXTRA_PRAYER_KEY, key.name)
        }
        return PendingIntent.getBroadcast(
            context,
            key.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun nextWeeklyOccurrenceMillis(
        minutesOfDay: Int,
        activePersianWeekdays: Set<Int>
    ): Long? {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        for (offset in 0..7) {
            val candidate = (cal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
                set(Calendar.HOUR_OF_DAY, minutesOfDay / 60)
                set(Calendar.MINUTE, minutesOfDay % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (candidate.timeInMillis <= now + 5_000L) continue
            val persianDow = calendarDayToPersianWeekday(candidate.get(Calendar.DAY_OF_WEEK))
            if (activePersianWeekdays.contains(persianDow)) {
                return candidate.timeInMillis
            }
        }
        return null
    }

    private fun jalaliAndMinutesToEpochMillis(
        date: JalaliDate,
        minutesOfDay: Int,
        tz: TimeZone
    ): Long {
        val (gy, gm, gd) = date.toGregorianTriple()
        return Calendar.getInstance(tz).apply {
            set(Calendar.YEAR, gy)
            set(Calendar.MONTH, gm - 1)
            set(Calendar.DAY_OF_MONTH, gd)
            set(Calendar.HOUR_OF_DAY, minutesOfDay / 60)
            set(Calendar.MINUTE, minutesOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun calendarDayToPersianWeekday(calendarDow: Int): Int = when (calendarDow) {
        Calendar.SATURDAY -> 0
        Calendar.SUNDAY -> 1
        Calendar.MONDAY -> 2
        Calendar.TUESDAY -> 3
        Calendar.WEDNESDAY -> 4
        Calendar.THURSDAY -> 5
        Calendar.FRIDAY -> 6
        else -> 0
    }
}
