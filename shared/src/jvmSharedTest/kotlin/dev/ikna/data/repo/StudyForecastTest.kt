package dev.ikna.data.repo

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class StudyForecastTest {
    private val berlin = ZoneId.of("Europe/Berlin")

    private fun forecast(date: String, vararg times: String, hour: Int = 4): List<Int> {
        val forecast = StudyForecast(LocalDate.parse(date), berlin, hour)
        times.forEach { forecast.add(ZonedDateTime.parse(it + "[Europe/Berlin]").toInstant().toEpochMilli()) }
        return forecast.toList()
    }

    @Test
    fun springCardsUseTheLocalDate() {
        assertEquals(listOf(0, 0, 1, 0, 0, 0, 0),
            forecast("2026-03-27", "2026-03-29T04:30+02:00"))
    }

    @Test
    fun fallCardBeforeFourStaysInThePreviousStudyDay() {
        assertEquals(listOf(0, 1, 0, 0, 0, 0, 0),
            forecast("2026-10-23", "2026-10-25T03:30+01:00"))
    }

    @Test
    fun lastDayIncludesCardsBeforeTheNextLocalBoundary() {
        assertEquals(listOf(0, 0, 0, 0, 0, 0, 1),
            forecast("2026-10-19", "2026-10-26T03:30+01:00", "2026-10-26T04:00+01:00"))
    }

    @Test
    fun firstDayOutsideTheWeekIsExcluded() {
        assertEquals(List(7) { 0 }, forecast("2026-03-23", "2026-03-30T04:00+02:00"))
    }

    @Test
    fun overdueAndTodayStayTogetherAndConfiguredCutoffIsInclusive() {
        assertEquals(listOf(2, 1, 0, 0, 0, 0, 0), forecast(
            "2026-02-01", "2026-01-30T19:00+01:00", "2026-02-02T05:59+01:00",
            "2026-02-02T06:00+01:00", hour = 6,
        ))
    }
}
