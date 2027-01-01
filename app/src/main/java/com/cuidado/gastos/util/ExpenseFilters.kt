package com.cuidado.gastos.util

import com.cuidado.gastos.data.local.ExpenseEntity
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

enum class FiltroFecha(val etiqueta: String) {
    TODO("Todo"),
    DIA("Hoy"),
    SEMANA("Esta semana"),
    MES("Este mes")
}

/** Filtros de la lista de gastos. parentId null y soloSinPadre false = todos los perfiles. */
data class FiltroGastos(
    val texto: String = "",
    val fecha: FiltroFecha = FiltroFecha.TODO,
    val categoryId: Long? = null,
    val parentId: Long? = null,
    val soloSinPadre: Boolean = false
)

/** Funciones puras de filtrado y totales (testeables sin Android). */
object ExpenseFilters {

    fun filtrar(
        gastos: List<ExpenseEntity>,
        filtro: FiltroGastos,
        ahora: Long = System.currentTimeMillis(),
        zona: ZoneId = ZoneId.systemDefault()
    ): List<ExpenseEntity> {
        val rango: Pair<Long, Long>? = when (filtro.fecha) {
            FiltroFecha.TODO -> null
            FiltroFecha.DIA -> DateUtils.dayRange(ahora, zona)
            FiltroFecha.SEMANA -> DateUtils.weekRange(ahora, zona)
            FiltroFecha.MES -> {
                val ym = YearMonth.from(Instant.ofEpochMilli(ahora).atZone(zona))
                DateUtils.monthRange(ym, zona)
            }
        }
        val consulta = filtro.texto.trim()
        return gastos
            .filter { gasto ->
                val cumpleFecha = rango == null || (gasto.date >= rango.first && gasto.date < rango.second)
                val cumpleCategoria = filtro.categoryId == null || gasto.categoryId == filtro.categoryId
                val cumplePerfil = when {
                    filtro.soloSinPadre -> gasto.parentId == null
                    filtro.parentId != null -> gasto.parentId == filtro.parentId
                    else -> true
                }
                val cumpleTexto = consulta.isEmpty() ||
                    gasto.description.contains(consulta, ignoreCase = true)
                cumpleFecha && cumpleCategoria && cumplePerfil && cumpleTexto
            }
            .sortedWith(compareByDescending<ExpenseEntity> { it.date }.thenByDescending { it.id })
    }

    fun total(gastos: List<ExpenseEntity>): Double =
        gastos.sumOf { it.amount }

    fun totalesPorCategoria(gastos: List<ExpenseEntity>): Map<Long, Double> =
        gastos.groupBy { it.categoryId }.mapValues { (_, lista) -> lista.sumOf { it.amount } }

    fun totalesPorPerfil(gastos: List<ExpenseEntity>): Map<Long?, Double> =
        gastos.groupBy { it.parentId }.mapValues { (_, lista) -> lista.sumOf { it.amount } }

    /** Totales de un mes calendario especifico. */
    fun gastosDelMes(
        gastos: List<ExpenseEntity>,
        yearMonth: YearMonth,
        zona: ZoneId = ZoneId.systemDefault()
    ): List<ExpenseEntity> {
        val (inicio, fin) = DateUtils.monthRange(yearMonth, zona)
        return gastos.filter { it.date >= inicio && it.date < fin }
    }
}
