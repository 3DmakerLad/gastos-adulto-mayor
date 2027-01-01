package com.cuidado.gastos.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cuidado.gastos.data.local.ExpenseEntity
import com.cuidado.gastos.data.repository.CategoryRepository
import com.cuidado.gastos.data.repository.ExpenseRepository
import com.cuidado.gastos.data.repository.ParentRepository
import com.cuidado.gastos.ui.ExpenseUi
import com.cuidado.gastos.ui.aUi
import com.cuidado.gastos.util.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth
import javax.inject.Inject

data class HomeUiState(
    val totalMes: Double = 0.0,
    val mesEtiqueta: String = "",
    val ultimos: List<ExpenseUi> = emptyList(),
    val cargando: Boolean = true
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    expenseRepository: ExpenseRepository,
    categoryRepository: CategoryRepository,
    parentRepository: ParentRepository
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        expenseRepository.observarTodos(),
        categoryRepository.observarTodas(),
        parentRepository.observarTodos()
    ) { gastos, categorias, perfiles ->
        val ym = YearMonth.now()
        val (inicio, fin) = DateUtils.monthRange(ym)
        val delMes = gastos.filter { it.date >= inicio && it.date < fin }
        val cats = categorias.associateBy { it.id }
        val pars = perfiles.associateBy { it.id }
        val ultimos = gastos
            .sortedWith(compareByDescending<ExpenseEntity> { it.date }.thenByDescending { it.id })
            .take(5)
            .map { it.aUi(cats, pars) }
        HomeUiState(
            totalMes = delMes.sumOf { it.amount },
            mesEtiqueta = DateUtils.formatMonth(ym),
            ultimos = ultimos,
            cargando = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}
