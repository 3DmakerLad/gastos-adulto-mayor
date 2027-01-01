package com.cuidado.gastos.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuidado.gastos.data.backup.BackupManifest
import com.cuidado.gastos.data.local.CategoryEntity
import com.cuidado.gastos.data.local.ParentEntity
import com.cuidado.gastos.ui.components.ConfirmDialog

private data class DialogoTexto(
    val id: Long?,
    val titulo: String,
    val etiqueta: String,
    val inicial: String,
    val textoBoton: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var dialogoCategoria by remember { mutableStateOf<DialogoTexto?>(null) }
    var dialogoPerfil by remember { mutableStateOf<DialogoTexto?>(null) }
    var categoriaAEliminar by remember { mutableStateOf<CategoryEntity?>(null) }
    var perfilAEliminar by remember { mutableStateOf<ParentEntity?>(null) }
    var uriAImportar by remember { mutableStateOf<Uri?>(null) }
    var pasoBorrado by remember { mutableStateOf(0) }

    val lanzadorExportar = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) viewModel.exportarRespaldo(uri)
    }

    val lanzadorImportar = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) uriAImportar = uri
    }

    LaunchedEffect(estado.mensaje) {
        val mensaje = estado.mensaje
        if (mensaje != null) {
            snackbarHostState.showSnackbar(mensaje)
            viewModel.limpiarMensaje()
        }
    }

    LaunchedEffect(estado.archivoParaCompartir) {
        val archivo = estado.archivoParaCompartir
        if (archivo != null) {
            try {
                val uri = FileProvider.getUriForFile(
                    contexto,
                    "${contexto.packageName}.fileprovider",
                    archivo
                )
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                contexto.startActivity(Intent.createChooser(intent, "Compartir respaldo"))
            } catch (_: Exception) {
                // Si no hay app para compartir, se ignora.
            }
            viewModel.archivoCompartido()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configuración y respaldo", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (estado.trabajando) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            TarjetaSeccion(
                titulo = "Categorías",
                accion = {
                    TextButton(onClick = {
                        dialogoCategoria = DialogoTexto(
                            id = null,
                            titulo = "Nueva categoría",
                            etiqueta = "Nombre de la categoría",
                            inicial = "",
                            textoBoton = "Agregar"
                        )
                    }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.width(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Agregar")
                    }
                }
            ) {
                if (estado.categorias.isEmpty()) {
                    Text("No hay categorías.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                estado.categorias.forEach { categoria ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = categoria.name,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        IconButton(onClick = {
                            dialogoCategoria = DialogoTexto(
                                id = categoria.id,
                                titulo = "Editar categoría",
                                etiqueta = "Nombre de la categoría",
                                inicial = categoria.name,
                                textoBoton = "Guardar"
                            )
                        }) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Editar categoría",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { categoriaAEliminar = categoria }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Eliminar categoría",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            TarjetaSeccion(
                titulo = "Padre / madre",
                accion = {
                    TextButton(onClick = {
                        dialogoPerfil = DialogoTexto(
                            id = null,
                            titulo = "Nuevo perfil",
                            etiqueta = "Nombre (Papá, Mamá, Ambos...)",
                            inicial = "",
                            textoBoton = "Agregar"
                        )
                    }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.width(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Agregar")
                    }
                }
            ) {
                if (estado.perfiles.isEmpty()) {
                    Text("No hay perfiles.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                estado.perfiles.forEach { perfil ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = perfil.name,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        IconButton(onClick = {
                            dialogoPerfil = DialogoTexto(
                                id = perfil.id,
                                titulo = "Editar perfil",
                                etiqueta = "Nombre del perfil",
                                inicial = perfil.name,
                                textoBoton = "Guardar"
                            )
                        }) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Editar perfil",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { perfilAEliminar = perfil }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Eliminar perfil",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            TarjetaSeccion(titulo = "Respaldo") {
                Text(
                    "El respaldo es un archivo .zip con la base de datos, todas las fotos de bauchers y un manifest.json. Puedes guardarlo en Descargas o compartirlo por WhatsApp, Drive o correo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = {
                        lanzadorExportar.launch(BackupManifest.nombreSugerido())
                    },
                    enabled = !estado.trabajando,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Exportar respaldo (.zip)", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { viewModel.prepararRespaldoParaCompartir() },
                    enabled = !estado.trabajando,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Compartir respaldo")
                }
                OutlinedButton(
                    onClick = { lanzadorImportar.launch(arrayOf("*/*")) },
                    enabled = !estado.trabajando,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Upload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Importar respaldo (.zip)")
                }
            }

            TarjetaSeccion(titulo = "Datos") {
                OutlinedButton(
                    onClick = { pasoBorrado = 1 },
                    enabled = !estado.trabajando,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Borrar todos los datos")
                }
            }

            TarjetaSeccion(titulo = "Acerca de") {
                Text(
                    "Gastos de Cuidado · versión 1.0.0",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "App 100% offline para registrar los gastos del cuidado de un adulto mayor. " +
                        "Los datos y las fotos se guardan únicamente en este celular; no se envía nada a internet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    dialogoCategoria?.let { dialogo ->
        DialogoNombre(
            dialogo = dialogo,
            onGuardar = { texto ->
                if (dialogo.id == null) viewModel.agregarCategoria(texto)
                else viewModel.editarCategoria(dialogo.id, texto)
                dialogoCategoria = null
            },
            onCerrar = { dialogoCategoria = null }
        )
    }

    dialogoPerfil?.let { dialogo ->
        DialogoNombre(
            dialogo = dialogo,
            onGuardar = { texto ->
                if (dialogo.id == null) viewModel.agregarPerfil(texto)
                else viewModel.editarPerfil(dialogo.id, texto)
                dialogoPerfil = null
            },
            onCerrar = { dialogoPerfil = null }
        )
    }

    categoriaAEliminar?.let { categoria ->
        ConfirmDialog(
            titulo = "¿Eliminar categoría?",
            mensaje = "Se eliminará «${categoria.name}». Solo se permite si no tiene gastos asociados.",
            textoConfirmar = "Eliminar",
            onConfirmar = {
                viewModel.eliminarCategoria(categoria)
                categoriaAEliminar = null
            },
            onCancelar = { categoriaAEliminar = null },
            peligro = true
        )
    }

    perfilAEliminar?.let { perfil ->
        ConfirmDialog(
            titulo = "¿Eliminar perfil?",
            mensaje = "Se eliminará «${perfil.name}». Solo se permite si no tiene gastos asignados.",
            textoConfirmar = "Eliminar",
            onConfirmar = {
                viewModel.eliminarPerfil(perfil)
                perfilAEliminar = null
            },
            onCancelar = { perfilAEliminar = null },
            peligro = true
        )
    }

    uriAImportar?.let { uri ->
        ConfirmDialog(
            titulo = "¿Importar respaldo?",
            mensaje = "Se reemplazarán todos los gastos, categorías, perfiles y fotos actuales por los del respaldo. " +
                "Antes de restaurar se guardará una copia automática de la base actual.",
            textoConfirmar = "Importar y reemplazar",
            onConfirmar = {
                viewModel.importarRespaldo(uri)
                uriAImportar = null
            },
            onCancelar = { uriAImportar = null },
            peligro = true
        )
    }

    if (pasoBorrado == 1) {
        ConfirmDialog(
            titulo = "¿Borrar todos los datos?",
            mensaje = "Se eliminarán todos los gastos registrados y todas las fotos de bauchers. " +
                "Las categorías y los perfiles se mantienen.",
            textoConfirmar = "Continuar",
            onConfirmar = { pasoBorrado = 2 },
            onCancelar = { pasoBorrado = 0 },
            peligro = true
        )
    }
    if (pasoBorrado == 2) {
        ConfirmDialog(
            titulo = "¿Estás completamente seguro?",
            mensaje = "Esta acción no se puede deshacer. Todos los gastos y fotos se borrarán definitivamente de este celular.",
            textoConfirmar = "Sí, borrar todo",
            onConfirmar = {
                pasoBorrado = 0
                viewModel.borrarTodosLosDatos()
            },
            onCancelar = { pasoBorrado = 0 },
            peligro = true
        )
    }
}

@Composable
private fun TarjetaSeccion(
    titulo: String,
    accion: (@Composable () -> Unit)? = null,
    contenido: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                accion?.invoke()
            }
            Spacer(Modifier.height(6.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = contenido
            )
        }
    }
}

@Composable
private fun DialogoNombre(
    dialogo: DialogoTexto,
    onGuardar: (String) -> Unit,
    onCerrar: () -> Unit
) {
    var texto by remember(dialogo) { mutableStateOf(dialogo.inicial) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(dialogo.titulo) },
        text = {
            OutlinedTextField(
                value = texto,
                onValueChange = { if (it.length <= 60) texto = it },
                label = { Text(dialogo.etiqueta) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onGuardar(texto) }) {
                Text(dialogo.textoBoton, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text("Cancelar")
            }
        }
    )
}
