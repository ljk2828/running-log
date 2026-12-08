package com.example.runninglog

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

/** 저장된 러닝 기록. 사진에 없던 값은 null이다. */
data class Run(
    val id: Long = 0,
    val date: LocalDate,
    val distanceKm: Double,
    val durationSec: Int? = null,
    val paceSec: Int? = null,
    val heartRate: Int? = null,
    val cadence: Int? = null,
)

/** 확인/수정 화면의 입력값. 빈 문자열은 "없음"이다. */
data class Draft(
    val id: Long = 0,
    val date: String = "",
    val distance: String = "",
    val duration: String = "",
    val pace: String = "",
    val heartRate: String = "",
    val cadence: String = "",
)

/** "31:10" 또는 "1:02:03" → 초. 형식이 틀리면 null. */
fun parseClock(text: String): Int? {
    val parts = text.trim().split(":")
    if (parts.size !in 2..3) return null
    val numbers = parts.map { part ->
        if (part.isEmpty() || part.length > 3 || !part.all { it in '0'..'9' }) return null
        part.toInt()
    }
    if (numbers.drop(1).any { it > 59 }) return null
    return numbers.fold(0) { total, n -> total * 60 + n }.takeIf { it > 0 }
}

/** 페이스는 5'59", 5:59, 5'59"/km 를 모두 받는다. */
fun parsePace(text: String): Int? = parseClock(
    text.trim().removeSuffix("/km").trim()
        .replace('’', ':').replace('′', ':').replace('\'', ':')
        .replace("\"", "").replace("”", "").replace("″", "")
)

fun formatClock(sec: Int): String =
    if (sec >= 3600) String.format(Locale.US, "%d:%02d:%02d", sec / 3600, sec / 60 % 60, sec % 60)
    else String.format(Locale.US, "%d:%02d", sec / 60, sec % 60)

fun formatPace(sec: Int): String = String.format(Locale.US, "%d'%02d\"", sec / 60, sec % 60)

fun formatKm(km: Double): String =
    String.format(Locale.US, "%.2f", km).trimEnd('0').trimEnd('.')

fun Run.toDraft() = Draft(
    id = id,
    date = date.toString(),
    distance = formatKm(distanceKm),
    duration = durationSec?.let(::formatClock).orEmpty(),
    pace = paceSec?.let(::formatPace).orEmpty(),
    heartRate = heartRate?.toString().orEmpty(),
    cadence = cadence?.toString().orEmpty(),
)

/** 입력값을 검사한다. 문제가 있으면 IllegalArgumentException(사용자에게 보일 문구). */
fun Draft.toRun(today: LocalDate): Run {
    val day = runCatching { LocalDate.parse(date.trim()) }.getOrNull()
    require(day != null) { "날짜를 2026-12-07 형식으로 입력해 주세요." }
    require(!day.isAfter(today)) { "날짜가 오늘보다 뒤입니다." }
    val km = distance.trim().toDoubleOrNull()
    require(km != null && km > 0 && km < 500) { "거리(km)를 숫자로 입력해 주세요." }

    fun <T : Any> optional(text: String, message: String, parse: (String) -> T?): T? =
        if (text.isBlank()) null else requireNotNull(parse(text)) { message }

    return Run(
        id = id,
        date = day,
        distanceKm = km,
        durationSec = optional(duration, "시간은 31:10 또는 1:02:03 형식입니다.", ::parseClock),
        paceSec = optional(pace, "페이스는 5'59\" 또는 5:59 형식입니다.", ::parsePace),
        heartRate = optional(heartRate, "평균 심박은 30~250 사이 숫자입니다.") { s ->
            s.trim().toIntOrNull()?.takeIf { it in 30..250 }
        },
        cadence = optional(cadence, "케이던스는 30~300 사이 숫자입니다.") { s ->
            s.trim().toIntOrNull()?.takeIf { it in 30..300 }
        },
    )
}

/** 월요일에 시작하는 한 주의 합계. */
data class Week(val start: LocalDate, val distanceKm: Double, val paceSec: Int?, val count: Int)

fun weekStart(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/**
 * 이번 주를 포함한 최근 [count]주를 오래된 순서로 돌려준다.
 * 평균 페이스 = 총 시간 ÷ 총 거리. 시간이 없는 기록은 페이스×거리로 대신하고, 둘 다 없으면 페이스 계산에서 뺀다.
 */
fun weeklyStats(runs: List<Run>, today: LocalDate, count: Int = 6): List<Week> {
    val byWeek = runs.groupBy { weekStart(it.date) }
    return (count - 1 downTo 0).map { back ->
        val start = weekStart(today).minusWeeks(back.toLong())
        val inWeek = byWeek[start].orEmpty()
        val timed = inWeek.mapNotNull { run ->
            val seconds = run.durationSec?.toDouble() ?: run.paceSec?.let { it * run.distanceKm }
            seconds?.let { it to run.distanceKm }
        }
        val pace = if (timed.isEmpty()) null else (timed.sumOf { it.first } / timed.sumOf { it.second }).roundToInt()
        Week(start, inWeek.sumOf { it.distanceKm }, pace, inWeek.size)
    }
}
