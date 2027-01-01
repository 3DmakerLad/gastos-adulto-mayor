package com.cuidado.gastos.ui.reports

import com.cuidado.gastos.data.local.ExpenseEntity
import com.cuidado.gastos.util.DateUtils
import com.cuidado.gastos.util.ExpenseFilters
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Texto para el campo "Quién pagó": la app aún no registra ese dato, no se inventa ni se migra la BD. */
const val QUIEN_PAGO_NO_REGISTRADO = "No registrado"

/** Nombre que se muestra para gastos sin perfil (parentId nulo). */
const val PERFIL_SIN_ASIGNAR = "Sin asignar"

/** Nombre de respaldo cuando el categoryId no existe en el mapa de categorías. */
const val CATEGORIA_SIN_NOMBRE = "Sin categoría"

/** Fila agregada (categoría o perfil) con su total y su porcentaje sobre el total del período. */
data class TotalPorcentaje(
    val nombre: String,
    val total: Double,
    val porcentaje: Double
)

/** Un gasto listo para imprimirse en la tabla de detalle. */
data class ItemDetalleGasto(
    val id: Long,
    val fechaMillis: Long,
    val fechaTexto: String,
    val categoria: String,
    val perfil: String,
    val descripcion: String,
    val monto: Double,
    val quienPago: String = QUIEN_PAGO_NO_REGISTRADO
)

/** Filtros aplicados al reporte; hoy el único filtro real es el mes seleccionado. */
data class FiltrosReporte(
    val periodo: String = "",
    val categorias: String = "Todas las categorías",
    val perfiles: String = "Todos los perfiles"
) {
    fun resumen(): String =
        "Período: $periodo · Categorías: $categorias · Perfiles: $perfiles"
}

/** Datos ya calculados que necesita el PDF detallado (no consulta Room ni Android). */
data class ReporteDetalladoData(
    val year: Int,
    val month: Int,
    val mesEtiqueta: String,
    val fechaDesde: Long,
    val fechaHasta: Long,
    val periodoTexto: String,
    val generadoEn: Long,
    val generadoTexto: String,
    val filtros: FiltrosReporte,
    val total: Double,
    val cantidadGastos: Int,
    val promedioPorGasto: Double,
    val categoriaMayor: TotalPorcentaje?,
    val porCategoria: List<TotalPorcentaje>,
    val porPerfil: List<TotalPorcentaje>,
    val gastos: List<ItemDetalleGasto>,
    val nombreArchivo: String
) {
    companion object {
        fun vacio(
            yearMonth: YearMonth = YearMonth.now(),
            generadoEn: Long = System.currentTimeMillis(),
            zona: ZoneId = ZoneId.systemDefault()
        ): ReporteDetalladoData = DetalleReporteBuilder.construir(
            gastos = emptyList(),
            categorias = emptyMap(),
            perfiles = emptyMap(),
            yearMonth = yearMonth,
            generadoEn = generadoEn,
            zona = zona
        )
    }
}

/** Calcula el reporte detallado (totales, porcentajes, período, nombres y orden) sin dependencias de Android. */
object DetalleReporteBuilder {

    private val localeEcuador = Locale("es", "EC")
    private val formatoFecha: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", localeEcuador)
    private val formatoFechaHora: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", localeEcuador)
    private val formatoArchivo: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmm", Locale.US)

    /** reporte_gastos_YYYY-MM-DD_HHMM.pdf usando la hora local del dispositivo. */
    fun nombreArchivo(generadoEn: Long, zona: ZoneId = ZoneId.systemDefault()): String =
        "reporte_gastos_${formatoArchivo.format(Instant.ofEpochMilli(generadoEn).atZone(zona))}.pdf"

    fun formatearFechaHora(millis: Long, zona: ZoneId = ZoneId.systemDefault()): String =
        formatoFechaHora.format(Instant.ofEpochMilli(millis).atZone(zona))

    fun porcentaje(parte: Double, total: Double): Double =
        if (total > 0.0) parte / total * 100.0 else 0.0

    /** Devuelve una copia con la fecha de generación (y el nombre de archivo) actualizada al momento de exportar. */
    fun conGeneradoEn(
        datos: ReporteDetalladoData,
        generadoEn: Long,
        zona: ZoneId = ZoneId.systemDefault()
    ): ReporteDetalladoData = datos.copy(
        generadoEn = generadoEn,
        generadoTexto = formatearFechaHora(generadoEn, zona),
        nombreArchivo = nombreArchivo(generadoEn, zona)
    )

    fun construir(
        gastos: List<ExpenseEntity>,
        categorias: Map<Long, String>,
        perfiles: Map<Long, String>,
        yearMonth: YearMonth,
        generadoEn: Long = System.currentTimeMillis(),
        zona: ZoneId = ZoneId.systemDefault(),
        filtros: FiltrosReporte? = null
    ): ReporteDetalladoData {
        val inicio = yearMonth.atDay(1).atStartOfDay(zona).toInstant().toEpochMilli()
        val finExclusivo = yearMonth.plusMonths(1).atDay(1).atStartOfDay(zona).toInstant().toEpochMilli()

        val delMes = gastos
            .filter { it.date >= inicio && it.date < finExclusivo }
            .sortedWith(compareByDescending<ExpenseEntity> { it.date }.thenByDescending { it.id })

        val total = delMes.sumOf { it.amount }
        val cantidad = delMes.size
        val promedio = if (cantidad > 0) total / cantidad else 0.0

        val porCategoria = ExpenseFilters.totalesPorCategoria(delMes)
            .map { (id, monto) ->
                TotalPorcentaje(
                    nombre = categorias[id] ?: CATEGORIA_SIN_NOMBRE,
                    total = monto,
                    porcentaje = porcentaje(monto, total)
                )
            }
            .sortedWith(compareByDescending<TotalPorcentaje> { it.total }.thenBy { it.nombre })

        val porPerfil = ExpenseFilters.totalesPorPerfil(delMes)
            .map { (id, monto) ->
                TotalPorcentaje(
                    nombre = id?.let { perfiles[it] } ?: PERFIL_SIN_ASIGNAR,
                    total = monto,
                    porcentaje = porcentaje(monto, total)
                )
            }
            .sortedWith(compareByDescending<TotalPorcentaje> { it.total }.thenBy { it.nombre })

        val items = delMes.map { gasto ->
            ItemDetalleGasto(
                id = gasto.id,
                fechaMillis = gasto.date,
                fechaTexto = formatoFecha.format(Instant.ofEpochMilli(gasto.date).atZone(zona)),
                categoria = categorias[gasto.categoryId] ?: CATEGORIA_SIN_NOMBRE,
                perfil = gasto.parentId?.let { perfiles[it] } ?: PERFIL_SIN_ASIGNAR,
                descripcion = gasto.description.trim(),
                monto = gasto.amount
            )
        }

        val mesEtiqueta = DateUtils.formatMonth(yearMonth)
        val periodoTexto = "Del ${formatoFecha.format(yearMonth.atDay(1))} al ${formatoFecha.format(yearMonth.atEndOfMonth())}"

        return ReporteDetalladoData(
            year = yearMonth.year,
            month = yearMonth.monthValue,
            mesEtiqueta = mesEtiqueta,
            fechaDesde = inicio,
            fechaHasta = finExclusivo - 1,
            periodoTexto = periodoTexto,
            generadoEn = generadoEn,
            generadoTexto = formatearFechaHora(generadoEn, zona),
            filtros = filtros ?: FiltrosReporte(periodo = mesEtiqueta),
            total = total,
            cantidadGastos = cantidad,
            promedioPorGasto = promedio,
            categoriaMayor = porCategoria.firstOrNull(),
            porCategoria = porCategoria,
            porPerfil = porPerfil,
            gastos = items,
            nombreArchivo = nombreArchivo(generadoEn, zona)
        )
    }
}

/** Porcentaje con un decimal y símbolo %, siempre con punto decimal (Locale.US). */
fun formatearPorcentaje(valor: Double): String = String.format(Locale.US, "%.1f%%", valor)
