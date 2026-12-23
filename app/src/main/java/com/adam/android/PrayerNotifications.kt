package com.adam.android

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import org.json.JSONArray
import org.json.JSONObject

object PrayerNotifications {

    private const val PREFS = "adam"
    const val KEY_ENABLED = "prayer_notifications"
    const val KEY_ADHAN = "adhan_enabled"
    const val KEY_SOUND = "adhan_sound"
    private const val KEY_SCHEDULE = "prayer_schedule_json"
    private const val CHANNEL_DEFAULT = "prayer_default"
    private const val CHANNEL_ADHAN_PREFIX = "prayer_adhan_"
    private const val ACTION_PRAYER = "com.adam.android.PRAYER_TIME"
    private const val REQUEST_BASE = 4100
    private const val MAX_SLOTS = 200

    private data class SavedPrayer(val time: Long, val name: String, val city: String)

    fun notificationsEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)

    fun adhanEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ADHAN, true)

    fun adhanSound(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_SOUND, 1).coerceIn(1, 3)

    fun adhanResId(sound: Int): Int = when (sound) {
        2 -> R.raw.adhan_2
        3 -> R.raw.adhan_3
        else -> R.raw.adhan_1
    }

    fun adhanSoundTitle(sound: Int): String = when (sound) {
        2 -> "Раст"
        3 -> "Короткий"
        else -> "Хиджаз"
    }

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val plain = NotificationChannel(
            CHANNEL_DEFAULT,
            "Время намаза",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Напоминания о времени намаза"
            enableVibration(true)
        }
        manager.createNotificationChannel(plain)
        manager.deleteNotificationChannel("prayer_adhan")
        for (sound in 1..3) {
            val channel = NotificationChannel(
                CHANNEL_ADHAN_PREFIX + sound,
                "Азан · ${adhanSoundTitle(sound)}",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Уведомления о намазе со звуком азана (вариант ${adhanSoundTitle(sound)})"
                enableVibration(true)
                setSound(
                    Uri.parse("android.resource://${context.packageName}/${adhanResId(sound)}"),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun saveSchedule(context: Context, cityName: String, times: List<PrayerTime>) {
        val now = System.currentTimeMillis()
        val array = JSONArray()
        times.forEach { prayer ->
            val millis = prayer.date.toInstant().toEpochMilli()
            if (millis > now) {
                array.put(JSONObject().apply {
                    put("time", millis)
                    put("name", prayer.name)
                    put("city", cityName)
                })
            }
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_SCHEDULE, array.toString())
            .apply()
        reschedule(context)
    }

    private fun loadSaved(context: Context): List<SavedPrayer> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SCHEDULE, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                SavedPrayer(
                    time = item.optLong("time"),
                    name = item.optString("name"),
                    city = item.optString("city")
                )
            }.filter { it.time > 0 && it.name.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun reschedule(context: Context) {
        ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        for (index in 0 until MAX_SLOTS) {
            val pending = PendingIntent.getBroadcast(
                context,
                REQUEST_BASE + index,
                Intent(context, PrayerAlarmReceiver::class.java).setAction(ACTION_PRAYER),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) {
                alarmManager.cancel(pending)
                pending.cancel()
            }
        }

        if (!notificationsEnabled(context)) return

        val now = System.currentTimeMillis()
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()
        var slot = 0
        for (prayer in loadSaved(context)) {
            if (prayer.time <= now) continue
            if (slot >= MAX_SLOTS) break
            val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                action = ACTION_PRAYER
                putExtra("name", prayer.name)
                putExtra("city", prayer.city)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                REQUEST_BASE + slot,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (exactAllowed) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, prayer.time, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, prayer.time, pending)
            }
            slot++
        }
    }

    fun showPrayerNotification(context: Context, name: String, city: String) {
        if (!notificationsEnabled(context)) return
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannels(context)
        val channel = if (adhanEnabled(context)) {
            CHANNEL_ADHAN_PREFIX + adhanSound(context)
        } else {
            CHANNEL_DEFAULT
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = buildString {
            append("Наступило время намаза «")
            append(name)
            append("»")
            if (city.isNotBlank()) {
                append(" · ")
                append(city)
            }
        }
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_adam)
            .setContentTitle("Время намаза")
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(name.hashCode(), notification)
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val name = intent?.getStringExtra("name") ?: return
        val city = intent.getStringExtra("city") ?: ""
        PrayerNotifications.showPrayerNotification(context, name, city)
        PrayerNotifications.reschedule(context)
    }
}

class AdamBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> PrayerNotifications.reschedule(context)
        }
    }
}
