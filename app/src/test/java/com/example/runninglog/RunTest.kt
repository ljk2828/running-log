package com.example.runninglog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

class RunTest {
    private val today = LocalDate.parse("2026-12-08") // 화요일

    @Test fun parsesClockAndPace() {
        assertEquals(1870, parseClock("31:10"))
        assertEquals(3723, parseClock("1:02:03"))
        assertEquals(359, parsePace("5'59\""))
        assertEquals(359, parsePace("5:59 /km"))
        listOf("", "31", "5:75", "a:10", "-1:30", "0:00").forEach { assertNull(it, parseClock(it)) }
    }

    @Test fun keepsMissingValuesEmpty() {
        val run = Draft(date = "2026-12-07", distance = "5.2").toRun(today)
        assertNull(run.durationSec)
        assertNull(run.paceSec)
        assertNull(run.heartRate)
        assertNull(run.cadence)
        assertEquals("", run.toDraft().pace)
    }

    @Test fun rejectsBadInput() {
        val ok = Draft(date = "2026-12-07", distance = "5.2")
        listOf(
            ok.copy(date = ""), ok.copy(date = "2026-12-09"), ok.copy(distance = ""),
            ok.copy(distance = "0"), ok.copy(distance = "NaN"), ok.copy(duration = "abc"),
            ok.copy(heartRate = "999"),
        ).forEach { assertThrows(IllegalArgumentException::class.java) { it.toRun(today) } }
    }

    @Test fun groupsByMondayWeek() {
        fun run(date: String, km: Double, duration: Int? = null, pace: Int? = null) =
            Run(date = LocalDate.parse(date), distanceKm = km, durationSec = duration, paceSec = pace)
        val weeks = weeklyStats(
            listOf(
                run("2026-12-07", 5.0, duration = 1800), // 월요일: 이번 주
                run("2026-12-06", 3.0, pace = 400),      // 일요일: 지난주
                run("2026-11-30", 2.0),                  // 월요일: 지난주, 페이스 계산 제외
            ),
            today,
        )
        assertEquals(6, weeks.size)
        assertEquals(LocalDate.parse("2026-12-07"), weeks.last().start)
        assertEquals(5.0, weeks.last().distanceKm, 0.001)
        assertEquals(360, weeks.last().paceSec)
        assertEquals(5.0, weeks[4].distanceKm, 0.001)
        assertEquals(400, weeks[4].paceSec)
        assertNull(weeks.first().paceSec)
    }
}
