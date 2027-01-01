package com.cuidado.gastos.ui.reports

import com.cuidado.gastos.util.CurrencyUtils

/** Constantes de maquetación A4 (en puntos) compartidas entre el paginador puro y el dibujante Android. */
object FormatoReporte {
    const val ANCHO = 595
    const val ALTO = 842
    const val MARGEN = 36f
    const val DERECHA = ANCHO - MARGEN
    const val ANCHO_CONTENIDO = DERECHA - MARGEN
    const val LIMITE_Y = 784f

    const val ALTURA_PORTADA = 156f
    const val ALTURA_RESUMEN = 88f
    const val ALTURA_TITULO = 34f
    const val ALTURA_CABECERA_TABLA = 24f
    const val ALTURA_FILA = 22f
    const val ALTURA_FILA_TOTAL = 26f
    const val ALTURA_NOTA = 28f
    const val ALTURA_BARRA = 26f
    const val ALTURA_BASE_GRAFICO = 34f
    const val MARGEN_FIN_BLOQUE = 8f

    /** Cabecera compacta (título + línea) que ocupan las páginas de continuación. */
    const val CABECERA_CONTINUACION = 64f

    // Columnas de la tabla de detalle de gastos: Fecha, Categoría, Padre/Madre, Descripción, Quién pagó, Monto.
    val COLUMNAS_DETALLE = floatArrayOf(50f, 78f, 60f, 175f, 62f, 68f)
    const val SEPARACION_COLUMNA = 6f

    // Límites de caracteres conservadores (el ancho real de la fuente suele ser menor).
    const val MAX_CARACTERES_DESCRIPCION = 35
    const val MAX_LINEAS_DESCRIPCION = 2
    const val MAX_CARACTERES_CATEGORIA = 15
    const val MAX_CARACTERES_PERFIL = 11
    const val MAX_CARACTERES_QUIEN_PAGO = 13
    const val MAX_CARACTERES_NOMBRE_GRAFICO = 26
    const val MAX_CARACTERES_NOMBRE_TABLA = 60
    const val MAX_CARACTERES_CATEGORIA_MAYOR = 32
    const val MAX_CARACTERES_FILTROS = 96
    const val MAX_LINEAS_FILTROS = 2
}

/** Un bloque dibujable del PDF detallado; su altura está fijada por el paginador. */
sealed interface BloqueReporte {
    val altura: Float
}

data class BloquePortada(
    val titulo: String,
    val periodo: String,
    val generado: String,
    val filtrosLineas: List<String>
) : BloqueReporte {
    override val altura: Float get() = FormatoReporte.ALTURA_PORTADA
}

data class BloqueResumen(
    val totalTexto: String,
    val cantidadTexto: String,
    val promedioTexto: String,
    val categoriaMayorTexto: String
) : BloqueReporte {
    override val altura: Float get() = FormatoReporte.ALTURA_RESUMEN
}

data class BloqueNota(val texto: String) : BloqueReporte {
    override val altura: Float get() = FormatoReporte.ALTURA_NOTA
}

data class BarraGrafico(
    val nombre: String,
    val montoTexto: String,
    val porcentajeTexto: String,
    val fraccion: Float
)

data class BloqueGrafico(
    val titulo: String,
    val barras: List<BarraGrafico>
) : BloqueReporte {
    override val altura: Float
        get() = FormatoReporte.ALTURA_BASE_GRAFICO +
            maxOf(1, barras.size) * FormatoReporte.ALTURA_BARRA +
            FormatoReporte.MARGEN_FIN_BLOQUE
}

enum class TipoResumen { CATEGORIAS, PERFILES }

data class FilaResumen(
    val nombre: String,
    val montoTexto: String,
    val porcentajeTexto: String
)

data class BloqueTablaResumen(
    val tipo: TipoResumen,
    val titulo: String,
    val filas: List<FilaResumen>,
    val totalTexto: String?
) : BloqueReporte {
    override val altura: Float
        get() = FormatoReporte.ALTURA_TITULO + FormatoReporte.ALTURA_CABECERA_TABLA +
            filas.size * FormatoReporte.ALTURA_FILA +
            (if (totalTexto != null) FormatoReporte.ALTURA_FILA_TOTAL else 0f) +
            FormatoReporte.MARGEN_FIN_BLOQUE
}

data class FilaGasto(
    val fecha: String,
    val categoria: String,
    val perfil: String,
    val descripcionLineas: List<String>,
    val quienPago: String,
    val montoTexto: String
) {
    val altura: Float get() = ALTURA_BASE_FILA + descripcionLineas.size * ALTURA_LINEA_DESCRIPCION

    companion object {
        const val ALTURA_BASE_FILA = 11f
        const val ALTURA_LINEA_DESCRIPCION = 10f
    }
}

data class BloqueTablaGastos(
    val titulo: String,
    val filas: List<FilaGasto>,
    val totalTexto: String?
) : BloqueReporte {
    override val altura: Float
        get() = FormatoReporte.ALTURA_TITULO + FormatoReporte.ALTURA_CABECERA_TABLA +
            filas.sumOf { it.altura.toDouble() }.toFloat() +
            (if (totalTexto != null) FormatoReporte.ALTURA_FILA_TOTAL else 0f) +
            FormatoReporte.MARGEN_FIN_BLOQUE
}

data class PaginaReporte(
    val numero: Int,
    val totalPaginas: Int,
    val bloques: List<BloqueReporte>
)

data class PlanReporte(val paginas: List<PaginaReporte>) {
    val totalPaginas: Int get() = paginas.size
    fun bloques(): List<BloqueReporte> = paginas.flatMap { it.bloques }
}

/**
 * Convierte los datos calculados en un plan de páginas (qué bloque va en cada página).
 * No dibuja nada: el generador Android solo recorre el plan. Así la paginación y el
 * "Página X de Y" se pueden probar en la JVM.
 */
object DetalleReportePaginador {

    const val TITULO_GRAFICO = "Distribución por categoría"
    const val TITULO_CATEGORIAS = "Total por categoría"
    const val TITULO_PERFILES = "Total por padre / madre"
    const val TITULO_GASTOS = "Detalle de gastos"
    const val TEXTO_SIN_GASTOS = "No hay gastos registrados en este período."
    const val TEXTO_SIN_DESCRIPCION = "Sin descripción"

    fun paginar(datos: ReporteDetalladoData): PlanReporte {
        val paginas = mutableListOf<MutableList<BloqueReporte>>()

        fun nuevaPagina() {
            paginas.add(mutableListOf())
        }

        fun sumaAlturas(): Float = paginas.last().sumOf { it.altura.toDouble() }.toFloat()

        /** Las páginas de continuación empiezan más abajo porque llevan cabecera compacta. */
        fun restante(): Float {
            val inicio = if (paginas.size == 1) 0f else FormatoReporte.CABECERA_CONTINUACION
            return FormatoReporte.LIMITE_Y - inicio - sumaAlturas()
        }

        fun agregar(bloque: BloqueReporte) {
            if (bloque.altura > restante() && paginas.last().isNotEmpty()) nuevaPagina()
            paginas.last().add(bloque)
        }

        nuevaPagina()

        agregar(
            BloquePortada(
                titulo = "Reporte detallado de gastos de cuidado",
                periodo = datos.periodoTexto,
                generado = "Generado: ${datos.generadoTexto}",
                filtrosLineas = envolverTexto(
                    "Filtros aplicados · ${datos.filtros.resumen()}",
                    FormatoReporte.MAX_CARACTERES_FILTROS,
                    FormatoReporte.MAX_LINEAS_FILTROS
                )
            )
        )
        agregar(
            BloqueResumen(
                totalTexto = CurrencyUtils.formatUsd(datos.total),
                cantidadTexto = if (datos.cantidadGastos == 1) "1 gasto registrado"
                else "${datos.cantidadGastos} gastos registrados",
                promedioTexto = "Promedio por gasto: ${CurrencyUtils.formatUsd(datos.promedioPorGasto)}",
                categoriaMayorTexto = datos.categoriaMayor?.let {
                    "Categoría con mayor gasto: ${recortar(it.nombre, FormatoReporte.MAX_CARACTERES_CATEGORIA_MAYOR)}"
                } ?: "Categoría con mayor gasto: —"
            )
        )

        if (datos.gastos.isEmpty()) {
            agregar(BloqueNota(TEXTO_SIN_GASTOS))
        } else {
            paginarGrafico(datos, ::nuevaPagina, ::restante, ::agregar)
            paginarTablaResumen(
                datos, TipoResumen.CATEGORIAS, TITULO_CATEGORIAS, datos.porCategoria,
                ::nuevaPagina, ::restante, ::agregar
            )
            paginarTablaResumen(
                datos, TipoResumen.PERFILES, TITULO_PERFILES, datos.porPerfil,
                ::nuevaPagina, ::restante, ::agregar
            )
            paginarTablaGastos(datos, ::nuevaPagina, ::restante, ::agregar)
        }

        val totalPaginas = paginas.size
        val resultado = paginas.mapIndexed { indice, bloques ->
            PaginaReporte(numero = indice + 1, totalPaginas = totalPaginas, bloques = bloques.toList())
        }
        return PlanReporte(resultado)
    }

    private fun paginarGrafico(
        datos: ReporteDetalladoData,
        nuevaPagina: () -> Unit,
        restante: () -> Float,
        agregar: (BloqueReporte) -> Unit
    ) {
        var pendientes = datos.porCategoria.map { item ->
            BarraGrafico(
                nombre = recortar(item.nombre, FormatoReporte.MAX_CARACTERES_NOMBRE_GRAFICO),
                montoTexto = CurrencyUtils.formatUsd(item.total),
                porcentajeTexto = formatearPorcentaje(item.porcentaje),
                fraccion = (item.porcentaje / 100.0).toFloat().coerceIn(0f, 1f)
            )
        }
        if (pendientes.isEmpty()) return
        var continuacion = false
        while (pendientes.isNotEmpty()) {
            val titulo = if (continuacion) "$TITULO_GRAFICO (continuación)" else TITULO_GRAFICO
            val base = FormatoReporte.ALTURA_BASE_GRAFICO + FormatoReporte.MARGEN_FIN_BLOQUE
            var capacidad = ((restante() - base) / FormatoReporte.ALTURA_BARRA).toInt()
            if (capacidad < 1) {
                // En una página con contenido se abre una nueva; el paginador nunca deja una página vacía.
                nuevaPagina()
                capacidad = (((FormatoReporte.LIMITE_Y - FormatoReporte.CABECERA_CONTINUACION) - base) /
                    FormatoReporte.ALTURA_BARRA).toInt().coerceAtLeast(1)
            }
            val lote = pendientes.take(minOf(capacidad, pendientes.size))
            agregar(BloqueGrafico(titulo, lote))
            pendientes = pendientes.drop(lote.size)
            continuacion = true
            if (pendientes.isNotEmpty()) nuevaPagina()
        }
    }

    private fun paginarTablaResumen(
        datos: ReporteDetalladoData,
        tipo: TipoResumen,
        tituloBase: String,
        items: List<TotalPorcentaje>,
        nuevaPagina: () -> Unit,
        restante: () -> Float,
        agregar: (BloqueReporte) -> Unit
    ) {
        var pendientes = items.map { item ->
            FilaResumen(
                nombre = recortar(item.nombre, FormatoReporte.MAX_CARACTERES_NOMBRE_TABLA),
                montoTexto = CurrencyUtils.formatUsd(item.total),
                porcentajeTexto = formatearPorcentaje(item.porcentaje)
            )
        }
        if (pendientes.isEmpty()) return
        val totalTexto = CurrencyUtils.formatUsd(datos.total)
        val cabecera = FormatoReporte.ALTURA_TITULO + FormatoReporte.ALTURA_CABECERA_TABLA +
            FormatoReporte.MARGEN_FIN_BLOQUE
        var continuacion = false
        while (pendientes.isNotEmpty()) {
            val titulo = if (continuacion) "$tituloBase (continuación)" else tituloBase
            var capacidad = ((restante() - cabecera - FormatoReporte.ALTURA_FILA_TOTAL) /
                FormatoReporte.ALTURA_FILA).toInt()
            if (capacidad < 1) {
                if (restante() < cabecera + FormatoReporte.ALTURA_FILA_TOTAL + FormatoReporte.ALTURA_FILA) {
                    // No cabe ni una fila con su total: se pasa la tabla completa a una página nueva.
                    nuevaPagina()
                    continue
                }
                // Cabe alguna fila pero no el total: esas filas van sin total y el total pasa a la continuación.
                capacidad = ((restante() - cabecera) / FormatoReporte.ALTURA_FILA).toInt().coerceAtLeast(1)
            }
            val esUltimo = capacidad >= pendientes.size
            val lote = pendientes.take(minOf(capacidad, pendientes.size))
            agregar(
                BloqueTablaResumen(
                    tipo = tipo,
                    titulo = titulo,
                    filas = lote,
                    totalTexto = if (esUltimo) totalTexto else null
                )
            )
            pendientes = pendientes.drop(lote.size)
            continuacion = true
            if (pendientes.isNotEmpty()) nuevaPagina()
        }
    }

    private fun paginarTablaGastos(
        datos: ReporteDetalladoData,
        nuevaPagina: () -> Unit,
        restante: () -> Float,
        agregar: (BloqueReporte) -> Unit
    ) {
        var pendientes = datos.gastos.map { gasto ->
            FilaGasto(
                fecha = gasto.fechaTexto,
                categoria = recortar(gasto.categoria, FormatoReporte.MAX_CARACTERES_CATEGORIA),
                perfil = recortar(gasto.perfil, FormatoReporte.MAX_CARACTERES_PERFIL),
                descripcionLineas = envolverDescripcion(gasto.descripcion),
                quienPago = recortar(gasto.quienPago, FormatoReporte.MAX_CARACTERES_QUIEN_PAGO),
                montoTexto = CurrencyUtils.formatUsd(gasto.monto)
            )
        }
        if (pendientes.isEmpty()) return
        val totalTexto = CurrencyUtils.formatUsd(datos.total)
        val cabecera = FormatoReporte.ALTURA_TITULO + FormatoReporte.ALTURA_CABECERA_TABLA
        var continuacion = false
        while (pendientes.isNotEmpty()) {
            val titulo = if (continuacion) "$TITULO_GASTOS (continuación)"
            else "$TITULO_GASTOS (${datos.cantidadGastos})"
            val disponible = restante() - cabecera - FormatoReporte.MARGEN_FIN_BLOQUE
            val lote = mutableListOf<FilaGasto>()
            var usado = 0f
            var indice = 0
            while (indice < pendientes.size) {
                val fila = pendientes[indice]
                val esUltima = indice == pendientes.lastIndex
                val necesita = usado + fila.altura +
                    (if (esUltima) FormatoReporte.ALTURA_FILA_TOTAL else 0f)
                if (necesita > disponible) break
                lote.add(fila)
                usado += fila.altura
                indice += 1
            }
            if (lote.isEmpty()) {
                if (paginasConContenido(restante())) {
                    nuevaPagina()
                    continue
                }
                // Salvaguarda: una fila más alta que la página entera no debe provocar un bucle infinito.
                lote.add(pendientes.first())
            }
            val esUltimo = lote.size == pendientes.size
            agregar(
                BloqueTablaGastos(
                    titulo = titulo,
                    filas = lote.toList(),
                    totalTexto = if (esUltimo) totalTexto else null
                )
            )
            pendientes = pendientes.drop(lote.size)
            continuacion = true
            if (pendientes.isNotEmpty()) nuevaPagina()
        }
    }

    /**
     * Heurística para saber si la página actual ya tiene contenido (no solo la cabecera de continuación):
     * si queda menos espacio que una página de continuación completa, hay contenido previo.
     */
    private fun paginasConContenido(restanteActual: Float): Boolean =
        restanteActual < FormatoReporte.LIMITE_Y - FormatoReporte.CABECERA_CONTINUACION - 0.01f
}

/** Recorta un texto a [maxCaracteres] añadiendo "…" si hace falta. */
internal fun recortar(texto: String, maxCaracteres: Int): String {
    val limpio = texto.trim()
    if (limpio.length <= maxCaracteres) return limpio
    if (maxCaracteres <= 1) return "…"
    return limpio.take(maxCaracteres - 1).trimEnd() + "…"
}

/** Parte un texto en líneas de hasta [maxCaracteres], con un máximo de [maxLineas] (la última termina en "…"). */
internal fun envolverTexto(texto: String, maxCaracteres: Int, maxLineas: Int): List<String> {
    val limpio = texto.trim().replace(Regex("\\s+"), " ")
    if (limpio.isEmpty() || maxCaracteres < 2 || maxLineas < 1) return emptyList()

    val lineas = mutableListOf<String>()
    var actual = StringBuilder()

    fun cerrarLinea() {
        if (actual.isNotEmpty()) {
            lineas.add(actual.toString())
            actual = StringBuilder()
        }
    }

    for (palabra in limpio.split(' ')) {
        if (palabra.length > maxCaracteres) {
            cerrarLinea()
            var resto = palabra
            while (resto.length > maxCaracteres) {
                lineas.add(resto.take(maxCaracteres))
                resto = resto.drop(maxCaracteres)
            }
            actual.append(resto)
            continue
        }
        if (actual.isEmpty()) {
            actual.append(palabra)
        } else if (actual.length + 1 + palabra.length <= maxCaracteres) {
            actual.append(' ').append(palabra)
        } else {
            cerrarLinea()
            actual.append(palabra)
        }
    }
    cerrarLinea()

    if (lineas.size <= maxLineas) return lineas
    val recortadas = lineas.take(maxLineas).toMutableList()
    recortadas[maxLineas - 1] = recortar(recortadas[maxLineas - 1] + "…", maxCaracteres)
    return recortadas
}

/** Texto de la columna Descripción: vacío -> "Sin descripción"; largo -> máximo 2 líneas con "…". */
internal fun envolverDescripcion(descripcion: String): List<String> {
    if (descripcion.trim().isEmpty()) return listOf(DetalleReportePaginador.TEXTO_SIN_DESCRIPCION)
    return envolverTexto(
        descripcion,
        FormatoReporte.MAX_CARACTERES_DESCRIPCION,
        FormatoReporte.MAX_LINEAS_DESCRIPCION
    ).ifEmpty { listOf(DetalleReportePaginador.TEXTO_SIN_DESCRIPCION) }
}
