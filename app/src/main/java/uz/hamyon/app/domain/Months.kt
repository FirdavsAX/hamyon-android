package uz.hamyon.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

object Months {
    fun startMillis(ym: YearMonth, zone: ZoneId = ZoneId.systemDefault()): Long =
        ym.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()

    /** Exclusive end. */
    fun endMillis(ym: YearMonth, zone: ZoneId = ZoneId.systemDefault()): Long =
        ym.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()

    fun toDate(millis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    fun yearMonth(millis: Long, zone: ZoneId = ZoneId.systemDefault()): YearMonth =
        YearMonth.from(toDate(millis, zone))
}
