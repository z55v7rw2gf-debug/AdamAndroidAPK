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
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahChronology
import java.time.temporal.ChronoField
import java.util.Calendar

object PrayerNotifications {

    private const val PREFS = "adam"
    const val KEY_ENABLED = "prayer_notifications"
    const val KEY_ADHAN = "adhan_enabled"
    const val KEY_DUA = "dua_after_adhan"
    const val KEY_FRIDAY = "friday_kahf"
    const val KEY_HOLIDAYS = "holiday_notifications"
    const val KEY_FASTING = "fasting_reminders"
    private const val KEY_SCHEDULE = "prayer_schedule_json"
    private const val CHANNEL_DEFAULT = "prayer_default"
    private const val CHANNEL_ADHAN = "prayer_adhan_new"
    private const val CHANNEL_DUA = "prayer_dua"
    private const val CHANNEL_FRIDAY = "friday_kahf"
    private const val CHANNEL_CALENDAR = "calendar_days"
    private const val ACTION_PRAYER = "com.adam.android.PRAYER_TIME"
    const val ACTION_DUA = "com.adam.android.DUA_AFTER_ADHAN"
    const val ACTION_FRIDAY = "com.adam.android.FRIDAY_KAHF"
    const val ACTION_HOLIDAY = "com.adam.android.HOLIDAY"
    const val ACTION_FASTING = "com.adam.android.FASTING"
    private const val REQUEST_BASE = 4100
    private const val REQUEST_DUA_BASE = 4600
    private const val REQUEST_FRIDAY_BASE = 4900
    private const val REQUEST_HOLIDAY_BASE = 5200
    private const val REQUEST_FASTING_BASE = 5800
    private const val MAX_SLOTS = 200
    private const val MAX_HOLIDAY_SLOTS = 40
    private const val MAX_FASTING_SLOTS = 80
    private const val ADHAN_DURATION_MS = 241_000L
    private const val DUA_DELAY_MS = ADHAN_DURATION_MS + 1500L

    private data class SavedPrayer(val time: Long, val name: String, val city: String)

    fun notificationsEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)

    fun adhanEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ADHAN, true)

    fun duaEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_DUA, false)

    fun fridayEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_FRIDAY, true)

    fun holidaysEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_HOLIDAYS, true)

    fun fastingEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_FASTING, false)

    private fun notificationAudioAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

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
        val adhan = NotificationChannel(
            CHANNEL_ADHAN,
            "Азан",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Уведомления о намазе со звуком азана"
            enableVibration(true)
            setSound(
                Uri.parse("android.resource://${context.packageName}/${R.raw.adhan}"),
                notificationAudioAttributes()
            )
        }
        val dua = NotificationChannel(
            CHANNEL_DUA,
            "Дуа после азана",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Звук дуа после азана"
            enableVibration(false)
            setSound(
                Uri.parse("android.resource://${context.packageName}/${R.raw.dua_after_adhan}"),
                notificationAudioAttributes()
            )
        }
        manager.createNotificationChannel(plain)
        manager.createNotificationChannel(adhan)
        manager.createNotificationChannel(dua)
        val friday = NotificationChannel(
            CHANNEL_FRIDAY,
            "Пятница — Аль-Кахф",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Напоминание прочитать суру «Аль-Кахф» в пятницу"
            enableVibration(true)
        }
        manager.createNotificationChannel(friday)
        val calendar = NotificationChannel(
            CHANNEL_CALENDAR,
            "Праздники и пост",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Напоминания о памятных днях и желательном посте"
            enableVibration(true)
        }
        manager.createNotificationChannel(calendar)

        manager.deleteNotificationChannel("prayer_adhan")
        manager.deleteNotificationChannel("prayer_adhan_real")
        manager.deleteNotificationChannel("prayer_adhan_1")
        manager.deleteNotificationChannel("prayer_adhan_2")
        manager.deleteNotificationChannel("prayer_adhan_3")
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
        AdamWidgetProvider.updateAll(context)
        AdamWidgetSmallProvider.updateAll(context)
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

    private fun cancelAlarms(context: Context, alarmManager: AlarmManager, action: String, base: Int) {
        for (index in 0 until MAX_SLOTS) {
            val pending = PendingIntent.getBroadcast(
                context,
                base + index,
                Intent(context, PrayerAlarmReceiver::class.java).setAction(action),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) {
                alarmManager.cancel(pending)
                pending.cancel()
            }
        }
    }

    private fun cancelFridayAlarms(context: Context, alarmManager: AlarmManager) {
        for (index in 0 until 2) {
            val pending = PendingIntent.getBroadcast(
                context,
                REQUEST_FRIDAY_BASE + index,
                Intent(context, PrayerAlarmReceiver::class.java).setAction(ACTION_FRIDAY),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) {
                alarmManager.cancel(pending)
                pending.cancel()
            }
        }
    }

    private fun nextFriday(now: Long, hour: Int, minute: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = now
        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        var days = (Calendar.FRIDAY - calendar.get(Calendar.DAY_OF_WEEK) + 7) % 7
        if (days == 0 && calendar.timeInMillis <= now) days = 7
        calendar.add(Calendar.DAY_OF_YEAR, days)
        return calendar.timeInMillis
    }

    private fun scheduleAlarm(
        alarmManager: AlarmManager,
        exactAllowed: Boolean,
        triggerAt: Long,
        pending: PendingIntent
    ) {
        if (exactAllowed) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    fun reschedule(context: Context) {
        ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancelAlarms(context, alarmManager, ACTION_PRAYER, REQUEST_BASE)
        cancelAlarms(context, alarmManager, ACTION_DUA, REQUEST_DUA_BASE)
        cancelFridayAlarms(context, alarmManager)
        cancelAlarms(context, alarmManager, ACTION_HOLIDAY, REQUEST_HOLIDAY_BASE)
        cancelAlarms(context, alarmManager, ACTION_FASTING, REQUEST_FASTING_BASE)

        val now = System.currentTimeMillis()
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()

        if (notificationsEnabled(context)) {
            val withDua = adhanEnabled(context) && duaEnabled(context)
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
                scheduleAlarm(alarmManager, exactAllowed, prayer.time, pending)

                if (withDua) {
                    val duaIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                        action = ACTION_DUA
                        putExtra("name", prayer.name)
                        putExtra("city", prayer.city)
                    }
                    val duaPending = PendingIntent.getBroadcast(
                        context,
                        REQUEST_DUA_BASE + slot,
                        duaIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    scheduleAlarm(alarmManager, exactAllowed, prayer.time + DUA_DELAY_MS, duaPending)
                }
                slot++
            }

            if (fridayEnabled(context)) {
                listOf(9 to 0, 10 to 30).forEachIndexed { index, (hour, minute) ->
                    val fridayIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                        action = ACTION_FRIDAY
                    }
                    val fridayPending = PendingIntent.getBroadcast(
                        context,
                        REQUEST_FRIDAY_BASE + index,
                        fridayIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    scheduleAlarm(
                        alarmManager,
                        exactAllowed,
                        nextFriday(now, hour, minute),
                        fridayPending
                    )
                }
            }
        }

        if (holidaysEnabled(context)) scheduleHolidays(context, alarmManager, exactAllowed, now)
        if (fastingEnabled(context)) scheduleFasting(context, alarmManager, exactAllowed, now)
        AdamWidgetSmallProvider.updateAll(context)
    }

    private fun reminderTime(day: LocalDate): Long =
        day.minusDays(1).atTime(20, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun scheduleHolidays(
        context: Context,
        alarmManager: AlarmManager,
        exactAllowed: Boolean,
        now: Long
    ) {
        val today = LocalDate.now()
        val currentHijriYear = runCatching {
            HijrahChronology.INSTANCE.date(today).get(ChronoField.YEAR)
        }.getOrNull() ?: return
        val holidays = IslamicHolidays.all().distinctBy { it.month to it.day }
        var slot = 0
        for (hijriYear in currentHijriYear..(currentHijriYear + 1)) {
            for (holiday in holidays) {
                if (slot >= MAX_HOLIDAY_SLOTS) return
                val date = IslamicHolidays.gregorianDate(hijriYear, holiday.month, holiday.day) ?: continue
                val trigger = reminderTime(date)
                if (trigger <= now) continue
                val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                    action = ACTION_HOLIDAY
                    putExtra("notify_id", 8000 + slot)
                    putExtra("title", "Завтра — ${holiday.title}")
                    putExtra("text", holiday.description)
                    putExtra(
                        "big",
                        buildString {
                            append(holiday.description)
                            val hadith = holiday.hadith
                            if (!hadith.isNullOrBlank()) {
                                append("\n\n")
                                append(hadith)
                            }
                        }
                    )
                }
                val pending = PendingIntent.getBroadcast(
                    context,
                    REQUEST_HOLIDAY_BASE + slot,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                scheduleAlarm(alarmManager, exactAllowed, trigger, pending)
                slot++
            }
        }
    }

    private fun scheduleFasting(
        context: Context,
        alarmManager: AlarmManager,
        exactAllowed: Boolean,
        now: Long
    ) {
        val today = LocalDate.now()
        val chronology = HijrahChronology.INSTANCE
        val monthNames = listOf(
            "Мухаррам", "Сафар", "Раби аль-авваль", "Раби ас-сани",
            "Джумада аль-уля", "Джумада ас-сания", "Раджаб", "Шаабан",
            "Рамадан", "Шавваль", "Зуль-Када", "Зуль-Хиджа"
        )
        var slot = 0
        for (offset in 1..62) {
            if (slot >= MAX_FASTING_SLOTS) break
            val day = today.plusDays(offset.toLong())
            val hijri = runCatching { chronology.date(day) }.getOrNull() ?: continue
            val month = hijri.get(ChronoField.MONTH_OF_YEAR)
            val dayOfMonth = hijri.get(ChronoField.DAY_OF_MONTH)
            val isEid = (month == 10 && dayOfMonth == 1) || (month == 12 && dayOfMonth == 10)
            val isTashriq = month == 12 && dayOfMonth in 11..13
            if (isEid || isTashriq) continue
            val weekday = day.dayOfWeek.value
            val reason = when {
                month == 9 -> null
                month == 12 && dayOfMonth == 9 ->
                    "Завтра день Арафата — желательно поститься"
                month == 10 && dayOfMonth in 2..7 ->
                    "Завтра день из шести дней Шавваля — желательно поститься"
                dayOfMonth in 13..15 ->
                    "Завтра ${dayOfMonth}-й день месяца ${monthNames.getOrElse(month - 1) { "" }} — белые дни поста"
                weekday == 1 -> "Завтра понедельник — желательно поститься"
                weekday == 4 -> "Завтра четверг — желательно поститься"
                else -> null
            } ?: continue
            val trigger = reminderTime(day)
            if (trigger <= now) continue
            val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                action = ACTION_FASTING
                putExtra("notify_id", 8600 + slot)
                putExtra("title", "Напоминание о посте")
                putExtra("text", reason)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                REQUEST_FASTING_BASE + slot,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleAlarm(alarmManager, exactAllowed, trigger, pending)
            slot++
        }
    }

    fun showPrayerNotification(context: Context, name: String, city: String) {
        if (!notificationsEnabled(context)) return
        val channel = if (adhanEnabled(context)) CHANNEL_ADHAN else CHANNEL_DEFAULT
        val text = buildString {
            append("Наступило время намаза «")
            append(name)
            append("»")
            if (city.isNotBlank()) {
                append(" · ")
                append(city)
            }
        }
        post(context, channel, "Время намаза", text, name.hashCode(), openTasbih = true)
    }

    fun showDuaNotification(context: Context, name: String, city: String) {
        if (!notificationsEnabled(context) || !adhanEnabled(context) || !duaEnabled(context)) return
        val text = buildString {
            append("Дуа после намаза «")
            append(name)
            append("»")
            if (city.isNotBlank()) {
                append(" · ")
                append(city)
            }
        }
        post(context, CHANNEL_DUA, "Дуа после азана", text, name.hashCode() + 1000)
    }

    fun showFridayNotification(context: Context) {
        if (!notificationsEnabled(context) || !fridayEnabled(context)) return
        val hadith = "«Поистине, один из лучших ваших дней — это пятница… так увеличьте же салаваты на меня в этот день, ибо ваши салаваты доходят до меня» (Абу Дауд, 1047; Ибн Маджа, 1085)."
        val salawat = "Салават: «Аллахумма салли 'аля Мухаммад ва 'аля али Мухаммад» — «О Аллах! Благослови Мухаммада и род Мухаммада»."
        val bigText = "$hadith\n\n$salawat\n\nСегодня лучше всего прочитать суру «Аль-Кахф» (Пещера, 18-я сура Корана)."
        post(
            context,
            CHANNEL_FRIDAY,
            "Пятница — салават Пророку",
            hadith,
            7000,
            bigText
        )
    }

    fun showDayNotification(context: Context, title: String, text: String, bigText: String?, id: Int) {
        post(context, CHANNEL_CALENDAR, title, text, id, bigText)
    }

    private fun post(
        context: Context,
        channel: String,
        title: String,
        text: String,
        id: Int,
        bigText: String? = null,
        openTasbih: Boolean = false
    ) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannels(context)
        val contentIntent = PendingIntent.getActivity(
            context,
            if (openTasbih) 1 else 0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (openTasbih) putExtra("open_tasbih_after_prayer", true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_adam)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
        if (bigText != null) {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
        }
        val notification = builder.build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(id, notification)
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        when (action) {
            PrayerNotifications.ACTION_FRIDAY -> {
                PrayerNotifications.showFridayNotification(context)
                PrayerNotifications.reschedule(context)
                return
            }
            PrayerNotifications.ACTION_HOLIDAY,
            PrayerNotifications.ACTION_FASTING -> {
                val title = intent.getStringExtra("title") ?: return
                val text = intent.getStringExtra("text") ?: ""
                val big = intent.getStringExtra("big")
                val id = intent.getIntExtra("notify_id", 9000)
                PrayerNotifications.showDayNotification(context, title, text, big, id)
                PrayerNotifications.reschedule(context)
                return
            }
        }
        val name = intent.getStringExtra("name") ?: return
        val city = intent.getStringExtra("city") ?: ""
        when (action) {
            PrayerNotifications.ACTION_DUA ->
                PrayerNotifications.showDuaNotification(context, name, city)
            else ->
                PrayerNotifications.showPrayerNotification(context, name, city)
        }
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
