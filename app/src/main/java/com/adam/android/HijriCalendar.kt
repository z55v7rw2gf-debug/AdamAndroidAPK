package com.adam.android

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.temporal.ChronoField

private val HolidayRed = Color(0xFFE06C6C)

private val hijriMonths = listOf(
    "Мухаррам",
    "Сафар",
    "Раби аль-авваль",
    "Раби ас-сани",
    "Джумада аль-уля",
    "Джумада ас-сания",
    "Раджаб",
    "Шаабан",
    "Рамадан",
    "Шавваль",
    "Зуль-Када",
    "Зуль-Хиджа"
)

private val gregorianMonths = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря"
)

private fun hijriMonthName(month: Int): String = hijriMonths.getOrElse(month - 1) { "" }

private fun gregorianMonthName(month: Int): String = gregorianMonths.getOrElse(month - 1) { "" }

data class IslamicHoliday(
    val month: Int,
    val day: Int,
    val title: String,
    val description: String,
    val hadith: String?
)

object IslamicHolidays {

    private val items = listOf(
        IslamicHoliday(
            month = 1,
            day = 1,
            title = "Новый год по Хиджре",
            description = "Начало нового года исламского лунного календаря. От него ведётся летоисчисление от переселения (хиджры) Пророка Мухаммада ﷺ из Мекки в Медину. Это памятная дата, а не праздник с гуляниями: лучше всего отметить её постом, молитвой и добрыми делами.",
            hadith = "Лучший пост после Рамадана — пост в месяце Аллаха, Мухарраме. (Муслим)"
        ),
        IslamicHoliday(
            month = 1,
            day = 10,
            title = "День Ашура",
            description = "Десятый день Мухаррама. В этот день пророк Муса (Моисей) и его народ были спасены от Фараона, и Пророк ﷺ постился в этот день. Желательно поститься 9 и 10 Мухаррама.",
            hadith = "Пост в день Ашура искупляет грехи прошедшего года. (Муслим) Пророк ﷺ также сказал: «Если я доживу до следующего года, то обязательно буду поститься и в девятый день». (Муслим)"
        ),
        IslamicHoliday(
            month = 3,
            day = 12,
            title = "Мавлид ан-Наби",
            description = "Двенадцатое Раби аль-авваль — день рождения Пророка Мухаммада ﷺ. В этот день читают салаваты, рассказывают о его жизни и совершают добрые дела. Часть учёных считает его памятной датой, а не обязательным праздником.",
            hadith = "Когда Пророка ﷺ спросили о посте в понедельник, он сказал: «В этот день я родился и в этот день мне было ниспослано [откровение]». (Муслим)"
        ),
        IslamicHoliday(
            month = 7,
            day = 27,
            title = "Ночь Исра и Мирадж",
            description = "Ночь перенесения и вознесения Пророка ﷺ: из Заповедной мечети в Мекке он был перенесён в Иерусалим и вознесён на небеса. В эту ночь были предписаны пять ежедневных намазов. Ночь проводят в молитве и поминании Аллаха.",
            hadith = "В ночь Исра и Мирадж намазы были предписаны пятьдесят раз, а затем облегчены до пяти с наградой за пятьдесят. (Аль-Бухари, Муслим)"
        ),
        IslamicHoliday(
            month = 8,
            day = 15,
            title = "Ночь Бараат (середина Шаабана)",
            description = "Ночь на пятнадцатое Шаабана. Мусульмане проводят её в молитве, покаянии и просьбе о прощении. Достоверность некоторых хадисов об этой ночи учёные оценивают по-разному, поэтому её отмечают скромно.",
            hadith = "Пророк ﷺ сказал: «Аллах смотрит на Своих рабов в ночь на середину Шаабана и прощает им, кроме многобожника и того, кто держит злобу». (Ибн Маджа)"
        ),
        IslamicHoliday(
            month = 9,
            day = 1,
            title = "Начало Рамадана",
            description = "Первый день месяца Рамадан — месяца обязательного поста, Корана и ночных молитв. Пост длится весь месяц от рассвета до заката.",
            hadith = "Кто постится в Рамадан с верой и надеждой на награду Аллаха, тому будут прощены его прежние грехи. (Аль-Бухари, Муслим)"
        ),
        IslamicHoliday(
            month = 9,
            day = 27,
            title = "Ночь Предопределения (Ляйлятуль-Кадр)",
            description = "Ночь Предопределения, которую ищут в последних десяти ночах Рамадана; чаще всего её отмечают в ночь на 27 Рамадана. Она лучше тысячи месяцев.",
            hadith = "Кто выстаивает молитвы в Ночь Предопределения с верой и надеждой на награду Аллаха, тому будут прощены его прежние грехи. (Аль-Бухари, Муслим)"
        ),
        IslamicHoliday(
            month = 10,
            day = 1,
            title = "Ид аль-Фитр (Ураза-байрам)",
            description = "Праздник разговения в честь окончания Рамадана. Совершается праздничный намаз, выплачивается милостыня разговения (закят аль-фитр), мусульмане поздравляют друг друга и помогают нуждающимся.",
            hadith = "Когда Пророк ﷺ приехал в Медину, у её жителей было два праздника для игр. Он сказал: «Аллах заменил их вам двумя лучшими: Днём Фитра и Днём Адха». (Абу Дауд)"
        ),
        IslamicHoliday(
            month = 12,
            day = 9,
            title = "День Арафата",
            description = "Девятый день Зуль-Хиджа. В этот день паломники в хадже стоят на горе Арафат. Для остальных мусульман это день поста и мольбы.",
            hadith = "Пост в день Арафата искупляет грехи прошлого и следующего года. (Муслим)"
        ),
        IslamicHoliday(
            month = 12,
            day = 10,
            title = "Ид аль-Адха (Курбан-байрам)",
            description = "Праздник жертвоприношения и завершения хаджа. Совершается праздничный намаз и приносится в жертву животное в память о покорности пророка Ибрахима (Авраама). Мясо раздаётся бедным, родным и соседям.",
            hadith = "Величайшие дни — День жертвоприношения и дни Ташрика. (Абу Дауд)"
        ),
        IslamicHoliday(
            month = 12,
            day = 11,
            title = "Дни Ташрика",
            description = "11, 12 и 13 Зуль-Хиджа — дни после Курбан-байрама. В эти дни продолжают жертвоприношения и поминают Аллаха; пост в дни Ташрика не держат.",
            hadith = "Дни Ташрика — дни еды, питья и поминания Аллаха. (Муслим)"
        ),
        IslamicHoliday(
            month = 12,
            day = 12,
            title = "Дни Ташрика",
            description = "11, 12 и 13 Зуль-Хиджа — дни после Курбан-байрама. В эти дни продолжают жертвоприношения и поминают Аллаха; пост в дни Ташрика не держат.",
            hadith = "Дни Ташрика — дни еды, питья и поминания Аллаха. (Муслим)"
        ),
        IslamicHoliday(
            month = 12,
            day = 13,
            title = "Дни Ташрика",
            description = "11, 12 и 13 Зуль-Хиджа — дни после Курбан-байрама. В эти дни продолжают жертвоприношения и поминают Аллаха; пост в дни Ташрика не держат.",
            hadith = "Дни Ташрика — дни еды, питья и поминания Аллаха. (Муслим)"
        )
    )

    fun forDay(month: Int, day: Int): IslamicHoliday? =
        items.firstOrNull { it.month == month && it.day == day }

    fun all(): List<IslamicHoliday> = items

    fun gregorianDate(hijriYear: Int, month: Int, day: Int): LocalDate? =
        runCatching {
            LocalDate.from(HijrahChronology.INSTANCE.date(hijriYear, month, day))
        }.getOrNull()
}

private data class CalendarDay(
    val day: Int,
    val date: LocalDate,
    val weekday: Int
)

@Composable
fun HijriCalendarScreen(onClose: () -> Unit) {
    val today = remember { LocalDate.now() }
    val todayHijri = remember(today) {
        runCatching {
            val hijri = HijrahChronology.INSTANCE.date(today)
            Triple(
                hijri.get(ChronoField.YEAR),
                hijri.get(ChronoField.MONTH_OF_YEAR),
                hijri.get(ChronoField.DAY_OF_MONTH)
            )
        }.getOrNull()
    }
    var year by remember { mutableStateOf(todayHijri?.first ?: 1447) }
    var month by remember { mutableStateOf(todayHijri?.second ?: 1) }
    var selectedDay by remember { mutableStateOf<Int?>(null) }

    fun shiftMonth(delta: Int) {
        var newMonth = month + delta
        var newYear = year
        if (newMonth < 1) {
            newMonth = 12
            newYear -= 1
        } else if (newMonth > 12) {
            newMonth = 1
            newYear += 1
        }
        month = newMonth
        year = newYear
        selectedDay = null
    }

    val days = remember(year, month) {
        runCatching {
            val chronology = HijrahChronology.INSTANCE
            val first = chronology.date(year, month, 1)
            val length = first.lengthOfMonth()
            List(length) { index ->
                val date = LocalDate.from(chronology.date(year, month, index + 1))
                CalendarDay(day = index + 1, date = date, weekday = date.dayOfWeek.value)
            }
        }.getOrDefault(emptyList())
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
                "Мусульманский календарь",
                color = AdamText,
                fontSize = 18.sp,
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "‹",
                color = Gold,
                fontSize = 26.sp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { shiftMonth(-1) }
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${hijriMonthName(month)} $year",
                    color = AdamText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "по хиджре",
                    color = AdamText.copy(alpha = 0.5f),
                    fontSize = 11.sp
                )
            }
            Text(
                "›",
                color = Gold,
                fontSize = 26.sp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { shiftMonth(1) }
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(AdamPanel)
                .padding(horizontal = 6.dp, vertical = 10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { label ->
                    Text(
                        text = label,
                        color = AdamText.copy(alpha = 0.45f),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            val leading = days.firstOrNull()?.weekday?.minus(1) ?: 0
            val cells: List<CalendarDay?> = List(leading) { null } + days
            cells.chunked(7).forEach { rowCells ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    rowCells.forEach { cell ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (cell != null) {
                                val holiday = IslamicHolidays.forDay(month, cell.day)
                                val isToday = cell.date == today
                                val isSelected = selectedDay == cell.day
                                Column(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isSelected) Gold.copy(alpha = 0.18f) else Color.Transparent
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isToday) Gold.copy(alpha = 0.7f) else Color.Transparent,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedDay = cell.day },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = cell.day.toString(),
                                        color = when {
                                            holiday != null -> HolidayRed
                                            isToday -> Gold
                                            else -> AdamText.copy(alpha = 0.85f)
                                        },
                                        fontSize = 14.sp,
                                        fontWeight = if (holiday != null || isToday) {
                                            FontWeight.SemiBold
                                        } else {
                                            FontWeight.Normal
                                        }
                                    )
                                    Text(
                                        text = cell.date.dayOfMonth.toString(),
                                        color = AdamText.copy(alpha = 0.35f),
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                    }
                    repeat(7 - rowCells.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        val chosenDay = days.firstOrNull { it.day == selectedDay }
        if (chosenDay != null) {
            val holiday = IslamicHolidays.forDay(month, chosenDay.day)
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(AdamPanel)
                    .padding(16.dp)
            ) {
                Text(
                    text = "${chosenDay.day} ${hijriMonthName(month)} $year г. по хиджре",
                    color = Gold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${chosenDay.date.dayOfMonth} ${gregorianMonthName(chosenDay.date.monthValue)} ${chosenDay.date.year}",
                    color = AdamText.copy(alpha = 0.5f),
                    fontSize = 11.sp
                )
                if (holiday != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = holiday.title,
                        color = HolidayRed,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = holiday.description,
                        color = AdamText.copy(alpha = 0.88f),
                        fontSize = 13.sp
                    )
                    if (!holiday.hadith.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(AdamBackground)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "ХАДИС",
                                color = Gold.copy(alpha = 0.9f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = holiday.hadith.orEmpty(),
                                color = AdamText.copy(alpha = 0.85f),
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = "Красным отмечены праздники и памятные дни. Даты по хиджре могут отличаться на день в зависимости от определения новолуния.",
            color = AdamText.copy(alpha = 0.45f),
            fontSize = 11.sp
        )
        Spacer(Modifier.height(24.dp))
    }
}
