package com.cuidado.gastos.ui.expense

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuidado.gastos.ui.components.EmptyState
import com.cuidado.gastos.ui.components.ExpenseRow
import com.cuidado.gastos.ui.components.SelectorDropdown
import com.cuidado.gastos.util.CurrencyUtils
import com.cuidado.gastos.util.FiltroFecha

private data class OpcionPerfil(
    val texto: String,
    val parentId: Long?,
    val soloSinPadre: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseListScreen(
    onBack: () -> Unit,
    onGastoClick: (Long) -> Unit,
    viewModel: ExpenseListViewModel = hiltViewModel()
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val filtro = estado.filtro

    val categoriaSeleccionada = estado.categorias.firstOrNull { it.id == filtro.categoryId }?.name ?: "Todas"
    val opcionPerfilSeleccionada = when {
        filtro.soloSinPadre -> "Sin asignar"
        filtro.parentId != null -> estado.perfiles.firstOrNull { it.id == filtro.parentId }?.name ?: "Todos"
        else -> "Todos"
    }
    val opcionesPerfil = listOf(OpcionPerfil("Todos", null)) +
        estado.perfiles.map { OpcionPerfil(it.name, it.id) } +
        OpcionPerfil("Sin asignar", null, soloSinPadre = true)
    val perfilActual = opcionesPerfil.firstOrNull {
        if (filtro.soloSinPadre) it.soloSinPadre
        else !it.soloSinPadre && it.parentId == filtro.parentId
    } ?: opcionesPerfil.first()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Todos los gastos", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)
        ) {
            item {
                OutlinedTextField(
                    value = filtro.texto,
                    onValueChange = viewModel::actualizarTexto,
                    placeholder = { Text("Buscar en la descripción...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SelectorDropdown(
                            label = "Fecha",
                            selectedText = filtro.fecha.etiqueta,
                            options = FiltroFecha.values().map { it.etiqueta to it },
                            onSelect = viewModel::cambiarFecha,
                            modifier = Modifier.weight(1f)
                        )
                        SelectorDropdown<Long?>(
                            label = "Categoría",
                            selectedText = categoriaSeleccionada,
                            options = listOf<Pair<String, Long?>>("Todas" to null) +
                                estado.categorias.map { it.name to it.id },
                            onSelect = viewModel::cambiarCategoria,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        SelectorDropdown(
                            label = "Padre / madre",
                            selectedText = opcionPerfilSeleccionada,
                            options = opcionesPerfil.map { it.texto to it },
                            onSelect = { opcion ->
                                viewModel.cambiarPerfil(
                                    if (opcion.soloSinPadre) null else opcion.parentId,
                                    opcion.soloSinPadre
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = viewModel::limpiarFiltros) {
                            Text("Limpiar")
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total filtrado:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = CurrencyUtils.formatUsd(estado.totalFiltrado),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            when {
                estado.cargando -> item {
                    Spacer(Modifier.height(32.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                    }
                }

                estado.gastos.isEmpty() -> item {
                    EmptyState(
                        titulo = "No hay gastos",
                        subtitulo = if (filtro.texto.isBlank() && filtro.fecha == FiltroFecha.TODO &&
                            filtro.categoryId == null && filtro.parentId == null && !filtro.soloSinPadre
                        ) {
                            "Todavía no has registrado ningún gasto."
                        } else {
                            "No se encontraron gastos con esos filtros."
                        }
                    )
                }

                else -> items(estado.gastos, key = { it.gasto.id }) { item ->
                    ExpenseRow(
                        ui = item,
                        onClick = { onGastoClick(item.gasto.id) }
                    )
                }
            }
        }
    }
}
