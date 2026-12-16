package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.AlertSoundOption

object NotificationHelper {

    const val CHANNEL_REMINDERS = "karban_attendance_reminders"
    const val CHANNEL_PRAYERS = "karban_prayer_adhan"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "یادآورهای حضور و غیاب",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "یادآوری ثبت ساعت ورود و خروج کاری"
                setSound(null, null) // Sound handled with user-selected volume & sound option
                enableVibration(true)
            }

            val prayerChannel = NotificationChannel(
                CHANNEL_PRAYERS,
                "اعلان اوقات شرعی و اذان",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "یادآوری اوقات شرعی روزانه"
                setSound(null, null)
                enableVibration(true)
            }

            nm.createNotificationChannel(reminderChannel)
            nm.createNotificationChannel(prayerChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        soundOption: AlertSoundOption,
        volume: Float
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }

        playAlarmNotificationSound(context, soundOption, volume)
    }

    private fun playAlarmNotificationSound(
        context: Context,
        option: AlertSoundOption,
        volume: Float
    ) {
        val clamped = volume.coerceIn(0f, 1f)
        val scaled = clamped * clamped
        if (option == AlertSoundOption.SILENT || scaled <= 0.01f) return

        runCatching {
            val player = when (option) {
                AlertSoundOption.SOFT_CHIME -> MediaPlayer.create(context, R.raw.sfx_success)
                AlertSoundOption.ADHAN_CHIME -> MediaPlayer.create(context, R.raw.adhan_chime)
                AlertSoundOption.SYSTEM_DEFAULT -> {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    if (uri != null) {
                        MediaPlayer().apply {
                            setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                    .build()
                            )
                            setDataSource(context, uri)
                            prepare()
                        }
                    } else null
                }
                AlertSoundOption.SILENT -> null
            }
            player?.apply {
                setVolume(scaled, scaled)
                setOnCompletionListener { mp -> runCatching { mp.release() } }
                start()
            }
        }
    }
}
