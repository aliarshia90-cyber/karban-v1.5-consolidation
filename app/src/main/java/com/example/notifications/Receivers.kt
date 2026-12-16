package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.preferences.SettingsRepository
import com.example.domain.jalali.JalaliDate
import com.example.domain.model.PrayerKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AttendanceAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra(AlarmScheduler.EXTRA_REMINDER_KIND) ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = SettingsRepository(context.applicationContext).getSnapshot()
                val rem = settings.reminders
                val todayDow = JalaliDate.today().persianDayOfWeek()
                if (rem.masterEnabled && rem.activeWeekdays.contains(todayDow)) {
                    when (kind) {
                        AlarmScheduler.KIND_ARRIVAL -> if (rem.arrivalEnabled) {
                            NotificationHelper.showNotification(
                                context = context.applicationContext,
                                channelId = NotificationHelper.CHANNEL_REMINDERS,
                                notificationId = 1001,
                                title = "یادآور ثبت ورود — کاربان",
                                body = "زمان ثبت ساعت ورود کاری شما فرا رسیده است.",
                                soundOption = rem.sound,
                                volume = rem.volume
                            )
                        }
                        AlarmScheduler.KIND_DEPARTURE -> if (rem.departureEnabled) {
                            NotificationHelper.showNotification(
                                context = context.applicationContext,
                                channelId = NotificationHelper.CHANNEL_REMINDERS,
                                notificationId = 1002,
                                title = "یادآور ثبت خروج — کاربان",
                                body = "زمان ثبت ساعت خروج و پایان کار روزانه است.",
                                soundOption = rem.sound,
                                volume = rem.volume
                            )
                        }
                    }
                }
                AlarmScheduler.syncAttendanceReminders(context.applicationContext, rem)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val keyName = intent.getStringExtra(AlarmScheduler.EXTRA_PRAYER_KEY) ?: return
        val prayerKey = runCatching { PrayerKey.valueOf(keyName) }.getOrNull() ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = SettingsRepository(context.applicationContext).getSnapshot()
                val prayer = settings.prayer
                if (prayer.adhanMasterEnabled && prayer.isPrayerEnabled(prayerKey)) {
                    NotificationHelper.showNotification(
                        context = context.applicationContext,
                        channelId = NotificationHelper.CHANNEL_PRAYERS,
                        notificationId = prayerKey.notificationId,
                        title = "${prayerKey.titleFa} — ${prayer.cityName}",
                        body = "وقت ${prayerKey.titleFa} به افق ${prayer.cityName} فرا رسید.",
                        soundOption = prayer.sound,
                        volume = prayer.volume
                    )
                }
                AlarmScheduler.syncPrayerAlarms(context.applicationContext, prayer)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = SettingsRepository(context.applicationContext).getSnapshot()
                AlarmScheduler.syncAttendanceReminders(context.applicationContext, settings.reminders)
                AlarmScheduler.syncPrayerAlarms(context.applicationContext, settings.prayer)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
