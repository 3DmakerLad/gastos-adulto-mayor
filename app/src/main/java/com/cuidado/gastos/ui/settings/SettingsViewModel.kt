package com.cuidado.gastos.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cuidado.gastos.data.backup.BackupManager
import com.cuidado.gastos.data.local.CategoryEntity
import com.cuidado.gastos.data.local.ParentEntity
import com.cuidado.gastos.data.repository.CategoryRepository
import com.cuidado.gastos.data.repository.ParentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class SettingsUiState(
    val categorias: List<CategoryEntity> = emptyList(),
    val perfiles: List<ParentEntity> = emptyList(),
    val trabajando: Boolean = false,
    val mensaje: String? = null,
    val archivoParaCompartir: File? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository,
    private val parentRepository: ParentRepository,
    private val backupManager: BackupManager
) : ViewModel() {

    private data class Acciones(
        val trabajando: Boolean = false,
        val mensaje: String? = null,
        val archivoParaCompartir: File? = null
    )

    private val acciones = MutableStateFlow(Acciones())

    val uiState: StateFlow<SettingsUiState> = combine(
        categoryRepository.observarTodas(),
        parentRepository.observarTodos(),
        acciones
    ) { categorias, perfiles, acc ->
        SettingsUiState(
            categorias = categorias,
            perfiles = perfiles,
            trabajando = acc.trabajando,
            mensaje = acc.mensaje,
            archivoParaCompartir = acc.archivoParaCompartir
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    private fun avisar(mensaje: String?) {
        acciones.update { it.copy(mensaje = mensaje) }
    }

    fun limpiarMensaje() = avisar(null)

    fun archivoCompartido() {
        acciones.update { it.copy(archivoParaCompartir = null) }
    }

    // ---------------- Categorias ----------------

    fun agregarCategoria(nombre: String) {
        val limpio = nombre.trim()
        if (limpio.isEmpty()) {
            avisar("Escribe un nombre para la categoría")
            return
        }
        viewModelScope.launch {
            try {
                if (categoryRepository.existeNombre(limpio)) {
                    avisar("Ya existe una categoría con ese nombre")
                } else {
                    categoryRepository.agregar(limpio)
                    avisar("Categoría agregada")
                }
            } catch (e: Exception) {
                avisar("No se pudo agregar la categoría: ${e.message ?: "error"}")
            }
        }
    }

    fun editarCategoria(id: Long, nombre: String) {
        val limpio = nombre.trim()
        if (limpio.isEmpty()) {
            avisar("El nombre no puede estar vacío")
            return
        }
        viewModelScope.launch {
            try {
                val actual = uiState.value.categorias.firstOrNull { it.id == id } ?: return@launch
                if (!limpio.equals(actual.name, ignoreCase = true) && categoryRepository.existeNombre(limpio)) {
                    avisar("Ya existe una categoría con ese nombre")
                } else {
                    categoryRepository.actualizar(actual.copy(name = limpio))
                    avisar("Categoría actualizada")
                }
            } catch (e: Exception) {
                avisar("No se pudo actualizar la categoría: ${e.message ?: "error"}")
            }
        }
    }

    fun eliminarCategoria(categoria: CategoryEntity) {
        viewModelScope.launch {
            try {
                val eliminada = categoryRepository.eliminarSiSePuede(categoria)
                avisar(
                    if (eliminada) "Categoría eliminada"
                    else "No se puede eliminar: hay gastos registrados con esa categoría"
                )
            } catch (e: Exception) {
                avisar("No se pudo eliminar la categoría: ${e.message ?: "error"}")
            }
        }
    }

    // ---------------- Perfiles ----------------

    fun agregarPerfil(nombre: String) {
        val limpio = nombre.trim()
        if (limpio.isEmpty()) {
            avisar("Escribe un nombre para el perfil")
            return
        }
        viewModelScope.launch {
            try {
                if (parentRepository.existeNombre(limpio)) {
                    avisar("Ya existe un perfil con ese nombre")
                } else {
                    parentRepository.agregar(limpio)
                    avisar("Perfil agregado")
                }
            } catch (e: Exception) {
                avisar("No se pudo agregar el perfil: ${e.message ?: "error"}")
            }
        }
    }

    fun editarPerfil(id: Long, nombre: String) {
        val limpio = nombre.trim()
        if (limpio.isEmpty()) {
            avisar("El nombre no puede estar vacío")
            return
        }
        viewModelScope.launch {
            try {
                val actual = uiState.value.perfiles.firstOrNull { it.id == id } ?: return@launch
                if (!limpio.equals(actual.name, ignoreCase = true) && parentRepository.existeNombre(limpio)) {
                    avisar("Ya existe un perfil con ese nombre")
                } else {
                    parentRepository.actualizar(actual.copy(name = limpio))
                    avisar("Perfil actualizado")
                }
            } catch (e: Exception) {
                avisar("No se pudo actualizar el perfil: ${e.message ?: "error"}")
            }
        }
    }

    fun eliminarPerfil(perfil: ParentEntity) {
        viewModelScope.launch {
            try {
                val eliminado = parentRepository.eliminarSiSePuede(perfil)
                avisar(
                    if (eliminado) "Perfil eliminado"
                    else "No se puede eliminar: hay gastos asignados a ese perfil"
                )
            } catch (e: Exception) {
                avisar("No se pudo eliminar el perfil: ${e.message ?: "error"}")
            }
        }
    }

    // ---------------- Respaldo ----------------

    private fun ejecutar(trabajo: suspend () -> Result<String>) {
        if (acciones.value.trabajando) return
        viewModelScope.launch {
            acciones.update { it.copy(trabajando = true, mensaje = null) }
            val resultado = try {
                trabajo()
            } catch (e: Exception) {
                Result.failure(e)
            }
            acciones.update {
                it.copy(
                    trabajando = false,
                    mensaje = resultado.fold(
                        onSuccess = { mensaje -> mensaje },
                        onFailure = { error -> "Error: ${error.message ?: "operación fallida"}" }
                    )
                )
            }
        }
    }

    fun exportarRespaldo(uri: Uri) {
        ejecutar { backupManager.exportarA(uri) }
    }

    fun importarRespaldo(uri: Uri) {
        ejecutar { backupManager.importarDesde(uri) }
    }

    fun borrarTodosLosDatos() {
        ejecutar { backupManager.borrarTodosLosDatos() }
    }

    fun prepararRespaldoParaCompartir() {
        if (acciones.value.trabajando) return
        viewModelScope.launch {
            acciones.update { it.copy(trabajando = true, mensaje = null) }
            val resultado = try {
                backupManager.exportarParaCompartir()
            } catch (e: Exception) {
                Result.failure(e)
            }
            acciones.update {
                it.copy(
                    trabajando = false,
                    archivoParaCompartir = resultado.getOrNull(),
                    mensaje = resultado.exceptionOrNull()?.let {
                        "No se pudo crear el respaldo: ${it.message ?: "error"}"
                    }
                )
            }
        }
    }
}
