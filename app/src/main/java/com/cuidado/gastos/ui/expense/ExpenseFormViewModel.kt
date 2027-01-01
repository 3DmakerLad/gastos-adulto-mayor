package com.cuidado.gastos.ui.expense

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cuidado.gastos.data.local.CategoryEntity
import com.cuidado.gastos.data.local.ExpenseEntity
import com.cuidado.gastos.data.local.ParentEntity
import com.cuidado.gastos.data.repository.CategoryRepository
import com.cuidado.gastos.data.repository.ExpenseRepository
import com.cuidado.gastos.data.repository.ParentRepository
import com.cuidado.gastos.util.CurrencyUtils
import com.cuidado.gastos.util.DateUtils
import com.cuidado.gastos.util.PhotoStorage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import javax.inject.Inject

data class ExpenseFormState(
    val expenseId: Long? = null,
    val amountText: String = "",
    val date: Long = DateUtils.startOfDay(System.currentTimeMillis()),
    val categoryId: Long? = null,
    val parentId: Long? = null,
    val description: String = "",
    val photoPath: String = "",
    val photoThumbPath: String = "",
    val categorias: List<CategoryEntity> = emptyList(),
    val perfiles: List<ParentEntity> = emptyList(),
    val cargando: Boolean = true,
    val procesandoFoto: Boolean = false,
    val guardando: Boolean = false,
    val error: String? = null,
    val guardado: Boolean = false
)

@HiltViewModel
class ExpenseFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val expenseRepository: ExpenseRepository,
    private val categoryRepository: CategoryRepository,
    private val parentRepository: ParentRepository,
    private val photoStorage: PhotoStorage
) : ViewModel() {

    private val expenseId: Long = savedStateHandle.get<Long>("expenseId")?.takeIf { it > 0L } ?: 0L
    private var original: ExpenseEntity? = null
    private var defaultsAplicados = false

    private val _state = MutableStateFlow(
        ExpenseFormState(
            expenseId = expenseId.takeIf { it > 0L },
            cargando = expenseId > 0L
        )
    )
    val state: StateFlow<ExpenseFormState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                categoryRepository.observarTodas(),
                parentRepository.observarTodos()
            ) { categorias, perfiles -> categorias to perfiles }
                .collect { (categorias, perfiles) ->
                    _state.update { actual ->
                        val esNuevo = expenseId == 0L
                        var categoriaId = actual.categoryId
                        var perfilId = actual.parentId

                        if (esNuevo && !defaultsAplicados && categorias.isNotEmpty()) {
                            defaultsAplicados = true
                            if (categoriaId == null) {
                                categoriaId = categorias.firstOrNull {
                                    it.name.equals("Otros", ignoreCase = true)
                                }?.id ?: categorias.first().id
                            }
                            if (perfilId == null) {
                                perfilId = perfiles.firstOrNull {
                                    it.name.equals("Ambos", ignoreCase = true)
                                }?.id ?: perfiles.firstOrNull()?.id
                            }
                        }
                        actual.copy(
                            categorias = categorias,
                            perfiles = perfiles,
                            categoryId = categoriaId,
                            parentId = perfilId
                        )
                    }
                }
        }

        if (expenseId > 0L) {
            viewModelScope.launch {
                val gasto = expenseRepository.obtener(expenseId)
                if (gasto == null) {
                    _state.update {
                        it.copy(cargando = false, error = "No se encontró el gasto a editar")
                    }
                } else {
                    original = gasto
                    _state.update {
                        it.copy(
                            expenseId = gasto.id,
                            amountText = String.format(Locale.US, "%.2f", gasto.amount),
                            date = DateUtils.startOfDay(gasto.date),
                            categoryId = gasto.categoryId,
                            parentId = gasto.parentId,
                            description = gasto.description,
                            photoPath = gasto.photoPath,
                            photoThumbPath = gasto.photoThumbPath,
                            cargando = false,
                            error = null
                        )
                    }
                }
            }
        }
    }

    fun actualizarMonto(texto: String) {
        if (texto.length <= 14) {
            _state.update { it.copy(amountText = texto, error = null) }
        }
    }

    fun actualizarFecha(millis: Long) {
        _state.update { it.copy(date = DateUtils.startOfDay(millis)) }
    }

    fun seleccionarCategoria(id: Long) {
        _state.update { it.copy(categoryId = id, error = null) }
    }

    fun seleccionarPerfil(id: Long?) {
        _state.update { it.copy(parentId = id) }
    }

    fun actualizarDescripcion(texto: String) {
        if (texto.length <= 300) {
            _state.update { it.copy(description = texto) }
        }
    }

    fun nuevoArchivoCamara(): File = photoStorage.archivoCamara()

    fun uriParaCamara(archivo: File): Uri = photoStorage.uriPara(archivo)

    fun procesarFotoCamara(archivo: File) {
        viewModelScope.launch {
            _state.update { it.copy(procesandoFoto = true, error = null) }
            val resultado = withContext(Dispatchers.IO) {
                val guardado = photoStorage.guardarDesdeArchivo(archivo)
                archivo.delete()
                guardado
            }
            aplicarFoto(resultado)
        }
    }

    fun procesarFotoGaleria(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(procesandoFoto = true, error = null) }
            val resultado = withContext(Dispatchers.IO) {
                photoStorage.guardarDesdeUri(uri)
            }
            aplicarFoto(resultado)
        }
    }

    private fun aplicarFoto(resultado: Pair<String, String>?) {
        if (resultado == null) {
            _state.update {
                it.copy(procesandoFoto = false, error = "No se pudo procesar la foto. Intenta con otra.")
            }
            return
        }
        val anterior = _state.value
        if (anterior.photoPath.isNotBlank() && anterior.photoPath != original?.photoPath) {
            photoStorage.eliminar(anterior.photoPath)
            photoStorage.eliminar(anterior.photoThumbPath)
        }
        _state.update {
            it.copy(
                photoPath = resultado.first,
                photoThumbPath = resultado.second,
                procesandoFoto = false,
                error = null
            )
        }
    }

    fun quitarFoto() {
        val actual = _state.value
        if (actual.photoPath.isNotBlank() && actual.photoPath != original?.photoPath) {
            photoStorage.eliminar(actual.photoPath)
            photoStorage.eliminar(actual.photoThumbPath)
        }
        _state.update { it.copy(photoPath = "", photoThumbPath = "") }
    }

    fun guardar() {
        val actual = _state.value
        if (actual.guardando) return
        val monto = CurrencyUtils.parseMonto(actual.amountText)
        if (monto == null) {
            _state.update { it.copy(error = "Ingresa un monto válido mayor a 0") }
            return
        }
        val categoriaId = actual.categoryId
        if (categoriaId == null) {
            _state.update { it.copy(error = "Selecciona una categoría") }
            return
        }
        val perfilId = actual.parentId?.takeIf { id -> actual.perfiles.any { it.id == id } }

        viewModelScope.launch {
            _state.update { it.copy(guardando = true, error = null) }
            try {
                val ahora = System.currentTimeMillis()
                val orig = original
                if (orig == null) {
                    expenseRepository.insertar(
                        ExpenseEntity(
                            amount = monto,
                            date = actual.date,
                            categoryId = categoriaId,
                            description = actual.description.trim(),
                            parentId = perfilId,
                            photoPath = actual.photoPath,
                            photoThumbPath = actual.photoThumbPath,
                            createdAt = ahora,
                            updatedAt = ahora
                        )
                    )
                } else {
                    expenseRepository.actualizar(
                        orig.copy(
                            amount = monto,
                            date = actual.date,
                            categoryId = categoriaId,
                            description = actual.description.trim(),
                            parentId = perfilId,
                            photoPath = actual.photoPath,
                            photoThumbPath = actual.photoThumbPath,
                            updatedAt = ahora
                        )
                    )
                    if (orig.photoPath.isNotBlank() && orig.photoPath != actual.photoPath) {
                        withContext(Dispatchers.IO) {
                            photoStorage.eliminar(orig.photoPath)
                            photoStorage.eliminar(orig.photoThumbPath)
                        }
                    }
                }
                _state.update { it.copy(guardando = false, guardado = true) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(guardando = false, error = e.message ?: "No se pudo guardar el gasto")
                }
            }
        }
    }
}
