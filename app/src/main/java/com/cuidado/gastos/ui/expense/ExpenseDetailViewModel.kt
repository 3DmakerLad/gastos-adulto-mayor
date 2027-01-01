package com.cuidado.gastos.ui.expense

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cuidado.gastos.data.repository.CategoryRepository
import com.cuidado.gastos.data.repository.ExpenseRepository
import com.cuidado.gastos.data.repository.ParentRepository
import com.cuidado.gastos.ui.ExpenseUi
import com.cuidado.gastos.ui.aUi
import com.cuidado.gastos.util.PhotoStorage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class ExpenseDetailState(
    val ui: ExpenseUi? = null,
    val cargando: Boolean = true
)

@HiltViewModel
class ExpenseDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val expenseRepository: ExpenseRepository,
    categoryRepository: CategoryRepository,
    parentRepository: ParentRepository,
    private val photoStorage: PhotoStorage
) : ViewModel() {

    private val expenseId: Long = savedStateHandle.get<Long>("expenseId") ?: 0L

    val uiState: StateFlow<ExpenseDetailState> = kotlinx.coroutines.flow.combine(
        expenseRepository.observarTodos(),
        categoryRepository.observarTodas(),
        parentRepository.observarTodos()
    ) { gastos, categorias, perfiles ->
        val cats = categorias.associateBy { it.id }
        val pars = perfiles.associateBy { it.id }
        val gasto = gastos.firstOrNull { it.id == expenseId }
        ExpenseDetailState(ui = gasto?.aUi(cats, pars), cargando = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExpenseDetailState())

    private val _eliminado = MutableStateFlow(false)
    val eliminado: StateFlow<Boolean> = _eliminado.asStateFlow()

    private val _eliminando = MutableStateFlow(false)
    val eliminando: StateFlow<Boolean> = _eliminando.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun eliminar() {
        val gasto = uiState.value.ui?.gasto ?: return
        if (_eliminando.value) return
        viewModelScope.launch {
            _eliminando.value = true
            _error.value = null
            try {
                expenseRepository.eliminar(gasto)
                withContext(Dispatchers.IO) {
                    photoStorage.eliminar(gasto.photoPath)
                    photoStorage.eliminar(gasto.photoThumbPath)
                }
                _eliminado.value = true
            } catch (e: Exception) {
                _error.value = e.message ?: "No se pudo eliminar el gasto"
            } finally {
                _eliminando.value = false
            }
        }
    }
}
