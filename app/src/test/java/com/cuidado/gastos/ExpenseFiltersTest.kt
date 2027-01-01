package com.cuidado.gastos

import com.cuidado.gastos.data.local.ExpenseEntity
import com.cuidado.gastos.util.CurrencyUtils
import com.cuidado.gastos.util.DateUtils
import com.cuidado.gastos.util.ExpenseFilters
import com.cuidado.gastos.util.FiltroFecha
import com.cuidado.gastos.util.FiltroGastos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

class ExpenseFiltersTest {

    private val zona: ZoneId = ZoneId.of("America/Guayaquil")

    private fun ms(y: Int, m: Int, d: Int, h: Int = 10): Long =
        LocalDateTime.of(y, m, d, h, 0).atZone(zona).toInstant().toEpochMilli()

    private fun gasto(
        id: Long,
        monto: Double,
        fecha: Long,
        categoria: Long = 1L,
        perfil: Long? = 1L,
        descripcion: String = ""
    ) = ExpenseEntity(
        id = id,
        amount = monto,
        date = fecha,
        categoryId = categoria,
        description = descripcion,
        parentId = perfil
    )

    private val ahora = ms(2026, 12, 15, 12)
    private val gastos = listOf(
        gasto(1, 10.50, ms(2026, 12, 15), 1, 1, "Medicina gripe"),
        gasto(2, 20.00, ms(2026, 12, 14), 2, 2, "Consulta control"),
        gasto(3, 5.25, ms(2026, 12, 10), 1, null, "Transporte taxi"),
        gasto(4, 100.00, ms(2026, 11, 28), 3, 3, "Exámenes sangre"),
        gasto(5, 7.00, ms(2026, 2, 3), 4, 1, "Alimentación")
    )

    @Test
    fun totalGeneralYPorCategoriaYPorPerfil() {
        assertEquals(142.75, ExpenseFilters.total(gastos), 0.001)

        val porCategoria = ExpenseFilters.totalesPorCategoria(gastos)
        assertEquals(15.75, porCategoria[1L] ?: 0.0, 0.001)
        assertEquals(20.00, porCategoria[2L] ?: 0.0, 0.001)
        assertEquals(100.00, porCategoria[3L] ?: 0.0, 0.001)
        assertEquals(7.00, porCategoria[4L] ?: 0.0, 0.001)

        val porPerfil = ExpenseFilters.totalesPorPerfil(gastos)
        assertEquals(17.50, porPerfil[1L] ?: 0.0, 0.001)
        assertEquals(20.00, porPerfil[2L] ?: 0.0, 0.001)
        assertEquals(100.00, porPerfil[3L] ?: 0.0, 0.001)
        assertEquals(5.25, porPerfil[null] ?: 0.0, 0.001)
    }

    @Test
    fun filtroPorDiaSemanaMes() {
        val hoy = ExpenseFilters.filtrar(gastos, FiltroGastos(fecha = FiltroFecha.DIA), ahora, zona)
        assertEquals(listOf(1L), hoy.map { it.id })

        // Semana del lunes 14 al domingo 20 de diciembre de 2026: el gasto del 10/12 queda fuera.
        val semana = ExpenseFilters.filtrar(gastos, FiltroGastos(fecha = FiltroFecha.SEMANA), ahora, zona)
        assertEquals(listOf(1L, 2L), semana.map { it.id })

        val mes = ExpenseFilters.filtrar(gastos, FiltroGastos(fecha = FiltroFecha.MES), ahora, zona)
        assertEquals(listOf(1L, 2L, 3L), mes.map { it.id })

        val todo = ExpenseFilters.filtrar(gastos, FiltroGastos(fecha = FiltroFecha.TODO), ahora, zona)
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), todo.map { it.id })
    }

    @Test
    fun filtroPorCategoriaPerfilYTexto() {
        val porCategoria = ExpenseFilters.filtrar(
            gastos, FiltroGastos(categoryId = 1L), ahora, zona
        )
        assertEquals(listOf(1L, 3L), porCategoria.map { it.id })

        val porPerfil = ExpenseFilters.filtrar(
            gastos, FiltroGastos(parentId = 2L), ahora, zona
        )
        assertEquals(listOf(2L), porPerfil.map { it.id })

        val sinPerfil = ExpenseFilters.filtrar(
            gastos, FiltroGastos(soloSinPadre = true), ahora, zona
        )
        assertEquals(listOf(3L), sinPerfil.map { it.id })

        val porTexto = ExpenseFilters.filtrar(
            gastos, FiltroGastos(texto = "medic"), ahora, zona
        )
        assertEquals(listOf(1L), porTexto.map { it.id })

        val combinado = ExpenseFilters.filtrar(
            gastos,
            FiltroGastos(texto = "a", fecha = FiltroFecha.MES, categoryId = 2L, parentId = 2L),
            ahora,
            zona
        )
        assertEquals(listOf(2L), combinado.map { it.id })
    }

    @Test
    fun gastosDelMesRespetaLimitesDelMes() {
        val diciembre = ExpenseFilters.gastosDelMes(gastos, YearMonth.of(2026, 12), zona)
        assertEquals(listOf(1L, 2L, 3L), diciembre.map { it.id })
        assertEquals(35.75, ExpenseFilters.total(diciembre), 0.001)

        val noviembre = ExpenseFilters.gastosDelMes(gastos, YearMonth.of(2026, 11), zona)
        assertEquals(listOf(4L), noviembre.map { it.id })
    }

    @Test
    fun rangosDeFechaFuncionan() {
        val (inicioDia, finDia) = DateUtils.dayRange(ahora, zona)
        assertTrue(inicioDia <= ahora && ahora < finDia)

        val (inicioMes, finMes) = DateUtils.monthRange(YearMonth.of(2026, 12), zona)
        assertEquals(ms(2026, 12, 1, 0), inicioMes)
        assertEquals(ms(2027, 1, 1, 0), finMes)

        val (inicioSemana, finSemana) = DateUtils.weekRange(ahora, zona)
        assertEquals(ms(2026, 12, 14, 0), inicioSemana) // lunes 14 de diciembre de 2026
        assertEquals(ms(2026, 12, 21, 0), finSemana)
    }

    @Test
    fun conversionDatePickerConservaLaFechaLocal() {
        val local = ms(2026, 12, 15, 0)
        val utc = DateUtils.aDatePickerMillis(local, zona)
        assertEquals(local, DateUtils.desdeDatePickerMillis(utc, zona))
    }

    @Test
    fun monedaFormateaYParsea() {
        assertEquals("$1,234.50", CurrencyUtils.formatUsd(1234.5))
        assertEquals("$0.00", CurrencyUtils.formatUsd(0.0))
        assertEquals(12.5, CurrencyUtils.parseMonto("12.50") ?: 0.0, 0.001)
        assertEquals(12.5, CurrencyUtils.parseMonto("12,50") ?: 0.0, 0.001)
        assertEquals(1234.5, CurrencyUtils.parseMonto("$ 1,234.50") ?: 0.0, 0.001)
        assertNull(CurrencyUtils.parseMonto(""))
        assertNull(CurrencyUtils.parseMonto("abc"))
        assertNull(CurrencyUtils.parseMonto("0"))
        assertNull(CurrencyUtils.parseMonto("-5"))
    }
}
