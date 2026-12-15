package dev.ikna.data.repo

import java.time.LocalDate
import java.time.ZoneId

/** Today's due/overdue cards and six more local study days. */
internal class StudyForecast(today: LocalDate, zone: ZoneId, dayStartHour: Int) {
    private val counts = IntArray(7)
    private val dayEnds = LongArray(counts.size) { offset ->
        today.plusDays(offset + 1L).atTime(dayStartHour, 0).atZone(zone).toInstant().toEpochMilli()
    }

    fun add(dueAt: Long) {
        for (day in dayEnds.indices) {
            if (dueAt < dayEnds[day]) {
                counts[day]++
                return
            }
        }
    }

    fun toList(): List<Int> = counts.toList()
}
