package com.adam.android

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

// MARK: - Colors

val Gold = Color(0xFFE9C375)
val EmeraldAccent = Color(0xFF37A376)
val BezlikieGreen = Color(0xFF2BD656)
val BezlikieInk = Color(0xFF04140A)
val AdamBackground = Color(0xFF051510)
val AdamPanel = Color(0xFF0D251B)
val AdamText = Color(0xFFF4F1EA)

object AdamDonation {
    // Ссылка СБП из приложения банка. Замените на свою.
    const val sbpLink = "https://qr.nspk.ru/REPLACE_ME"
}

object AdamSocial {
    const val instagram = "https://www.instagram.com/zeytun_ing?bqrl=MXQ5Zno5cXluZXpmOA=="
    const val whatsapp = "https://wa.me/9060033000"
}

object AdamTelemetry {
    private val endpoints = listOf(
        "https://adamstats--preview.freemilk.app/api/track",
        "https://adamstats.freemilk.app/api/track"
    )

    fun launch(index: Int = 0) {
        val endpoint = endpoints.getOrNull(index) ?: return
        runCatching {
            val connection = URL(endpoint).openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.connectTimeout = 6000
            connection.readTimeout = 6000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.outputStream.use { it.write("{\"platform\":\"android\"}".toByteArray()) }
            val code = connection.responseCode
            connection.disconnect()
            if (code !in 200..299) launch(index + 1)
        }.onFailure { launch(index + 1) }
    }
}

data class SponsorLink(
    val title: String,
    val url: String
)

data class Sponsor(
    val name: String,
    val links: List<SponsorLink>
)

data class Dua(
    val id: String,
    val arabic: String,
    val transcription: String,
    val translation: String,
    val source: String
)

data class HadithExtra(
    val note: String,
    val arabic: String,
    val transcription: String
)

// MARK: - Data

data class PrayerCity(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val zone: String
)

object PrayerCities {
    val all = listOf(
        PrayerCity("nazran", "Назрань", 43.1687, 44.8133, "Europe/Moscow"),
        PrayerCity("magas", "Магас", 43.16667, 44.81667, "Europe/Moscow"),
        PrayerCity("karabulak", "Карабулак", 43.306285, 44.909763, "Europe/Moscow"),
        PrayerCity("sunzha", "Сунжа", 43.313475, 45.051581, "Europe/Moscow"),
        PrayerCity("malgobek", "Малгобек", 43.508882, 44.585563, "Europe/Moscow"),
        PrayerCity("grozny", "Грозный", 43.3189, 45.6986, "Europe/Moscow"),
        PrayerCity("makhachkala", "Махачкала", 42.9764, 47.5024, "Europe/Moscow"),
        PrayerCity("nalchik", "Нальчик", 43.4981, 43.6189, "Europe/Moscow"),
        PrayerCity("vladikavkaz", "Владикавказ", 43.0367, 44.6678, "Europe/Moscow"),
        PrayerCity("moscow", "Москва", 55.7558, 37.6173, "Europe/Moscow"),
        PrayerCity("spb", "Санкт-Петербург", 59.9386, 30.3141, "Europe/Moscow"),
        PrayerCity("kazan", "Казань", 55.7963, 49.1088, "Europe/Moscow"),
        PrayerCity("ufa", "Уфа", 54.7388, 56.0439, "Asia/Yekaterinburg"),
        PrayerCity("ekb", "Екатеринбург", 56.8389, 60.6057, "Asia/Yekaterinburg"),
        PrayerCity("novosibirsk", "Новосибирск", 55.0084, 82.9357, "Asia/Novosibirsk"),
        PrayerCity("tyumen", "Тюмень", 57.1522, 65.5272, "Asia/Yekaterinburg"),
    )
}

data class PrayerTime(
    val name: String,
    val key: String,
    val date: ZonedDateTime
)

object Aladhan {

    private val names = listOf(
        "Fajr" to "Фаджр",
        "Dhuhr" to "Зухр",
        "Asr" to "Аср",
        "Maghrib" to "Магриб",
        "Isha" to "Иша"
    )

    private fun fetchText(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15000
        connection.readTimeout = 15000
        connection.setRequestProperty("Accept", "application/json")
        val text = connection.inputStream.bufferedReader().use { it.readText() }
        connection.disconnect()
        return text
    }

    private fun parseDay(timings: JSONObject, date: LocalDate, zone: ZoneId): List<PrayerTime> =
        names.mapNotNull { (key, name) ->
            val raw = timings.optString(key).substringBefore(" ").trim()
            val time = runCatching {
                LocalTime.parse(raw, DateTimeFormatter.ofPattern("HH:mm"))
            }.getOrNull() ?: return@mapNotNull null
            PrayerTime(name = name, key = key, date = ZonedDateTime.of(date, time, zone))
        }

    fun fetchDay(city: PrayerCity, date: LocalDate): List<PrayerTime>? {
        val day = date.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
        val url = "https://api.aladhan.com/v1/timings/$day" +
            "?latitude=${city.latitude}&longitude=${city.longitude}&method=1"
        val text = fetchText(url)
        val timings = JSONObject(text).getJSONObject("data").getJSONObject("timings")
        return parseDay(timings, date, ZoneId.of(city.zone)).takeIf { it.isNotEmpty() }
    }

    fun fetchMonth(city: PrayerCity, month: YearMonth): List<PrayerTime>? {
        val url = "https://api.aladhan.com/v1/calendar/${month.year}/${month.monthValue}" +
            "?latitude=${city.latitude}&longitude=${city.longitude}&method=1"
        val text = fetchText(url)
        val data = JSONObject(text).optJSONArray("data") ?: return null
        val zone = ZoneId.of(city.zone)
        val result = mutableListOf<PrayerTime>()
        for (index in 0 until data.length()) {
            val day = data.optJSONObject(index) ?: continue
            val timings = day.optJSONObject("timings") ?: continue
            val gregorian = day.optJSONObject("date")?.optJSONObject("gregorian")?.optString("date") ?: continue
            val date = runCatching {
                LocalDate.parse(gregorian, DateTimeFormatter.ofPattern("dd-MM-yyyy"))
            }.getOrNull() ?: continue
            result += parseDay(timings, date, zone)
        }
        return result.takeIf { it.isNotEmpty() }
    }
}

object AdamRepository {

    private const val CACHE_PREFIX = "prayer_cache_"

    fun load(context: Context, city: PrayerCity): Pair<List<PrayerTime>, Boolean> {
        val zone = ZoneId.of(city.zone)
        val today = LocalDate.now(zone)
        val fetched = runCatching {
            val current = YearMonth.from(today)
            val months = listOf(current, current.plusMonths(1))
                .flatMap { month ->
                    runCatching { Aladhan.fetchMonth(city, month).orEmpty() }.getOrDefault(emptyList())
                }
                .filter { !it.date.toLocalDate().isBefore(today) }
            if (months.isEmpty()) error("empty")
            months
        }.getOrNull()
        if (!fetched.isNullOrEmpty()) {
            saveCache(context, city.id, fetched)
            return fetched to false
        }
        val cached = loadCache(context, city, today)
        if (cached.isNotEmpty()) return cached to true
        error("empty")
    }

    private fun saveCache(context: Context, cityId: String, times: List<PrayerTime>) {
        val array = JSONArray()
        times.forEach { prayer ->
            array.put(JSONObject().apply {
                put("time", prayer.date.toInstant().toEpochMilli())
                put("name", prayer.name)
                put("key", prayer.key)
            })
        }
        context.getSharedPreferences("adam", Context.MODE_PRIVATE).edit()
            .putString(CACHE_PREFIX + cityId, array.toString())
            .apply()
    }

    private fun loadCache(context: Context, city: PrayerCity, today: LocalDate): List<PrayerTime> {
        val raw = context.getSharedPreferences("adam", Context.MODE_PRIVATE)
            .getString(CACHE_PREFIX + city.id, null) ?: return emptyList()
        val zone = ZoneId.of(city.zone)
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                PrayerTime(
                    name = item.optString("name"),
                    key = item.optString("key"),
                    date = java.time.Instant.ofEpochMilli(item.optLong("time")).atZone(zone)
                )
            }
                .filter { it.name.isNotBlank() && !it.date.toLocalDate().isBefore(today) }
                .sortedBy { it.date }
        }.getOrDefault(emptyList())
    }
}

// MARK: - Activity

object AppNavigation {
    var openTasbih by mutableStateOf(false)
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
        }
        PrayerNotifications.ensureChannels(this)
        setContent {
            AdamTheme { AdamApp() }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra("open_tasbih_after_prayer", false) == true) {
            getSharedPreferences("adam", Context.MODE_PRIVATE)
                .edit().putInt("tasbih_goal", 100).apply()
            AppNavigation.openTasbih = true
        }
    }
}

@Composable
fun AdamTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Gold,
            onPrimary = AdamBackground,
            background = AdamBackground,
            onBackground = AdamText,
            surface = AdamPanel,
            onSurface = AdamText,
            surfaceVariant = AdamPanel,
            onSurfaceVariant = AdamText
        ),
        content = content
    )
}

// MARK: - App

@Composable
fun AdamApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("adam", Context.MODE_PRIVATE) }
    var cityId by remember { mutableStateOf(prefs.getString("city", "nazran") ?: "nazran") }
    val city = PrayerCities.all.firstOrNull { it.id == cityId } ?: PrayerCities.all.first()
    var tab by remember { mutableStateOf(0) }
    var schedule by remember { mutableStateOf<List<PrayerTime>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var offline by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var now by remember { mutableStateOf(ZonedDateTime.now(ZoneId.of(city.zone))) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showIntro by remember { mutableStateOf(!AppNavigation.openTasbih) }
    var showSettings by remember { mutableStateOf(false) }
    var showFavorites by remember { mutableStateOf(false) }
    var showDonate by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showCalendar by remember { mutableStateOf(false) }
    var showQibla by remember { mutableStateOf(false) }
    var duaFavorites by remember {
        mutableStateOf(prefs.getStringSet("favorite_duas", emptySet())?.toSet() ?: emptySet())
    }
    var favorites by remember {
        mutableStateOf(
            prefs.getStringSet("favorite_hadiths", emptySet())
                ?.mapNotNull { it.toIntOrNull() }
                ?.toSet()
                ?: emptySet()
        )
    }

    fun toggleFavorite(index: Int) {
        favorites = if (index in favorites) favorites - index else favorites + index
        prefs.edit()
            .putStringSet("favorite_hadiths", favorites.map { it.toString() }.toSet())
            .apply()
    }

    fun toggleDuaFavorite(id: String) {
        duaFavorites = if (id in duaFavorites) duaFavorites - id else duaFavorites + id
        prefs.edit()
            .putStringSet("favorite_duas", duaFavorites)
            .apply()
    }

    LaunchedEffect(AppNavigation.openTasbih) {
        if (AppNavigation.openTasbih) {
            tab = 2
            showIntro = false
            AppNavigation.openTasbih = false
        }
    }

    LaunchedEffect(Unit) {
        delay(2800)
        showIntro = false
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { AdamTelemetry.launch() }
    }

    LaunchedEffect(Unit) {
        if (prefs.getBoolean("auto_city", false) && CityLocator.hasPermission(context)) {
            CityLocator.nearestCity(context) { found ->
                if (found != null && found.id != cityId) {
                    cityId = found.id
                    prefs.edit().putString("city", found.id).apply()
                }
            }
        }
    }

    LaunchedEffect(cityId) {
        loading = true
        error = null
        val result = withContext(Dispatchers.IO) {
            runCatching { AdamRepository.load(context.applicationContext, city) }
        }
        result.onSuccess { (loaded, fromCache) ->
            schedule = loaded
            offline = fromCache
            loading = false
            PrayerNotifications.saveSchedule(context, city.name, loaded)
        }.onFailure {
            error = "Не удалось загрузить время намаза. Проверьте интернет."
            loading = false
        }
    }

    LaunchedEffect(cityId) {
        val zone = ZoneId.of(city.zone)
        while (true) {
            now = ZonedDateTime.now(zone)
            delay(1000)
        }
    }

    val next = schedule.firstOrNull { it.date.isAfter(now) }

    BackHandler(
        enabled = showSettings || showFavorites || showDonate || showAbout ||
            showCalendar || showQibla || tab != 0
    ) {
        when {
            showQibla -> showQibla = false
            showCalendar -> showCalendar = false
            showAbout -> showAbout = false
            showDonate -> showDonate = false
            showFavorites -> showFavorites = false
            showSettings -> showSettings = false
            tab != 0 -> tab = 0
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(containerColor = AdamBackground) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
        ) {
            header(city, onOpenSettings = { showSettings = true })
            Spacer(Modifier.height(12.dp))

            when (tab) {
                0 -> PrayerTab(
                    modifier = Modifier.weight(1f),
                    city = city,
                    schedule = schedule,
                    next = next,
                    now = now,
                    loading = loading,
                    error = error,
                    offline = offline,
                    onPickCity = { showCityPicker = true },
                    onOpenTasbih = {
                        prefs.edit().putInt("tasbih_goal", 100).apply()
                        tab = 2
                    }
                )
                1 -> HadithsTab(
                    modifier = Modifier.weight(1f),
                    favorites = favorites,
                    onToggleFavorite = { toggleFavorite(it) }
                )
                2 -> TasbihTab(modifier = Modifier.weight(1f))
                else -> DuaTab(
                    modifier = Modifier.weight(1f),
                    favorites = duaFavorites,
                    onToggleFavorite = { toggleDuaFavorite(it) }
                )
            }

            bottomBar(tab) { tab = it }
        }
    }

        AnimatedVisibility(
            visible = showIntro,
            enter = fadeIn(),
            exit = fadeOut(tween(450))
        ) {
            AdamIntro()
        }

        if (showSettings) {
            SettingsScreen(
                city = city,
                favoritesCount = favorites.size,
                onClose = { showSettings = false },
                onPickCity = { showCityPicker = true },
                onOpenAllHadiths = {
                    showSettings = false
                    tab = 1
                },
                onOpenFavorites = {
                    showSettings = false
                    showFavorites = true
                },
                onOpenDuas = {
                    showSettings = false
                    tab = 3
                },
                onOpenTasbih = {
                    showSettings = false
                    tab = 2
                },
                onOpenCalendar = {
                    showSettings = false
                    showCalendar = true
                },
                onOpenQibla = {
                    showSettings = false
                    showQibla = true
                },
                onOpenDonate = {
                    showSettings = false
                    showDonate = true
                },
                onOpenAbout = {
                    showSettings = false
                    showAbout = true
                },
                onImported = {
                    cityId = prefs.getString("city", cityId) ?: cityId
                    favorites = prefs.getStringSet("favorite_hadiths", emptySet())
                        ?.mapNotNull { it.toIntOrNull() }
                        ?.toSet()
                        ?: emptySet()
                    duaFavorites = prefs.getStringSet("favorite_duas", emptySet())?.toSet()
                        ?: emptySet()
                }
            )
        }

        if (showFavorites) {
            FavoritesScreen(
                favorites = favorites,
                onToggleFavorite = { toggleFavorite(it) },
                onClose = { showFavorites = false }
            )
        }

        if (showAbout) {
            AboutScreen(onClose = { showAbout = false })
        }

        if (showCalendar) {
            HijriCalendarScreen(onClose = { showCalendar = false })
        }

        if (showQibla) {
            QiblaScreen(city = city, onClose = { showQibla = false })
        }

        if (showDonate) {
            DonateScreen(onClose = { showDonate = false })
        }
    }

    if (showCityPicker) {
        CityPickerDialog(
            current = city,
            onSelect = { selected ->
                cityId = selected.id
                prefs.edit().putString("city", selected.id).apply()
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false }
        )
    }
}

@Composable
private fun header(city: PrayerCity, onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("☪", color = Gold, fontSize = 18.sp)
        Spacer(Modifier.width(8.dp))
        Text(
            text = "ЯХЬЯ",
            color = Gold.copy(alpha = 0.9f),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 4.sp
        )
        Spacer(Modifier.weight(1f))
        Text(city.name, color = AdamText.copy(alpha = 0.6f), fontSize = 12.sp)
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(AdamPanel)
                .clickable { onOpenSettings() },
            contentAlignment = Alignment.Center
        ) {
            Text("⚙", color = Gold, fontSize = 16.sp)
        }
    }
}

@Composable
private fun bottomBar(tab: Int, onSelect: (Int) -> Unit) {
    val titles = listOf("Намаз", "Хадисы", "Тасбих", "Дуа")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(50))
            .background(AdamPanel)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        titles.forEachIndexed { index, title ->
            val selected = tab == index
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) Gold else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    color = if (selected) AdamBackground else AdamText.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

// MARK: - Prayer tab

@Composable
private fun PrayerTab(
    modifier: Modifier,
    city: PrayerCity,
    schedule: List<PrayerTime>,
    next: PrayerTime?,
    now: ZonedDateTime,
    loading: Boolean,
    error: String?,
    offline: Boolean,
    onPickCity: () -> Unit,
    onOpenTasbih: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(AdamPanel)
                .clickable { onPickCity() }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("📍", color = Gold)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Город для намаза", color = AdamText, fontSize = 14.sp)
                Text(city.name, color = Gold.copy(alpha = 0.85f), fontSize = 12.sp)
            }
            Text("›", color = AdamText.copy(alpha = 0.6f), fontSize = 18.sp)
        }

        if (offline && !loading) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Нет интернета — показано сохранённое расписание",
                color = AdamText.copy(alpha = 0.6f),
                fontSize = 12.sp
            )
        }

        Spacer(Modifier.height(14.dp))

        when {
            loading -> Text("Загружаю время намаза…", color = AdamText.copy(alpha = 0.7f))
            error != null -> Text(error, color = Gold)
            else -> {
                Text(
                    text = next?.let { "до намаза «${it.name}»" } ?: "Время намаза",
                    color = Gold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = next?.let {
                        fmtCountdown(it.date.toInstant().toEpochMilli() - now.toInstant().toEpochMilli())
                    } ?: "--:--:--",
                    color = AdamText,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(14.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = AdamPanel),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        schedule.filter { it.date.toLocalDate() == now.toLocalDate() }.forEach { prayer ->
                            val passed = prayer.date.isBefore(now) || prayer.date == now
                            val isNext = next != null && prayer.key == next.key
                            val textColor = if (isNext) Gold else AdamText.copy(alpha = if (passed) 0.35f else 0.9f)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = prayer.name,
                                    color = textColor,
                                    fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = prayer.date.format(DateTimeFormatter.ofPattern("HH:mm")),
                                    color = textColor
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                HadithOfDayCard()

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = { onOpenTasbih() },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdamPanel,
                        contentColor = Gold
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "📿 Тасбих после намаза", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun fmtCountdown(remainingMs: Long): String {
    val total = (remainingMs / 1000).coerceAtLeast(0)
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val seconds = total % 60
    return "%02d:%02d:%02d".format(hours, minutes, seconds)
}

// MARK: - Hadiths

@Composable
private fun rememberHadiths(): List<String> {
    val context = LocalContext.current
    return remember {
        runCatching {
            val text = context.assets.open("bukhari_hadiths.json")
                .bufferedReader()
                .use { it.readText() }
            val array = JSONArray(text)
            List(array.length()) { array.getString(it) }
        }.getOrDefault(emptyList())
    }
}

@Composable
private fun rememberHadithExtras(): Map<Int, HadithExtra> {
    val context = LocalContext.current
    return remember {
        runCatching {
            val text = context.assets.open("hadith_extras.json")
                .bufferedReader()
                .use { it.readText() }
            val array = JSONArray(text)
            List(array.length()) { index -> array.getJSONObject(index) }
                .mapNotNull { item ->
                    val index = item.optInt("index", -1)
                    val arabic = item.optString("arabic")
                    val transcription = item.optString("transcription")
                    if (index < 0 || arabic.isBlank() || transcription.isBlank()) {
                        null
                    } else {
                        index to HadithExtra(
                            note = item.optString("note").ifBlank { "Дуа" },
                            arabic = arabic,
                            transcription = transcription
                        )
                    }
                }
                .toMap()
        }.getOrDefault(emptyMap())
    }
}

@Composable
private fun rememberDuas(): List<Dua> {
    val context = LocalContext.current
    return remember {
        runCatching {
            val text = context.assets.open("duas.json")
                .bufferedReader()
                .use { it.readText() }
            val array = JSONArray(text)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                Dua(
                    id = item.optString("id"),
                    arabic = item.optString("arabic"),
                    transcription = item.optString("transcription"),
                    translation = item.optString("translation"),
                    source = item.optString("source")
                )
            }.filter { it.id.isNotBlank() && it.arabic.isNotBlank() && it.translation.isNotBlank() }
        }.getOrDefault(emptyList())
    }
}

@Composable
private fun rememberSponsors(): List<Sponsor> {
    val context = LocalContext.current
    return remember {
        runCatching {
            val text = context.assets.open("sponsors.json")
                .bufferedReader()
                .use { it.readText() }
            val array = JSONArray(text)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                val linksArray = item.optJSONArray("links") ?: JSONArray()
                val links = List(linksArray.length()) { linkIndex ->
                    val link = linksArray.getJSONObject(linkIndex)
                    SponsorLink(
                        title = link.optString("title"),
                        url = link.optString("url")
                    )
                }.filter { it.title.isNotBlank() && it.url.isNotBlank() }
                Sponsor(
                    name = item.optString("name"),
                    links = links
                )
            }.filter { it.name.isNotBlank() && it.links.isNotEmpty() }
        }.getOrDefault(emptyList())
    }
}

@Composable
private fun HadithExtraBlock(
    extra: HadithExtra,
    maxArabicLines: Int = Int.MAX_VALUE,
    maxTranscriptionLines: Int = Int.MAX_VALUE
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AdamBackground)
            .padding(10.dp)
    ) {
        Text(
            text = extra.note.uppercase(),
            color = Gold.copy(alpha = 0.9f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = extra.arabic,
            color = AdamText.copy(alpha = 0.95f),
            fontSize = 24.sp,
            textAlign = TextAlign.End,
            maxLines = maxArabicLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = extra.transcription,
            color = AdamText.copy(alpha = 0.85f),
            fontSize = 15.sp,
            maxLines = maxTranscriptionLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HadithOfDayCard() {
    val hadiths = rememberHadiths()
    val extras = rememberHadithExtras()
    if (hadiths.isEmpty()) return
    val index = (LocalDate.now().dayOfYear - 1).rem(hadiths.size)
    val hadith = hadiths[index]
    val extra = extras[index]
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AdamPanel)
            .padding(12.dp)
    ) {
        Text(
            text = "ХАДИС ДНЯ",
            color = Gold.copy(alpha = 0.8f),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = hadith,
            color = AdamText.copy(alpha = 0.9f),
            fontSize = 16.sp
        )
        if (extra != null) {
            Spacer(Modifier.height(8.dp))
            HadithExtraBlock(extra)
        }
        Spacer(Modifier.height(4.dp))
        Text(adamHadithSource(hadith), color = AdamText.copy(alpha = 0.55f), fontSize = 11.sp)
    }
}

@Composable
private fun HadithsTab(
    modifier: Modifier,
    favorites: Set<Int>,
    onToggleFavorite: (Int) -> Unit
) {
    val hadiths = rememberHadiths()
    val extras = rememberHadithExtras()
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(hadiths) { index, hadith ->
            HadithCard(hadith, extras[index], index in favorites) { onToggleFavorite(index) }
        }
        item { Spacer(Modifier.height(10.dp)) }
    }
}

private fun speakHadithText(context: Context, hadith: String, extra: HadithExtra?) {
    val speech = buildString {
        append(hadith)
        val transcription = extra?.transcription
        if (!transcription.isNullOrBlank()) {
            append(". ")
            append(transcription)
        }
    }
    AdamSpeech.speak(context, speech)
}

@Composable
private fun HadithCard(
    hadith: String,
    extra: HadithExtra?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AdamPanel)
            .padding(14.dp)
    ) {
        Text(text = hadith, color = AdamText.copy(alpha = 0.9f), fontSize = 17.sp)
        if (extra != null) {
            Spacer(Modifier.height(8.dp))
            HadithExtraBlock(extra)
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                adamHadithSource(hadith),
                color = AdamText.copy(alpha = 0.55f),
                fontSize = 11.sp,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "▶ Слушать",
                color = Gold,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        AdamSpeech.stop()
                        val started = QuranAudio.play(context, extra?.note.orEmpty()) {
                            speakHadithText(context, hadith, extra)
                        }
                        if (!started) speakHadithText(context, hadith, extra)
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Поделиться",
                color = Gold,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { StoryShare.shareHadith(context, hadith, extra) }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (isFavorite) "♥" else "♡",
                color = Gold,
                fontSize = 18.sp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onToggleFavorite() }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun FavoritesScreen(
    favorites: Set<Int>,
    onToggleFavorite: (Int) -> Unit,
    onClose: () -> Unit
) {
    val hadiths = rememberHadiths()
    val extras = rememberHadithExtras()
    var query by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AdamBackground)
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "‹",
                color = Gold,
                fontSize = 28.sp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onClose() }
                    .padding(horizontal = 8.dp)
            )
            Text(
                "Избранное",
                color = AdamText,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            Text(
                "Готово",
                color = Gold,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onClose() }
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            )
        }
        Spacer(Modifier.height(12.dp))

        TextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    "Поиск по избранным…",
                    color = AdamText.copy(alpha = 0.4f),
                    fontSize = 14.sp
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = AdamPanel,
                unfocusedContainerColor = AdamPanel,
                disabledContainerColor = AdamPanel,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                focusedTextColor = AdamText,
                unfocusedTextColor = AdamText,
                cursorColor = Gold,
                focusedPlaceholderColor = AdamText.copy(alpha = 0.4f),
                unfocusedPlaceholderColor = AdamText.copy(alpha = 0.4f)
            )
        )

        Spacer(Modifier.height(12.dp))

        val selected = hadiths.mapIndexedNotNull { index, hadith ->
            if (index in favorites) index to hadith else null
        }
        val words = query
            .lowercase()
            .replace("ё", "е")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
        val filtered = if (words.isEmpty()) {
            selected
        } else {
            selected.filter { (index, hadith) ->
                val extra = extras[index]
                val extraText = if (extra != null) {
                    "${extra.note} ${extra.arabic} ${extra.transcription}"
                } else {
                    ""
                }
                val text = "$hadith $extraText".lowercase().replace("ё", "е")
                val source = (adamHadithSource(hadith) + " Сахих аль-Бухари").lowercase().replace("ё", "е")
                val haystack = "$text $source"
                words.all { haystack.contains(it) }
            }
        }

        if (filtered.isEmpty()) {
            Text(
                text = if (selected.isEmpty()) {
                    "Пока нет избранных хадисов.\nОтмечайте их сердечком в разделе «Хадисы»."
                } else {
                    "Ничего не найдено. Попробуйте другие слова."
                },
                color = AdamText.copy(alpha = 0.6f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 48.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered) { (index, hadith) ->
                    HadithCard(hadith, extras[index], true) { onToggleFavorite(index) }
                }
                item { Spacer(Modifier.height(10.dp)) }
            }
        }
    }
}

@Composable
private fun DuaTab(
    modifier: Modifier,
    favorites: Set<String>,
    onToggleFavorite: (String) -> Unit
) {
    val duas = rememberDuas()
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }

    fun share(dua: Dua) {
        StoryShare.shareDua(context, dua)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        TextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    "Поиск по дуа…",
                    color = AdamText.copy(alpha = 0.4f),
                    fontSize = 14.sp
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = AdamPanel,
                unfocusedContainerColor = AdamPanel,
                disabledContainerColor = AdamPanel,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                focusedTextColor = AdamText,
                unfocusedTextColor = AdamText,
                cursorColor = Gold,
                focusedPlaceholderColor = AdamText.copy(alpha = 0.4f),
                unfocusedPlaceholderColor = AdamText.copy(alpha = 0.4f)
            )
        )

        Spacer(Modifier.height(12.dp))

        val words = query
            .lowercase()
            .replace("ё", "е")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
        val filtered = if (words.isEmpty()) {
            duas
        } else {
            duas.filter { dua ->
                val haystack = "${dua.arabic} ${dua.transcription} ${dua.translation} ${dua.source}"
                    .lowercase()
                    .replace("ё", "е")
                words.all { haystack.contains(it) }
            }
        }

        if (filtered.isEmpty()) {
            Text(
                text = if (duas.isEmpty()) {
                    "Дуа пока не загружены."
                } else {
                    "Ничего не найдено. Попробуйте другие слова."
                },
                color = AdamText.copy(alpha = 0.6f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 48.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { dua ->
                    DuaCard(
                        dua = dua,
                        isFavorite = dua.id in favorites,
                        onToggleFavorite = { onToggleFavorite(dua.id) },
                        onShare = { share(dua) }
                    )
                }
                item { Spacer(Modifier.height(10.dp)) }
            }
        }
    }
}

private fun speakDuaText(context: Context, dua: Dua) {
    val speech = buildString {
        if (dua.transcription.isNotBlank()) append(dua.transcription)
        if (dua.translation.isNotBlank()) {
            if (isNotEmpty()) append(". ")
            append(dua.translation)
        }
    }
    AdamSpeech.speak(context, speech)
}

@Composable
private fun DuaCard(
    dua: Dua,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit
) {
    var expanded by remember(dua.id) { mutableStateOf(false) }
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AdamPanel)
            .clickable { expanded = !expanded }
            .padding(14.dp)
    ) {
        Text(
            text = dua.arabic,
            color = AdamText.copy(alpha = 0.95f),
            fontSize = 24.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth()
        )
        if (dua.transcription.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            if (expanded) {
                Text(
                    text = "КАК ЧИТАТЬ",
                    color = Gold.copy(alpha = 0.9f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = dua.transcription,
                    color = AdamText.copy(alpha = 0.88f),
                    fontSize = 16.sp
                )
            } else {
                Text(
                    text = "Нажмите, чтобы прочитать транскрипцию",
                    color = AdamText.copy(alpha = 0.45f),
                    fontSize = 11.sp
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Gold.copy(alpha = 0.18f))
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = dua.translation,
            color = AdamText.copy(alpha = 0.88f),
            fontSize = 15.sp
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dua.source,
                color = AdamText.copy(alpha = 0.55f),
                fontSize = 11.sp,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "▶ Слушать",
                color = Gold,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        AdamSpeech.stop()
                        val started = QuranAudio.play(context, dua.source) {
                            speakDuaText(context, dua)
                        }
                        if (!started) speakDuaText(context, dua)
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (isFavorite) "♥" else "♡",
                color = Gold,
                fontSize = 18.sp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onToggleFavorite() }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Поделиться",
                color = Gold,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onShare() }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun SettingsScreen(
    city: PrayerCity,
    favoritesCount: Int,
    onClose: () -> Unit,
    onPickCity: () -> Unit,
    onOpenAllHadiths: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenDuas: () -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenDonate: () -> Unit,
    onOpenAbout: () -> Unit,
    onImported: () -> Unit
) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("adam", Context.MODE_PRIVATE)
    val hadithCount = rememberHadiths().size
    var dataMessage by remember { mutableStateOf<String?>(null) }
    var prayerNotifications by remember {
        mutableStateOf(prefs.getBoolean(PrayerNotifications.KEY_ENABLED, true))
    }
    var adhanEnabled by remember {
        mutableStateOf(prefs.getBoolean(PrayerNotifications.KEY_ADHAN, true))
    }
    var duaEnabled by remember {
        mutableStateOf(prefs.getBoolean(PrayerNotifications.KEY_DUA, false))
    }
    var fridayEnabled by remember {
        mutableStateOf(prefs.getBoolean(PrayerNotifications.KEY_FRIDAY, true))
    }
    var holidaysEnabled by remember {
        mutableStateOf(prefs.getBoolean(PrayerNotifications.KEY_HOLIDAYS, true))
    }
    var fastingEnabled by remember {
        mutableStateOf(prefs.getBoolean(PrayerNotifications.KEY_FASTING, false))
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val saved = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(AdamBackup.exportJson(context).toByteArray(Charsets.UTF_8))
                }
                true
            }.getOrDefault(false)
            dataMessage = if (saved) "Файл сохранён" else "Не удалось сохранить файл"
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.readBytes().toString(Charsets.UTF_8)
                }
            }.getOrNull()
            if (text != null && AdamBackup.importJson(context, text)) {
                prayerNotifications = prefs.getBoolean(PrayerNotifications.KEY_ENABLED, true)
                adhanEnabled = prefs.getBoolean(PrayerNotifications.KEY_ADHAN, true)
                duaEnabled = prefs.getBoolean(PrayerNotifications.KEY_DUA, false)
                fridayEnabled = prefs.getBoolean(PrayerNotifications.KEY_FRIDAY, true)
                holidaysEnabled = prefs.getBoolean(PrayerNotifications.KEY_HOLIDAYS, true)
                fastingEnabled = prefs.getBoolean(PrayerNotifications.KEY_FASTING, false)
                onImported()
                dataMessage = "Данные импортированы"
            } else {
                dataMessage = "Не удалось прочитать файл"
            }
        }
    }

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AdamBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "‹",
                color = Gold,
                fontSize = 28.sp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onClose() }
                    .padding(horizontal = 8.dp)
            )
            Text(
                "Настройки",
                color = AdamText,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            Text(
                "Готово",
                color = Gold,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onClose() }
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            )
        }
        Spacer(Modifier.height(16.dp))

        SettingsSectionLabel("НАМАЗ")
        SettingsGroup {
            SettingsRow("📍", "Город для намаза", city.name, onPickCity)
            SettingsDivider()
            SettingsRow("🧭", "Кибла", "Компас и центральная мечеть", onOpenQibla)
        }

        SettingsSectionLabel("УВЕДОМЛЕНИЯ")
        SettingsGroup {
            SettingsSwitchRow(
                emoji = "🔔",
                title = "Уведомления о намазе",
                subtitle = "Напоминание в начале каждого намаза",
                checked = prayerNotifications
            ) { enabled ->
                prayerNotifications = enabled
                prefs.edit().putBoolean(PrayerNotifications.KEY_ENABLED, enabled).apply()
                PrayerNotifications.reschedule(context)
            }
            SettingsDivider()
            SettingsSwitchRow(
                emoji = "🕌",
                title = "Азан в момент намаза",
                subtitle = "Настоящий азан вместе с уведомлением",
                checked = adhanEnabled
            ) { enabled ->
                adhanEnabled = enabled
                prefs.edit().putBoolean(PrayerNotifications.KEY_ADHAN, enabled).apply()
                PrayerNotifications.reschedule(context)
            }
            SettingsDivider()
            SettingsSwitchRow(
                emoji = "🤲",
                title = "Дуа после азана",
                subtitle = "Читать дуа после азана",
                checked = duaEnabled
            ) { enabled ->
                duaEnabled = enabled
                prefs.edit().putBoolean(PrayerNotifications.KEY_DUA, enabled).apply()
                PrayerNotifications.reschedule(context)
            }
            SettingsDivider()
            SettingsSwitchRow(
                emoji = "📖",
                title = "Сура «Аль-Кахф» в пятницу",
                subtitle = "Напоминание по пятницам в 9:00 и 10:30",
                checked = fridayEnabled
            ) { enabled ->
                fridayEnabled = enabled
                prefs.edit().putBoolean(PrayerNotifications.KEY_FRIDAY, enabled).apply()
                PrayerNotifications.reschedule(context)
            }
            SettingsDivider()
            SettingsSwitchRow(
                emoji = "🌙",
                title = "Праздники и памятные дни",
                subtitle = "Напоминание накануне в 20:00",
                checked = holidaysEnabled
            ) { enabled ->
                holidaysEnabled = enabled
                prefs.edit().putBoolean(PrayerNotifications.KEY_HOLIDAYS, enabled).apply()
                PrayerNotifications.reschedule(context)
            }
            SettingsDivider()
            SettingsSwitchRow(
                emoji = "🤍",
                title = "Напоминания о посте",
                subtitle = "Пн и Чт, белые дни, Шавваль, Арафат",
                checked = fastingEnabled
            ) { enabled ->
                fastingEnabled = enabled
                prefs.edit().putBoolean(PrayerNotifications.KEY_FASTING, enabled).apply()
                PrayerNotifications.reschedule(context)
            }
            SettingsDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "▶ Послушать азан",
                    color = Gold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { playAdhanPreview(context, R.raw.adhan) }
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                )
                Text(
                    "▶ Послушать дуа",
                    color = Gold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { playAdhanPreview(context, R.raw.dua_after_adhan) }
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                )
            }
        }

        SettingsSectionLabel("КАЛЕНДАРЬ")
        SettingsGroup {
            SettingsRow("🗓", "Мусульманский календарь", "Праздники и памятные дни", onOpenCalendar)
        }

        SettingsSectionLabel("ХАДИСЫ")
        SettingsGroup {
            SettingsRow("📖", "Все хадисы", "$hadithCount хадисов", onOpenAllHadiths)
            SettingsRow(
                "❤",
                "Избранное",
                if (favoritesCount > 0) "$favoritesCount" else "пока пусто",
                onOpenFavorites
            )
        }

        SettingsSectionLabel("ДУА")
        SettingsGroup {
            SettingsRow("🤲", "Дуа", "Из Корана и сунны", onOpenDuas)
        }

        SettingsSectionLabel("ТАСБИХ")
        SettingsGroup {
            SettingsRow("📿", "Тасбих", "Счётчик зикра", onOpenTasbih)
        }

        SettingsSectionLabel("ДАННЫЕ")
        SettingsGroup {
            SettingsRow("⬆", "Экспорт данных", "Избранное, город и настройки в файл") {
                exportLauncher.launch("yahya-backup.json")
            }
            SettingsDivider()
            SettingsRow("⬇", "Импорт данных", "Восстановить избранное и настройки из файла") {
                importLauncher.launch(arrayOf("*/*"))
            }
            if (dataMessage != null) {
                SettingsDivider()
                Text(
                    text = dataMessage.orEmpty(),
                    color = Gold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        SettingsSectionLabel("ПОДДЕРЖАТЬ")
        SettingsGroup {
            SettingsRow("♡", "Поддержать Яхью", "Пожертвование через СБП", onOpenDonate)
            SettingsDivider()
            SettingsRow(
                "💚",
                "Помощь Безликим",
                "Пожертвование на обновление приложения «Безликие»"
            ) {
                BezlikieSupport.open(context)
            }
        }

        SettingsSectionLabel("О ПРИЛОЖЕНИИ")
        SettingsGroup {
            SettingsRow("☪", "О Яхье", "Версия и изменения", onOpenAbout)
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        color = Gold.copy(alpha = 0.9f),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 2.sp,
        modifier = Modifier.padding(top = 16.dp, bottom = 7.dp, start = 4.dp)
    )
}

@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AdamPanel),
        content = content
    )
}

@Composable
private fun SettingsSocialRow(
    title: String,
    subtitle: String,
    icon: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = icon),
            contentDescription = title,
            modifier = Modifier.size(34.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = AdamText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = AdamText.copy(alpha = 0.55f), fontSize = 11.sp)
        }
        Text("↗", color = Gold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(1.dp)
            .background(AdamText.copy(alpha = 0.08f))
    )
}

@Composable
private fun SettingsRow(
    emoji: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, color = Gold, fontSize = 16.sp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = AdamText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = AdamText.copy(alpha = 0.55f), fontSize = 11.sp)
        }
        Text("›", color = AdamText.copy(alpha = 0.5f), fontSize = 18.sp)
    }
}

@Composable
private fun SettingsSwitchRow(
    emoji: String,
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, color = Gold, fontSize = 16.sp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = AdamText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = AdamText.copy(alpha = 0.55f), fontSize = 11.sp)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AdamBackground,
                checkedTrackColor = Gold,
                uncheckedThumbColor = AdamText.copy(alpha = 0.75f),
                uncheckedTrackColor = AdamText.copy(alpha = 0.18f)
            )
        )
    }
}

private var adhanPreviewPlayer: MediaPlayer? = null

private fun playAdhanPreview(context: Context, resId: Int) {
    runCatching {
        adhanPreviewPlayer?.stop()
        adhanPreviewPlayer?.release()
        val player = MediaPlayer.create(context, resId) ?: return
        adhanPreviewPlayer = player
        player.setOnCompletionListener {
            it.release()
            if (adhanPreviewPlayer === it) adhanPreviewPlayer = null
        }
        player.start()
    }
}

// MARK: - Tasbih

@Composable
private fun TasbihTab(modifier: Modifier) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("adam", Context.MODE_PRIVATE) }
    val haptic = LocalHapticFeedback.current
    var goal by remember { mutableStateOf(prefs.getInt("tasbih_goal", 33)) }
    var count by remember { mutableStateOf(prefs.getInt("tasbih_count", 0)) }

    fun save() {
        prefs.edit().putInt("tasbih_goal", goal).putInt("tasbih_count", count).apply()
        AdamTasbihWidgetProvider.updateAll(context)
    }

    val phrases = listOf("Субхана-Ллах", "Альхамдулиллях", "Аллаху Акбар")
    val chain = goal == 100
    val chainPhases = listOf(
        "Субхана-Ллах" to 33,
        "Альхамдулиллях" to 33,
        "Аллаху Акбар" to 34
    )
    val chainIndex = when {
        count < 33 -> 0
        count < 66 -> 1
        else -> 2
    }
    val phrase = if (chain) chainPhases[chainIndex].first else phrases[(count / 33) % phrases.size]
    val shownCount = if (chain) {
        count - when (chainIndex) {
            0 -> 0
            1 -> 33
            else -> 66
        }
    } else count
    val progress = if (chain) {
        shownCount.toFloat() / chainPhases[chainIndex].second
    } else if (goal > 0) {
        (count.toFloat() / goal).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(28.dp))

        Box(
            modifier = Modifier
                .size(250.dp)
                .clip(CircleShape)
                .clickable {
                    count = if (chain) {
                        if (count + 1 >= 100) 0 else count + 1
                    } else {
                        count + 1
                    }
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    save()
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 8f
                drawCircle(color = Gold.copy(alpha = 0.18f), style = Stroke(width = stroke))
                drawArc(
                    color = Gold,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$shownCount",
                    color = AdamText,
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(text = phrase, color = Gold.copy(alpha = 0.85f), fontSize = 15.sp)
                if (chain) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        chainPhases.forEachIndexed { index, phase ->
                            Text(
                                text = "×${phase.second}",
                                color = if (index == chainIndex) Gold else AdamText.copy(alpha = 0.4f),
                                fontSize = 12.sp,
                                fontWeight = if (index == chainIndex) {
                                    FontWeight.SemiBold
                                } else {
                                    FontWeight.Normal
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            listOf(33, 99).forEach { value ->
                val selected = goal == value
                Button(
                    onClick = {
                        goal = value
                        save()
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) Gold else AdamPanel,
                        contentColor = if (selected) AdamBackground else AdamText
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = "$value", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = {
                goal = 100
                count = 0
                save()
            },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (chain) Gold else AdamPanel,
                contentColor = if (chain) AdamBackground else AdamText
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "После намаза · 33 / 33 / 34", fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(22.dp))

        Button(
            onClick = {
                count = 0
                save()
            },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = AdamPanel,
                contentColor = Gold
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "Сбросить", fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(16.dp))
    }
}

// MARK: - Donate (SBP)

@Composable
private fun DonateScreen(onClose: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AdamBackground)
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "‹",
                color = Gold,
                fontSize = 28.sp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onClose() }
                    .padding(horizontal = 8.dp)
            )
            Text(
                "Поддержать",
                color = AdamText,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            Text(
                "Готово",
                color = Gold,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onClose() }
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            )
        }
        DonateTab(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun DonateTab(modifier: Modifier) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(36.dp))
        Text("☪", color = Gold, fontSize = 44.sp)
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Поддержать Яхью",
            color = AdamText,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Пожертвование через СБП — откройте ссылку и оплатите в приложении банка.",
            color = AdamText.copy(alpha = 0.75f),
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(22.dp))

        Button(
            onClick = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AdamDonation.sbpLink)))
                }
            },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = Gold,
                contentColor = AdamBackground
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Открыть СБП", fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = "В приложении банка выберите перевод по СБП.",
            color = AdamText.copy(alpha = 0.6f),
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(22.dp))

        BezlikieCard()

        Spacer(Modifier.height(22.dp))

        SponsorsSection()

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun BezlikieShield(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val shield = Path().apply {
            moveTo(w * 0.5f, 0f)
            lineTo(w * 0.94f, h * 0.16f)
            lineTo(w * 0.94f, h * 0.5f)
            quadraticTo(w * 0.9f, h * 0.82f, w * 0.5f, h)
            quadraticTo(w * 0.1f, h * 0.82f, w * 0.06f, h * 0.5f)
            lineTo(w * 0.06f, h * 0.16f)
            close()
        }
        drawPath(shield, color = BezlikieGreen)
        val check = Path().apply {
            moveTo(w * 0.3f, h * 0.5f)
            lineTo(w * 0.45f, h * 0.65f)
            lineTo(w * 0.72f, h * 0.35f)
        }
        drawPath(
            check,
            color = BezlikieInk,
            style = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun BezlikieCard() {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF07100B))
            .border(
                width = 1.dp,
                color = BezlikieGreen.copy(alpha = 0.35f),
                shape = RoundedCornerShape(22.dp)
            )
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BezlikieShield(modifier = Modifier.size(42.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ПОМОЩЬ БЕЗЛИКИМ",
                    color = BezlikieGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Пожертвование Безликим",
                    color = AdamText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "«Безликие» — благотворительная платформа: проверенные сборы и отчёты. Поддержите обновление приложения, чтобы помощь доходила до тех, кто в ней нуждается.",
            color = AdamText.copy(alpha = 0.75f),
            fontSize = 13.sp
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(BezlikieGreen)
                .clickable { BezlikieSupport.open(context) }
                .padding(vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Пожертвовать",
                color = BezlikieInk,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "→",
                color = BezlikieInk,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Откроется приложение «Безликие», а если его нет — страница для скачивания.",
            color = AdamText.copy(alpha = 0.45f),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun SponsorsSection() {
    val context = LocalContext.current
    val sponsors = rememberSponsors()

    fun open(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "СПОНСОРЫ",
            color = Gold.copy(alpha = 0.9f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(AdamPanel)
                .padding(14.dp)
        ) {
            if (sponsors.isEmpty()) {
                Text(
                    text = "Пока нет спонсоров — станьте первым!",
                    color = AdamText.copy(alpha = 0.8f),
                    fontSize = 14.sp
                )
            } else {
                sponsors.forEach { sponsor ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("❤", color = Gold, fontSize = 16.sp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = sponsor.name,
                            color = AdamText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        sponsor.links.forEach { link ->
                            val iconRes = when {
                                link.title.contains("instagram", ignoreCase = true) -> R.drawable.ic_instagram
                                link.title.contains("whatsapp", ignoreCase = true) -> R.drawable.ic_whatsapp
                                else -> null
                            }
                            if (iconRes != null) {
                                Image(
                                    painter = painterResource(id = iconRes),
                                    contentDescription = link.title,
                                    modifier = Modifier
                                        .padding(start = 6.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable { open(link.url) }
                                )
                            } else {
                                Text(
                                    text = "↗",
                                    color = Gold,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .padding(start = 8.dp)
                                        .clip(CircleShape)
                                        .clickable { open(link.url) }
                                        .padding(4.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(AdamText.copy(alpha = 0.08f))
            )
            Spacer(Modifier.height(10.dp))

            Text(
                text = "Хотите стать спонсором? Напишите нам в Instagram или WhatsApp.",
                color = AdamText.copy(alpha = 0.6f),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun AboutScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val sponsors = rememberSponsors()
    val version = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.9"
    }
    var showFeatures by remember { mutableStateOf(false) }
    var showChanges by remember { mutableStateOf(false) }

    val features = listOf(
        "Время намаза и обратный отсчёт",
        "Время намаза без интернета",
        "Уведомления о намазе и азан",
        "Настоящий азан и дуа после него",
        "Напоминание о суре «Аль-Кахф» по пятницам",
        "Напоминания о праздниках и желательном посте",
        "Тасбих после намаза: 33 / 33 / 34",
        "Виджет с ближайшим намазом и хадисом дня",
        "Кнопка «Маршрут» до центральной мечети",
        "Прослушивание дуа и хадисов вслух",
        "Чтение аятов голосом шейха Мишари Аль-Афаси",
        "Кибла: компас и центральная мечеть",
        "Мусульманский календарь с праздниками",
        "Хадисы и избранное",
        "Дуа и зикр в хадисах с транскрипцией",
        "Сторис для Инстаграма",
        "Дуа из Корана и сунны с транскрипцией",
        "Тасбих",
        "Поддержка через СБП",
        "Помощь Безликим",
        "Спонсоры",
        "Настройки"
    )
    val changes = listOf(
        "Логотип вверху сторис вместо надписи «Яхья»",
        "Мужской голос озвучки хадисов и дуа, аяты читает шейх Мишари Аль-Афаси",
        "Определение города по геолокации, свои мечети и больше мечетей в городах",
        "Кнопка «Помощь Безликим» на экране «Поддержать» и в настройках",
        "Виджеты 2×2: обратный отсчёт до намаза и тасбих, экспорт и импорт данных",
        "Кнопка «Назад» возвращает на главный экран с временем намаза",
        "Выбор мечети для маршрута и новые мечети городов Ингушетии",
        "Виджет с намазом и хадисом дня, напоминания о праздниках и посте, тасбих после намаза",
        "Хадис о салавате в пятницу и напоминание",
        "Новое имя — Яхья",
        "Настройка компаса киблы",
        "Поделиться дуа и хадисом в любом мессенджере",
        "Компас киблы и адреса центральных мечетей",
        "Крупнее шрифт хадисов и аятов",
        "Сторис для Инстаграма с дуа и хадисами",
        "Ещё больше дуа: 21 дуа из Корана и сунны",
        "Арабский текст и транскрипция дуа и зикра в хадисах",
        "Мусульманский календарь с праздниками и хадисами",
        "Транскрипция каждого дуа",
        "Больше хадисов",
        "Напоминание о суре «Аль-Кахф» по пятницам в 9:00 и 10:30",
        "Новый азан",
        "Настоящий азан и дуа после азана",
        "Кнопка прослушивания дуа",
        "Время намаза без интернета",
        "Уведомления о намазе и звук азана",
        "Вкладка «Дуа» в нижней панели",
        "Раздел «Спонсоры» на экране «Поддержать»",
        "Ссылки Instagram и WhatsApp",
        "Экран «Поддержать» без номера СБП",
        "Настройки и избранное",
        "Интро при запуске",
        "Новая иконка"
    )
    val sponsorNames = sponsors
        .map { it.name }
        .filter { it.isNotBlank() }
        .joinToString(", ")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AdamBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "‹",
                color = Gold,
                fontSize = 28.sp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onClose() }
                    .padding(horizontal = 8.dp)
            )
            Text(
                "О Яхье",
                color = AdamText,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            Text(
                "Готово",
                color = Gold,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onClose() }
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            )
        }

        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(AdamPanel)
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("☪", color = Gold, fontSize = 44.sp)
            Spacer(Modifier.height(8.dp))
            Text("Яхья", color = AdamText, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text("Версия $version", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Яхья — мусульманский помощник: намаз, хадисы, дуа, тасбих, поддержка и спонсоры.",
                color = AdamText.copy(alpha = 0.75f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(AdamPanel)
        ) {
            AboutDisclosureRow("Что умеет", showFeatures) { showFeatures = !showFeatures }
            if (showFeatures) {
                AboutBulletList(features)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(1.dp)
                    .background(AdamText.copy(alpha = 0.08f))
            )
            AboutDisclosureRow("Список изменений", showChanges) { showChanges = !showChanges }
            if (showChanges) {
                AboutBulletList(changes)
            }
        }

        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(AdamPanel)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "СПАСИБО СПОНСОРАМ",
                color = Gold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (sponsorNames.isEmpty()) {
                    "Спасибо всем, кто поддерживает Яхью!"
                } else {
                    sponsorNames
                },
                color = AdamText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun AboutDisclosureRow(title: String, open: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            color = AdamText,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Text(
            if (open) "⌄" else "›",
            color = AdamText.copy(alpha = 0.6f),
            fontSize = 18.sp
        )
    }
}

@Composable
private fun AboutBulletList(items: List<String>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 14.dp)
    ) {
        items.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
            ) {
                Text("•", color = Gold, fontSize = 13.sp)
                Spacer(Modifier.width(8.dp))
                Text(item, color = AdamText.copy(alpha = 0.8f), fontSize = 12.sp)
            }
        }
    }
}

// MARK: - City picker

@Composable
private fun CityPickerDialog(
    current: PrayerCity,
    onSelect: (PrayerCity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("adam", Context.MODE_PRIVATE) }
    var autoCity by remember { mutableStateOf(prefs.getBoolean("auto_city", false)) }
    var status by remember { mutableStateOf<String?>(null) }
    var autoRequested by remember { mutableStateOf(false) }

    fun detectAndSelect() {
        status = "Определяю город…"
        CityLocator.nearestCity(context) { found ->
            if (found != null) {
                status = "Выбран ближайший город: ${found.name}"
                onSelect(found)
            } else {
                status = "Не удалось определить город. Включите геолокацию и попробуйте ещё раз."
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) {
            detectAndSelect()
        } else {
            if (autoRequested) {
                autoCity = false
                prefs.edit().putBoolean("auto_city", false).apply()
            }
            status = "Нет разрешения на геолокацию"
        }
        autoRequested = false
    }

    fun requestDetect(enableAuto: Boolean) {
        autoRequested = enableAuto
        if (CityLocator.hasPermission(context)) {
            detectAndSelect()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AdamPanel,
        titleContentColor = Gold,
        textContentColor = AdamText,
        title = { Text("Город для намаза") },
        text = {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(AdamBackground)
                        .clickable { requestDetect(enableAuto = false) }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("📍", fontSize = 15.sp)
                    Text(
                        text = "Определить мой город",
                        color = Gold,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Определять автоматически",
                            color = AdamText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "По геолокации при запуске",
                            color = AdamText.copy(alpha = 0.55f),
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = autoCity,
                        onCheckedChange = { enabled ->
                            autoCity = enabled
                            prefs.edit().putBoolean("auto_city", enabled).apply()
                            if (enabled) {
                                requestDetect(enableAuto = true)
                            } else {
                                status = null
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AdamBackground,
                            checkedTrackColor = Gold,
                            uncheckedThumbColor = AdamText.copy(alpha = 0.6f),
                            uncheckedTrackColor = AdamBackground
                        )
                    )
                }
                if (status != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = status.orEmpty(),
                        color = Gold.copy(alpha = 0.85f),
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(PrayerCities.all) { city ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelect(city) }
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = city.name,
                                color = if (city.id == current.id) Gold else AdamText,
                                modifier = Modifier.weight(1f)
                            )
                            if (city.id == current.id) {
                                Text("✓", color = Gold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Готово", color = Gold)
            }
        }
    )
}
