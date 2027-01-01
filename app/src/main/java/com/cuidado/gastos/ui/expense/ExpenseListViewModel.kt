package com.cuidado.gastos.ui.expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cuidado.gastos.data.local.CategoryEntity
import com.cuidado.gastos.data.local.ParentEntity
import com.cuidado.gastos.data.repository.CategoryRepository
import com.cuidado.gastos.data.repository.ExpenseRepository
import com.cuidado.gastos.data.repository.ParentRepository
import com.cuidado.gastos.ui.ExpenseUi
import com.cuidado.gastos.ui.aUi
import com.cuidado.gastos.util.ExpenseFilters
import com.cuidado.gastos.util.FiltroFecha
import com.cuidado.gastos.util.FiltroGastos
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class ExpenseListUiState(
    val gastos: List<ExpenseUi> = emptyList(),
    val categorias: List<CategoryEntity> = emptyList(),
    val perfiles: List<ParentEntity> = emptyList(),
    val filtro: FiltroGastos = FiltroGastos(),
    val totalFiltrado: Double = 0.0,
    val cargando: Boolean = true
)

@HiltViewModel
class ExpenseListViewModel @Inject constructor(
    expenseRepository: ExpenseRepository,
    categoryRepository: CategoryRepository,
    parentRepository: ParentRepository
) : ViewModel() {

    private val filtro = MutableStateFlow(FiltroGastos())

    val uiState: StateFlow<ExpenseListUiState> = combine(
        expenseRepository.observarTodos(),
        categoryRepository.observarTodas(),
        parentRepository.observarTodos(),
        filtro
    ) { gastos, categorias, perfiles, filtroActual ->
        val cats = categorias.associateBy { it.id }
        val pars = perfiles.associateBy { it.id }
        val filtrados = ExpenseFilters.filtrar(gastos, filtroActual, System.currentTimeMillis())
        ExpenseListUiState(
            gastos = filtrados.map { it.aUi(cats, pars) },
            categorias = categorias,
            perfiles = perfiles,
            filtro = filtroActual,
            totalFiltrado = filtrados.sumOf { it.amount },
            cargando = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExpenseListUiState())

    fun actualizarTexto(texto: String) {
        filtro.update { it.copy(texto = texto) }
    }

    fun cambiarFecha(fecha: FiltroFecha) {
        filtro.update { it.copy(fecha = fecha) }
    }

    fun cambiarCategoria(categoryId: Long?) {
        filtro.update { it.copy(categoryId = categoryId) }
    }

    fun cambiarPerfil(parentId: Long?, soloSinPadre: Boolean) {
        filtro.update { it.copy(parentId = parentId, soloSinPadre = soloSinPadre) }
    }

    fun limpiarFiltros() {
        filtro.value = FiltroGastos()
    }
}
