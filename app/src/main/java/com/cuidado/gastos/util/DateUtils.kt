package com.cuidado.gastos.util

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

object DateUtils {

    private val localeEcuador = Locale("es", "EC")
    private val formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy", localeEcuador)
    private val formatoMes = DateTimeFormatter.ofPattern("MMMM yyyy", localeEcuador)

    fun zonaPorDefecto(): ZoneId = ZoneId.systemDefault()

    fun startOfDay(millis: Long, zona: ZoneId = zonaPorDefecto()): Long =
        Instant.ofEpochMilli(millis).atZone(zona).toLocalDate()
            .atStartOfDay(zona).toInstant().toEpochMilli()

    fun dayRange(millis: Long, zona: ZoneId = zonaPorDefecto()): Pair<Long, Long> {
        val dia = Instant.ofEpochMilli(millis).atZone(zona).toLocalDate()
        val inicio = dia.atStartOfDay(zona).toInstant().toEpochMilli()
        val fin = dia.plusDays(1).atStartOfDay(zona).toInstant().toEpochMilli()
        return inicio to fin
    }

    /** Semana de lunes a domingo. */
    fun weekRange(millis: Long, zona: ZoneId = zonaPorDefecto()): Pair<Long, Long> {
        val dia = Instant.ofEpochMilli(millis).atZone(zona).toLocalDate()
        val lunes = dia.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val inicio = lunes.atStartOfDay(zona).toInstant().toEpochMilli()
        val fin = lunes.plusDays(7).atStartOfDay(zona).toInstant().toEpochMilli()
        return inicio to fin
    }

    fun monthRange(yearMonth: YearMonth, zona: ZoneId = zonaPorDefecto()): Pair<Long, Long> {
        val inicio = yearMonth.atDay(1).atStartOfDay(zona).toInstant().toEpochMilli()
        val fin = yearMonth.plusMonths(1).atDay(1).atStartOfDay(zona).toInstant().toEpochMilli()
        return inicio to fin
    }

    fun monthRange(millis: Long, zona: ZoneId = zonaPorDefecto()): Pair<Long, Long> =
        monthRange(YearMonth.from(Instant.ofEpochMilli(millis).atZone(zona)), zona)

    fun formatDate(millis: Long, zona: ZoneId = zonaPorDefecto()): String =
        formatoFecha.format(Instant.ofEpochMilli(millis).atZone(zona).toLocalDate())

    fun formatMonth(yearMonth: YearMonth): String {
        val texto = formatoMes.format(yearMonth)
        return texto.replaceFirstChar { it.uppercase(localeEcuador) }
    }

    fun yearMonthOf(millis: Long, zona: ZoneId = zonaPorDefecto()): YearMonth =
        YearMonth.from(Instant.ofEpochMilli(millis).atZone(zona))

    /** Convierte la fecha local al valor UTC (mediodia UTC) que espera el DatePicker de Material 3. */
    fun aDatePickerMillis(localMillis: Long, zona: ZoneId = zonaPorDefecto()): Long {
        val fecha = Instant.ofEpochMilli(localMillis).atZone(zona).toLocalDate()
        return fecha.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }

    /** Convierte el valor UTC que devuelve el DatePicker a inicio del dia local. */
    fun desdeDatePickerMillis(utcMillis: Long, zona: ZoneId = zonaPorDefecto()): Long {
        val fecha = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
        return fecha.atStartOfDay(zona).toInstant().toEpochMilli()
    }

    fun localDate(millis: Long, zona: ZoneId = zonaPorDefecto()): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zona).toLocalDate()
}
