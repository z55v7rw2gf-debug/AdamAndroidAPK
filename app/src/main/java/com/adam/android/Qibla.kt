package com.adam.android

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CentralMosque(
    val name: String,
    val address: String,
    val city: String = ""
)

object QiblaInfo {

    private const val KAABA_LAT = 21.4225
    private const val KAABA_LON = 39.8262

    val mosquesByCity: Map<String, List<CentralMosque>> = mapOf(
        "nazran" to listOf(
            CentralMosque(
                "Центральная соборная мечеть им. Магомед-Басира Оздоева",
                "Ингушская ул., 18"
            ),
            CentralMosque(
                "Соборная мечеть им. Дени-Шейха Арсанова",
                "Центральный административный округ"
            ),
            CentralMosque("Соборная мечеть", "ул. Д. Могушкова, 37"),
            CentralMosque("Мечеть им. Магомеда Хаджи Костоева", "ул. 1-я линия"),
            CentralMosque("Мечеть", "ул. Магистральная, 3а")
        ),
        "magas" to listOf(
            CentralMosque(
                "Соборная мечеть «Сердце Кавказа»",
                "ул. Мочко Базоркина, 10а (21-й микрорайон)"
            ),
            CentralMosque("Мечеть", "ул. Кайсына Кулиева, 11")
        ),
        "karabulak" to listOf(
            CentralMosque("Центральная мечеть", "ул. Зязикова, 38А"),
            CentralMosque("Мечеть им. Магомеда-хаджи Тимурзиева", "1-й микрорайон"),
            CentralMosque("Мечеть", "ул. Х. Сампиева, 1А"),
            CentralMosque("Мечеть", "ул. Градусова, 179А"),
            CentralMosque("Мечеть", "ул. Саида Чахкиева, 5")
        ),
        "sunzha" to listOf(
            CentralMosque("Центральная мечеть", "ул. Дружбы, 1А"),
            CentralMosque("Мечеть им. Кунта-Хаджи Кишиева", "ул. Победы"),
            CentralMosque("Мечеть", "2-й Зелёный пер., 9"),
            CentralMosque("Мечеть", "ул. Горбачёва, 14"),
            CentralMosque("Мечеть", "ул. Суворова, 48")
        ),
        "malgobek" to listOf(
            CentralMosque(
                "Центральная соборная мечеть им. Пророка Мухаммада",
                "ул. Коригова, 06"
            ),
            CentralMosque("Мечеть", "Гвардейская ул."),
            CentralMosque("Мечеть", "ул. Нурадилова, 78"),
            CentralMosque("Мечеть", "ул. М.А. Оздоева, 46Г")
        ),
        "grozny" to listOf(
            CentralMosque("Мечеть «Сердце Чечни» им. Ахмата Кадырова", "проспект Хусейна Исаева, 90"),
            CentralMosque("Мечеть им. Дени-шейха Арсанова", "Таманская ул., пос. Черноречье"),
            CentralMosque("Мечеть", "ул. Жуковского, 14"),
            CentralMosque("Мечеть", "Краснофлотская ул., 1а"),
            CentralMosque("Мечеть", "Одесская ул., 61")
        ),
        "makhachkala" to listOf(
            CentralMosque("Центральная Джума-мечеть", "проспект Имама Шамиля, 31А")
        ),
        "nalchik" to listOf(
            CentralMosque("Республиканская соборная мечеть", "проспект Шогенцукова, 41")
        ),
        "vladikavkaz" to listOf(
            CentralMosque("Суннитская мечеть (мечеть Мухтарова)", "ул. Коцоева, 62")
        ),
        "moscow" to listOf(
            CentralMosque("Московская соборная мечеть", "Выползов пер., 7"),
            CentralMosque("Историческая мечеть", "Большая Татарская ул., 28, стр. 2"),
            CentralMosque("Мемориальная мечеть на Поклонной горе", "Минская ул., 2Б"),
            CentralMosque("Мечеть «Ярдям»", "ул. Хачатуряна, 8, к. 2"),
            CentralMosque("Мечеть «Аль-Кяусар»", "ул. Ясеневая, 48")
        ),
        "spb" to listOf(
            CentralMosque("Санкт-Петербургская соборная мечеть", "Кронверкский проспект, 7")
        ),
        "kazan" to listOf(
            CentralMosque("Мечеть Кул-Шариф", "территория Кремля, 13"),
            CentralMosque("Мечеть Аль-Марджани", "ул. Каюма Насыри, 17"),
            CentralMosque("Закабанная мечеть", "ул. Хади Такташа, 26"),
            CentralMosque("Апанаевская мечеть", "ул. Каюма Насыри, 27/29"),
            CentralMosque("Азимовская мечеть", "ул. Фаткуллина, 15"),
            CentralMosque("Мечеть «Ярдэм»", "ул. Серова, 4а"),
            CentralMosque("Мечеть «Гаиля»", "ул. Джаудата Файзи, 2")
        ),
        "ufa" to listOf(
            CentralMosque("Мечеть-медресе «Ляля-Тюльпан»", "ул. Комарова, 5")
        ),
        "ekb" to listOf(
            CentralMosque("Соборная мечеть «Мавлид»", "Воронежский пер., 34")
        ),
        "novosibirsk" to listOf(
            CentralMosque("Соборная мечеть", "ул. Красина, 58/1")
        ),
        "tyumen" to listOf(
            CentralMosque(
                "Тюменская соборная мечеть им. Умара ибн аль-Хаттаба",
                "ул. Жданова, 9"
            )
        )
    )

    fun mosques(cityId: String): List<CentralMosque> = mosquesByCity[cityId].orEmpty()

    fun mosque(cityId: String): CentralMosque? = mosques(cityId).firstOrNull()

    fun qiblaBearing(latitude: Double, longitude: Double): Float {
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val dLon = Math.toRadians(KAABA_LON - longitude)
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val deg = Math.toDegrees(kotlin.math.atan2(y, x))
        return ((deg + 360.0) % 360.0).toFloat()
    }
}

@Composable
private fun rememberHeading(): Float? {
    val context = LocalContext.current
    var heading by remember { mutableStateOf<Float?>(null) }

    DisposableEffect(Unit) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor = manager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometer = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometer = manager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        var gravity: FloatArray? = null
        var geomagnetic: FloatArray? = null

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        heading = ((deg + 360f) % 360f)
                    }
                    Sensor.TYPE_ACCELEROMETER -> gravity = event.values.clone()
                    Sensor.TYPE_MAGNETIC_FIELD -> geomagnetic = event.values.clone()
                }
                if (rotationSensor == null) {
                    val g = gravity
                    val m = geomagnetic
                    if (g != null && m != null && SensorManager.getRotationMatrix(rotationMatrix, null, g, m)) {
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        heading = ((deg + 360f) % 360f)
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        if (manager != null) {
            if (rotationSensor != null) {
                manager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
            } else if (accelerometer != null && magnetometer != null) {
                manager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
                manager.registerListener(listener, magnetometer, SensorManager.SENSOR_DELAY_UI)
            }
        }

        onDispose { manager?.unregisterListener(listener) }
    }

    return heading
}

@Composable
private fun CompassDial(heading: Float?, qiblaBearing: Float) {
    val h = heading ?: 0f
    val textMeasurer = rememberTextMeasurer()
    Box(
        modifier = Modifier.size(340.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(320.dp)
                .graphicsLayer { rotationZ = -h },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                drawCircle(color = AdamPanel, radius = r)
                drawCircle(
                    color = Gold.copy(alpha = 0.45f),
                    radius = r - 3.dp.toPx(),
                    style = Stroke(width = 3.dp.toPx())
                )
                for (i in 0 until 72) {
                    val angle = i * 5f
                    val rad = Math.toRadians(angle.toDouble())
                    val isMajor = i % 18 == 0
                    val isMid = i % 6 == 0
                    val len = if (isMajor) 24.dp.toPx() else if (isMid) 14.dp.toPx() else 8.dp.toPx()
                    val outer = r - 12.dp.toPx()
                    val sx = center.x + sin(rad).toFloat() * outer
                    val sy = center.y - cos(rad).toFloat() * outer
                    val ex = center.x + sin(rad).toFloat() * (outer - len)
                    val ey = center.y - cos(rad).toFloat() * (outer - len)
                    drawLine(
                        color = if (isMajor) Gold.copy(alpha = 0.9f) else AdamText.copy(alpha = 0.28f),
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = if (isMajor) 3.dp.toPx() else 2.dp.toPx()
                    )
                }
                for (deg in 0 until 360 step 30) {
                    val isMajor = deg % 90 == 0
                    val style = TextStyle(
                        color = if (isMajor) Gold else AdamText.copy(alpha = 0.55f),
                        fontSize = if (isMajor) 15.sp else 12.sp,
                        fontWeight = if (isMajor) FontWeight.Bold else FontWeight.Normal
                    )
                    val measured = textMeasurer.measure(deg.toString(), style)
                    val rad = Math.toRadians(deg.toDouble())
                    val radius = r - 44.dp.toPx()
                    val x = center.x + sin(rad).toFloat() * radius - measured.size.width / 2f
                    val y = center.y - cos(rad).toFloat() * radius - measured.size.height / 2f
                    drawText(measured, topLeft = Offset(x, y))
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = qiblaBearing - h }
        ) {
            val c = center
            val r = size.minDimension / 2f
            val tip = Offset(c.x, c.y - r * 0.60f)
            val left = Offset(c.x - r * 0.11f, c.y + r * 0.34f)
            val right = Offset(c.x + r * 0.11f, c.y + r * 0.34f)
            val notch = Offset(c.x, c.y + r * 0.16f)
            val needle = Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(left.x, left.y)
                lineTo(notch.x, notch.y)
                lineTo(right.x, right.y)
                close()
            }
            drawPath(needle, color = Gold)
            drawCircle(color = AdamPanel, radius = r * 0.10f)
            drawCircle(color = Gold, radius = r * 0.055f)
        }

        Canvas(modifier = Modifier.align(Alignment.TopCenter).size(26.dp)) {
            val marker = Path().apply {
                moveTo(size.width / 2f, size.height)
                lineTo(0f, 0f)
                lineTo(size.width, 0f)
                close()
            }
            drawPath(marker, color = Gold)
        }
    }
}

private fun openMosqueRoute(context: Context, mosque: CentralMosque, city: PrayerCity) {
    val query = Uri.encode("${mosque.name}, ${city.name}, ${mosque.address}")
    val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$query"))
    if (runCatching { context.startActivity(geo) }.isFailure) {
        runCatching {
            context.startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://maps.google.com/?q=$query")
                )
            )
        }
    }
}

@Composable
fun QiblaScreen(city: PrayerCity, onClose: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("adam", Context.MODE_PRIVATE) }
    var calibration by remember { mutableStateOf(prefs.getFloat("qibla_offset", 0f)) }

    fun updateCalibration(value: Float) {
        var normalized = value % 360f
        if (normalized > 180f) normalized -= 360f
        if (normalized < -180f) normalized += 360f
        calibration = normalized
        prefs.edit().putFloat("qibla_offset", normalized).apply()
    }

    val heading = rememberHeading()
    val qibla = QiblaInfo.qiblaBearing(city.latitude, city.longitude)
    val calibratedHeading = heading?.let { raw ->
        var value = (raw - calibration) % 360f
        if (value > 180f) value -= 360f
        if (value < -180f) value += 360f
        value
    }
    var customMosquesVersion by remember { mutableStateOf(0) }
    var remoteVersion by remember { mutableStateOf(0) }
    LaunchedEffect(city.id) {
        val updated = withContext(Dispatchers.IO) { MosqueStore.refresh(context) }
        if (updated) remoteVersion++
    }
    val builtInMosques = remember(city.id, remoteVersion) {
        MosqueStore.builtIn(context, city.id)
    }
    val customMosques = remember(city.id, customMosquesVersion) {
        MosqueStore.custom(context, city.id)
    }
    val mosques = remember(city.id, customMosquesVersion, remoteVersion) {
        MosqueStore.sortedForPicker(MosqueStore.all(context, city.id), city.name)
    }
    var selectedMosqueIndex by remember(city.id) {
        mutableStateOf(prefs.getInt("mosque_${city.id}", 0))
    }
    val safeMosqueIndex = selectedMosqueIndex.coerceIn(0, (mosques.size - 1).coerceAtLeast(0))
    var showMosquePicker by remember { mutableStateOf(false) }
    var showAddMosque by remember { mutableStateOf(false) }
    val mosque = mosques.getOrNull(safeMosqueIndex)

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
                "Кибла",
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

        Text(
            text = "Город: ${city.name}",
            color = Gold.copy(alpha = 0.9f),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(8.dp))

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CompassDial(heading = calibratedHeading, qiblaBearing = qibla)
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Направление киблы: ${qibla.roundToInt()}°",
            color = AdamText,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(6.dp))

        if (heading == null) {
            Text(
                text = "Компас на этом телефоне недоступен. Кибла — на ${qibla.roundToInt()}° по часовой стрелке от севера.",
                color = AdamText.copy(alpha = 0.7f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Text(
                text = "Держите телефон ровно и поворачивайтесь, пока стрелка не совпадёт с меткой сверху.",
                color = AdamText.copy(alpha = 0.7f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (mosque != null) {
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(AdamPanel)
                    .padding(16.dp)
            ) {
                Text(
                    text = "МЕЧЕТЬ ДЛЯ МАРШРУТА",
                    color = Gold.copy(alpha = 0.9f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = mosque.name,
                    color = AdamText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${mosque.city.ifBlank { city.name }}, ${mosque.address}",
                    color = AdamText.copy(alpha = 0.75f),
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Маршрут",
                        color = AdamBackground,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Gold)
                            .clickable { openMosqueRoute(context, mosque, city) }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                    if (mosques.isNotEmpty()) {
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        Text(
                            text = "Выбрать мечеть",
                            color = Gold,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(AdamBackground)
                                .clickable { showMosquePicker = true }
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(AdamPanel)
                .padding(16.dp)
        ) {
            Text(
                text = "НАСТРОЙКА КОМПАСА",
                color = Gold.copy(alpha = 0.9f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Если стрелка показывает неверно: встаньте лицом к кибле, держите телефон ровно и нажмите «Запомнить направление». Или поправьте стрелку кнопками.",
                color = AdamText.copy(alpha = 0.75f),
                fontSize = 12.sp
            )
            Spacer(Modifier.height(10.dp))
            if (heading != null) {
                Text(
                    text = "Запомнить направление",
                    color = AdamBackground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Gold)
                        .clickable { updateCalibration(heading - qibla) }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
                Spacer(Modifier.height(10.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "−5°",
                    color = Gold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { updateCalibration(calibration - 5f) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
                Text(
                    text = "−1°",
                    color = Gold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { updateCalibration(calibration - 1f) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Поправка: ${if (calibration >= 0f) "+" else ""}${calibration.roundToInt()}°",
                    color = AdamText.copy(alpha = 0.8f),
                    fontSize = 13.sp
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "+1°",
                    color = Gold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { updateCalibration(calibration + 1f) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
                Text(
                    text = "+5°",
                    color = Gold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { updateCalibration(calibration + 5f) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
            if (calibration != 0f) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Сбросить поправку",
                    color = Gold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { updateCalibration(0f) }
                        .padding(vertical = 6.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = "Точность компаса зависит от телефона. Если стрелка ведёт себя странно, несколько раз опишите телефоном «восьмёрку».",
            color = AdamText.copy(alpha = 0.45f),
            fontSize = 12.sp
        )
        Spacer(Modifier.height(24.dp))
    }

    if (showMosquePicker) {
        AlertDialog(
            onDismissRequest = { showMosquePicker = false },
            containerColor = AdamPanel,
            titleContentColor = Gold,
            textContentColor = AdamText,
            title = { Text("Выберите мечеть") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 430.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    mosques.forEachIndexed { index, item ->
                        val isCustom = customMosques.any {
                            it.name == item.name && it.address == item.address && it.city == item.city
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    selectedMosqueIndex = index
                                    prefs.edit().putInt("mosque_${city.id}", index).apply()
                                    showMosquePicker = false
                                }
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    color = if (index == safeMosqueIndex) Gold else AdamText,
                                    fontSize = 14.sp
                                )
                                if (item.address.isNotBlank()) {
                                    Text(
                                        text = item.address,
                                        color = AdamText.copy(alpha = 0.55f),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            if (index == safeMosqueIndex) {
                                Text(
                                    text = "✓",
                                    color = Gold,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                            if (isCustom) {
                                Text(
                                    text = "✕",
                                    color = AdamText.copy(alpha = 0.55f),
                                    fontSize = 14.sp,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            MosqueStore.remove(context, city.id, item)
                                            customMosquesVersion++
                                            if (selectedMosqueIndex == index) {
                                                selectedMosqueIndex = 0
                                                prefs.edit().putInt("mosque_${city.id}", 0).apply()
                                            } else if (selectedMosqueIndex > index) {
                                                selectedMosqueIndex -= 1
                                                prefs.edit().putInt(
                                                    "mosque_${city.id}",
                                                    selectedMosqueIndex
                                                ).apply()
                                            }
                                        }
                                        .padding(start = 8.dp, top = 4.dp, bottom = 4.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(AdamBackground)
                            .clickable {
                                showMosquePicker = false
                                showAddMosque = true
                            }
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("＋", color = Gold, fontSize = 16.sp)
                        Text(
                            text = "Добавить свою мечеть",
                            color = Gold,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMosquePicker = false }) {
                    Text("Готово", color = Gold)
                }
            }
        )
    }

    if (showAddMosque) {
        var newCity by remember { mutableStateOf(city.name) }
        var newName by remember { mutableStateOf("") }
        var newAddress by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddMosque = false },
            containerColor = AdamPanel,
            titleContentColor = Gold,
            textContentColor = AdamText,
            title = { Text("Своя мечеть") },
            text = {
                Column {
                    Text(
                        text = "Город или село",
                        color = AdamText.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    TextField(
                        value = newCity,
                        onValueChange = { newCity = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = AdamBackground,
                            unfocusedContainerColor = AdamBackground,
                            disabledContainerColor = AdamBackground,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                            focusedTextColor = AdamText,
                            unfocusedTextColor = AdamText,
                            cursorColor = Gold
                        )
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Название мечети",
                        color = AdamText.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    TextField(
                        value = newName,
                        onValueChange = { newName = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = AdamBackground,
                            unfocusedContainerColor = AdamBackground,
                            disabledContainerColor = AdamBackground,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                            focusedTextColor = AdamText,
                            unfocusedTextColor = AdamText,
                            cursorColor = Gold
                        )
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Адрес (город, улица, дом)",
                        color = AdamText.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    TextField(
                        value = newAddress,
                        onValueChange = { newAddress = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = AdamBackground,
                            unfocusedContainerColor = AdamBackground,
                            disabledContainerColor = AdamBackground,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                            focusedTextColor = AdamText,
                            unfocusedTextColor = AdamText,
                            cursorColor = Gold
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cityText = newCity.trim().ifBlank { city.name }
                        val name = newName.trim()
                        val address = newAddress.trim()
                        if (name.isNotBlank()) {
                            val newIndex = mosques.size
                            MosqueStore.add(context, city.id, cityText, name, address)
                            Thread { MosqueStore.submit(context.applicationContext, cityText, name, address) }.start()
                            customMosquesVersion++
                            selectedMosqueIndex = newIndex
                            prefs.edit().putInt("mosque_${city.id}", newIndex).apply()
                            showAddMosque = false
                        }
                    }
                ) {
                    Text("Сохранить", color = Gold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddMosque = false }) {
                    Text("Отмена", color = AdamText.copy(alpha = 0.7f))
                }
            }
        )
    }
}
