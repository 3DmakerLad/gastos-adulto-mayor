package com.cuidado.gastos.ui.reports

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuidado.gastos.util.CurrencyUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    onBack: () -> Unit,
    viewModel: ReportsViewModel = hiltViewModel()
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    var mensaje by remember { mutableStateOf<String?>(null) }
    var detallePendiente by remember { mutableStateOf<ReporteDetalladoData?>(null) }

    val lanzadorPdfDetallado = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val datos = detallePendiente
        detallePendiente = null
        if (uri != null && datos != null) {
            alcance.launch {
                val resultado = withContext(Dispatchers.IO) {
                    try {
                        val bytes = PdfReporteDetalladoGenerator.generateDetailedPdf(datos)
                        contexto.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                            ?: error("No se pudo abrir el archivo")
                        "PDF detallado guardado correctamente"
                    } catch (e: Exception) {
                        "No se pudo guardar el PDF detallado: ${e.message ?: "error desconocido"}"
                    }
                }
                mensaje = resultado
            }
        }
    }

    val lanzadorPdf = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            alcance.launch {
                val resultado = withContext(Dispatchers.IO) {
                    try {
                        val bytes = PdfReportGenerator.generar(estado.reporte)
                        contexto.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                            ?: error("No se pudo abrir el archivo")
                        "PDF guardado correctamente"
                    } catch (e: Exception) {
                        "No se pudo guardar el PDF: ${e.message ?: "error desconocido"}"
                    }
                }
                mensaje = resultado
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reportes", fontWeight = FontWeight.SemiBold) },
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
        if (estado.cargando) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val reporte = estado.reporte
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = viewModel::mesAnterior) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Mes anterior")
                    }
                    Text(
                        text = reporte.mesEtiqueta,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = viewModel::mesSiguiente) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Mes siguiente")
                    }
                }
            }
            TextButton(
                onClick = viewModel::irAlMesActual,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Ir al mes actual")
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        "Total de ${reporte.mesEtiqueta}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        CurrencyUtils.formatUsd(reporte.total),
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (reporte.cantidadGastos == 1) "1 gasto registrado"
                        else "${reporte.cantidadGastos} gastos registrados",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            SeccionBarras(
                titulo = "Total por categoría",
                items = reporte.porCategoria,
                colorBarra = MaterialTheme.colorScheme.primary
            )

            SeccionBarras(
                titulo = "Total por padre / madre",
                items = reporte.porPerfil,
                colorBarra = MaterialTheme.colorScheme.tertiary
            )

            Button(
                onClick = {
                    mensaje = null
                    lanzadorPdf.launch("reporte_gastos_${estado.mes}.pdf")
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Exportar reporte a PDF", fontWeight = FontWeight.Bold)
            }

            FilledTonalButton(
                onClick = {
                    mensaje = null
                    val datos = DetalleReporteBuilder.conGeneradoEn(
                        estado.detalle,
                        System.currentTimeMillis()
                    )
                    detallePendiente = datos
                    lanzadorPdfDetallado.launch(datos.nombreArchivo)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Exportar PDF detallado", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = {
                    val texto = construirResumenTexto(reporte)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Reporte de gastos · ${reporte.mesEtiqueta}")
                        putExtra(Intent.EXTRA_TEXT, texto)
                    }
                    contexto.startActivity(Intent.createChooser(intent, "Compartir resumen"))
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Compartir resumen")
            }

            mensaje?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SeccionBarras(
    titulo: String,
    items: List<ReporteItem>,
    colorBarra: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (items.isEmpty()) {
                Text(
                    "Sin gastos en este mes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maximo = items.maxOf { it.total }.coerceAtLeast(0.01)
                items.forEach { item ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = item.nombre,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = CurrencyUtils.formatUsd(item.total),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        ) {
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { (item.total / maximo).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = colorBarra,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun construirResumenTexto(reporte: ReporteData): String = buildString {
    appendLine("Reporte de gastos de cuidado · ${reporte.mesEtiqueta}")
    appendLine("Total: ${CurrencyUtils.formatUsd(reporte.total)} (${reporte.cantidadGastos} gastos)")
    if (reporte.porCategoria.isNotEmpty()) {
        appendLine()
        appendLine("Por categoría:")
        reporte.porCategoria.forEach { appendLine("- ${it.nombre}: ${CurrencyUtils.formatUsd(it.total)}") }
    }
    if (reporte.porPerfil.isNotEmpty()) {
        appendLine()
        appendLine("Por padre / madre:")
        reporte.porPerfil.forEach { appendLine("- ${it.nombre}: ${CurrencyUtils.formatUsd(it.total)}") }
    }
}
