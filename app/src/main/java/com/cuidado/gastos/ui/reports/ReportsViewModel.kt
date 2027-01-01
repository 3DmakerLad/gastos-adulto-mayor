package com.cuidado.gastos.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cuidado.gastos.data.repository.CategoryRepository
import com.cuidado.gastos.data.repository.ExpenseRepository
import com.cuidado.gastos.data.repository.ParentRepository
import com.cuidado.gastos.util.DateUtils
import com.cuidado.gastos.util.ExpenseFilters
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.YearMonth
import javax.inject.Inject

data class ReporteItem(val nombre: String, val total: Double)

data class ReporteData(
    val year: Int,
    val month: Int,
    val mesEtiqueta: String,
    val total: Double,
    val cantidadGastos: Int,
    val porCategoria: List<ReporteItem>,
    val porPerfil: List<ReporteItem>
) {
    companion object {
        fun vacio(yearMonth: YearMonth): ReporteData = ReporteData(
            year = yearMonth.year,
            month = yearMonth.monthValue,
            mesEtiqueta = DateUtils.formatMonth(yearMonth),
            total = 0.0,
            cantidadGastos = 0,
            porCategoria = emptyList(),
            porPerfil = emptyList()
        )
    }
}

data class ReportsUiState(
    val mes: YearMonth = YearMonth.now(),
    val reporte: ReporteData = ReporteData.vacio(YearMonth.now()),
    /** Datos completos (con detalle de gastos) para el PDF detallado; no altera el reporte simple. */
    val detalle: ReporteDetalladoData = ReporteDetalladoData.vacio(),
    val cargando: Boolean = true
)

@HiltViewModel
class ReportsViewModel @Inject constructor(
    expenseRepository: ExpenseRepository,
    categoryRepository: CategoryRepository,
    parentRepository: ParentRepository
) : ViewModel() {

    private val mesSeleccionado = MutableStateFlow(YearMonth.now())

    val uiState: StateFlow<ReportsUiState> = combine(
        expenseRepository.observarTodos(),
        categoryRepository.observarTodas(),
        parentRepository.observarTodos(),
        mesSeleccionado
    ) { gastos, categorias, perfiles, ym ->
        val cats = categorias.associateBy { it.id }
        val pars = perfiles.associateBy { it.id }
        val delMes = ExpenseFilters.gastosDelMes(gastos, ym)

        val porCategoria = ExpenseFilters.totalesPorCategoria(delMes)
            .map { (id, total) -> ReporteItem(cats[id]?.name ?: "Sin categoría", total) }
            .sortedByDescending { it.total }

        val porPerfil = ExpenseFilters.totalesPorPerfil(delMes)
            .map { (id, total) ->
                ReporteItem(id?.let { pars[it]?.name } ?: "Sin asignar", total)
            }
            .sortedByDescending { it.total }

        ReportsUiState(
            mes = ym,
            reporte = ReporteData(
                year = ym.year,
                month = ym.monthValue,
                mesEtiqueta = DateUtils.formatMonth(ym),
                total = delMes.sumOf { it.amount },
                cantidadGastos = delMes.size,
                porCategoria = porCategoria,
                porPerfil = porPerfil
            ),
            detalle = DetalleReporteBuilder.construir(
                gastos = delMes,
                categorias = categorias.associate { it.id to it.name },
                perfiles = perfiles.associate { it.id to it.name },
                yearMonth = ym
            ),
            cargando = false
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ReportsUiState()
    )

    fun mesAnterior() {
        mesSeleccionado.update { it.minusMonths(1) }
    }

    fun mesSiguiente() {
        mesSeleccionado.update { it.plusMonths(1) }
    }

    fun irAlMesActual() {
        mesSeleccionado.value = YearMonth.now()
    }
}
