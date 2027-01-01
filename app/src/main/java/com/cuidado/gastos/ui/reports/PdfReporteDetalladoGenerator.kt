package com.cuidado.gastos.ui.reports

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.ByteArrayOutputStream

/**
 * Genera el reporte detallado en PDF con android.graphics.pdf.PdfDocument (sin librerías externas).
 *
 * No calcula datos ni decide saltos de página: recorre el [PlanReporte] que arma
 * [DetalleReportePaginador] a partir de un [ReporteDetalladoData] ya calculado.
 * El PDF simple anterior sigue disponible en [PdfReportGenerator.generar].
 */
object PdfReporteDetalladoGenerator {

    private val TEAL = Color.parseColor("#00695C")
    private val TEAL_CLARO = Color.parseColor("#E0F2F1")
    private val TEAL_MUY_CLARO = Color.parseColor("#D7EFEC")
    private val LINEA_TEAL = Color.parseColor("#B2DFDB")
    private val TEXTO = Color.parseColor("#1B1F1E")
    private val TEXTO_SUAVE = Color.parseColor("#3F4946")
    private val MUTED = Color.parseColor("#5F6B68")
    private val GRIS = Color.parseColor("#8A9491")
    private val FONDO_CABECERA = Color.parseColor("#F1F5F4")
    private val SEPARADOR = Color.parseColor("#E3E9E7")
    private val PISTA_BARRA = Color.parseColor("#ECEFF1")

    private const val TITULO_DOCUMENTO = "Reporte detallado de gastos de cuidado"
    private const val COLUMNA_TOTAL_X = FormatoReporte.MARGEN + 430f
    private const val COLUMNA_PORCENTAJE_X = FormatoReporte.DERECHA - 4f
    private const val X_BARRA = FormatoReporte.MARGEN + 164f
    private const val ANCHO_BARRA = 196f
    private const val ALTO_BARRA = 10f

    private val columnasDetalle: FloatArray = run {
        val anchos = FormatoReporte.COLUMNAS_DETALLE
        val xs = FloatArray(anchos.size)
        var x = FormatoReporte.MARGEN
        for (i in anchos.indices) {
            xs[i] = x
            x += anchos[i] + FormatoReporte.SEPARACION_COLUMNA
        }
        xs
    }

    private val titulosColumnasDetalle = arrayOf(
        "Fecha", "Categoría", "Padre/Madre", "Descripción", "Quién pagó", "Monto"
    )

    /** Punto de entrada pedido: recibe datos ya calculados y devuelve los bytes del PDF detallado. */
    fun generateDetailedPdf(datos: ReporteDetalladoData): ByteArray {
        val plan = DetalleReportePaginador.paginar(datos)
        return dibujarPlan(plan, datos)
    }

    private fun dibujarPlan(plan: PlanReporte, datos: ReporteDetalladoData): ByteArray {
        val documento = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        var paginaAbierta: PdfDocument.Page? = null
        try {
            for (pagina in plan.paginas) {
                val nueva = documento.startPage(
                    PdfDocument.PageInfo.Builder(
                        FormatoReporte.ANCHO,
                        FormatoReporte.ALTO,
                        pagina.numero
                    ).create()
                )
                paginaAbierta = nueva
                val canvas = nueva.canvas
                canvas.drawColor(Color.WHITE)

                var y = if (pagina.numero == 1) {
                    0f
                } else {
                    dibujarCabeceraContinuacion(canvas, paint, datos)
                    FormatoReporte.CABECERA_CONTINUACION
                }

                for (bloque in pagina.bloques) {
                    dibujarBloque(canvas, paint, bloque, y)
                    y += bloque.altura
                }
                dibujarPie(canvas, paint, datos, pagina.numero, pagina.totalPaginas)
                documento.finishPage(nueva)
                paginaAbierta = null
            }
            val salida = ByteArrayOutputStream()
            documento.writeTo(salida)
            return salida.toByteArray()
        } finally {
            try {
                paginaAbierta?.let { documento.finishPage(it) }
            } catch (_: Exception) {
                // La página ya pudo haberse cerrado.
            }
            documento.close()
        }
    }

    private fun dibujarBloque(canvas: Canvas, paint: Paint, bloque: BloqueReporte, top: Float) {
        when (bloque) {
            is BloquePortada -> dibujarPortada(canvas, paint, bloque)
            is BloqueResumen -> dibujarResumen(canvas, paint, bloque, top)
            is BloqueNota -> dibujarNota(canvas, paint, bloque, top)
            is BloqueGrafico -> dibujarGrafico(canvas, paint, bloque, top)
            is BloqueTablaResumen -> dibujarTablaResumen(canvas, paint, bloque, top)
            is BloqueTablaGastos -> dibujarTablaGastos(canvas, paint, bloque, top)
        }
    }

    private fun dibujarCabeceraContinuacion(canvas: Canvas, paint: Paint, datos: ReporteDetalladoData) {
        paint.style = Paint.Style.FILL
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 10.5f
        paint.textAlign = Paint.Align.LEFT
        paint.color = TEAL
        canvas.drawText(
            "Reporte detallado de gastos · ${datos.mesEtiqueta}",
            FormatoReporte.MARGEN,
            28f,
            paint
        )
        paint.color = LINEA_TEAL
        paint.strokeWidth = 1f
        paint.style = Paint.Style.STROKE
        canvas.drawLine(FormatoReporte.MARGEN, 38f, FormatoReporte.DERECHA, 38f, paint)
        paint.style = Paint.Style.FILL
        paint.typeface = Typeface.DEFAULT
    }

    private fun dibujarPie(
        canvas: Canvas,
        paint: Paint,
        datos: ReporteDetalladoData,
        numeroPagina: Int,
        totalPaginas: Int
    ) {
        val yLinea = FormatoReporte.ALTO - 40f
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.8f
        paint.color = LINEA_TEAL
        canvas.drawLine(FormatoReporte.MARGEN, yLinea, FormatoReporte.DERECHA, yLinea, paint)
        paint.style = Paint.Style.FILL
        paint.typeface = Typeface.DEFAULT
        paint.textSize = 8.5f
        paint.color = GRIS
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText(
            "Gastos de Cuidado · Generado el ${datos.generadoTexto}",
            FormatoReporte.MARGEN,
            yLinea + 16f,
            paint
        )
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText(
            "Página $numeroPagina de $totalPaginas",
            FormatoReporte.DERECHA,
            yLinea + 16f,
            paint
        )
        paint.textAlign = Paint.Align.LEFT
    }

    private fun dibujarPortada(canvas: Canvas, paint: Paint, bloque: BloquePortada) {
        paint.style = Paint.Style.FILL
        paint.color = TEAL
        canvas.drawRect(0f, 0f, FormatoReporte.ANCHO.toFloat(), 112f, paint)

        paint.textAlign = Paint.Align.LEFT
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 20f
        canvas.drawText(TITULO_DOCUMENTO, FormatoReporte.MARGEN, 44f, paint)

        paint.typeface = Typeface.DEFAULT
        paint.textSize = 12.5f
        canvas.drawText(bloque.periodo, FormatoReporte.MARGEN, 68f, paint)

        paint.textSize = 10.5f
        paint.color = TEAL_MUY_CLARO
        canvas.drawText(bloque.generado, FormatoReporte.MARGEN, 90f, paint)

        paint.color = MUTED
        paint.textSize = 9f
        var lineaY = 132f
        for (linea in bloque.filtrosLineas) {
            canvas.drawText(linea, FormatoReporte.MARGEN, lineaY, paint)
            lineaY += 13f
        }
        paint.typeface = Typeface.DEFAULT
    }

    private fun dibujarResumen(canvas: Canvas, paint: Paint, bloque: BloqueResumen, top: Float) {
        val rect = RectF(FormatoReporte.MARGEN, top, FormatoReporte.DERECHA, top + bloque.altura)
        paint.style = Paint.Style.FILL
        paint.color = TEAL_CLARO
        canvas.drawRoundRect(rect, 12f, 12f, paint)

        paint.textAlign = Paint.Align.LEFT
        paint.typeface = Typeface.DEFAULT
        paint.color = TEXTO_SUAVE
        paint.textSize = 10f
        canvas.drawText("Total del período", FormatoReporte.MARGEN + 16f, top + 22f, paint)

        paint.color = TEAL
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 24f
        canvas.drawText(bloque.totalTexto, FormatoReporte.MARGEN + 16f, top + 58f, paint)

        paint.textAlign = Paint.Align.RIGHT
        paint.textSize = 10.5f
        canvas.drawText(bloque.cantidadTexto, FormatoReporte.DERECHA - 16f, top + 24f, paint)

        paint.typeface = Typeface.DEFAULT
        paint.textSize = 9f
        paint.color = TEXTO_SUAVE
        canvas.drawText(bloque.promedioTexto, FormatoReporte.DERECHA - 16f, top + 44f, paint)
        canvas.drawText(bloque.categoriaMayorTexto, FormatoReporte.DERECHA - 16f, top + 62f, paint)
        paint.textAlign = Paint.Align.LEFT
    }

    private fun dibujarNota(canvas: Canvas, paint: Paint, bloque: BloqueNota, top: Float) {
        paint.style = Paint.Style.FILL
        paint.typeface = Typeface.DEFAULT
        paint.textSize = 10.5f
        paint.color = MUTED
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText(bloque.texto, FormatoReporte.MARGEN, top + 18f, paint)
    }

    private fun dibujarTituloSeccion(canvas: Canvas, paint: Paint, titulo: String, top: Float) {
        paint.style = Paint.Style.FILL
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 13f
        paint.color = TEAL
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText(titulo, FormatoReporte.MARGEN, top + 20f, paint)

        paint.color = LINEA_TEAL
        paint.strokeWidth = 1f
        paint.style = Paint.Style.STROKE
        canvas.drawLine(FormatoReporte.MARGEN, top + 28f, FormatoReporte.DERECHA, top + 28f, paint)
        paint.style = Paint.Style.FILL
        paint.typeface = Typeface.DEFAULT
    }

    private fun dibujarGrafico(canvas: Canvas, paint: Paint, bloque: BloqueGrafico, top: Float) {
        dibujarTituloSeccion(canvas, paint, bloque.titulo, top)
        val inicio = top + FormatoReporte.ALTURA_BASE_GRAFICO
        bloque.barras.forEachIndexed { indice, barra ->
            val filaTop = inicio + indice * FormatoReporte.ALTURA_BARRA

            paint.typeface = Typeface.DEFAULT
            paint.textSize = 9.5f
            paint.color = TEXTO
            paint.textAlign = Paint.Align.LEFT
            paint.style = Paint.Style.FILL
            canvas.drawText(barra.nombre, FormatoReporte.MARGEN, filaTop + 16f, paint)

            val rectPista = RectF(X_BARRA, filaTop + 6f, X_BARRA + ANCHO_BARRA, filaTop + 6f + ALTO_BARRA)
            paint.color = PISTA_BARRA
            canvas.drawRoundRect(rectPista, 5f, 5f, paint)

            if (barra.fraccion > 0f) {
                val ancho = (ANCHO_BARRA * barra.fraccion.coerceIn(0f, 1f)).coerceAtLeast(6f)
                paint.color = TEAL
                canvas.drawRoundRect(
                    RectF(X_BARRA, filaTop + 6f, X_BARRA + ancho, filaTop + 6f + ALTO_BARRA),
                    5f,
                    5f,
                    paint
                )
            }

            paint.color = TEXTO_SUAVE
            paint.textSize = 9f
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText(
                "${barra.porcentajeTexto} · ${barra.montoTexto}",
                FormatoReporte.DERECHA,
                filaTop + 16f,
                paint
            )
        }
        paint.textAlign = Paint.Align.LEFT
    }

    private fun dibujarTablaResumen(
        canvas: Canvas,
        paint: Paint,
        bloque: BloqueTablaResumen,
        top: Float
    ) {
        dibujarTituloSeccion(canvas, paint, bloque.titulo, top)
        val yCabecera = top + FormatoReporte.ALTURA_TITULO

        paint.style = Paint.Style.FILL
        paint.color = FONDO_CABECERA
        canvas.drawRect(
            FormatoReporte.MARGEN,
            yCabecera,
            FormatoReporte.DERECHA,
            yCabecera + FormatoReporte.ALTURA_CABECERA_TABLA,
            paint
        )

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 8.5f
        paint.color = MUTED
        val yTextoCabecera = yCabecera + 16f
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText(
            if (bloque.tipo == TipoResumen.CATEGORIAS) "Categoría" else "Padre / madre",
            FormatoReporte.MARGEN + 6f,
            yTextoCabecera,
            paint
        )
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Total", COLUMNA_TOTAL_X, yTextoCabecera, paint)
        canvas.drawText("%", COLUMNA_PORCENTAJE_X, yTextoCabecera, paint)

        var y = yCabecera + FormatoReporte.ALTURA_CABECERA_TABLA
        for (fila in bloque.filas) {
            paint.typeface = Typeface.DEFAULT
            paint.textSize = 10f
            paint.color = TEXTO
            paint.textAlign = Paint.Align.LEFT
            canvas.drawText(fila.nombre, FormatoReporte.MARGEN + 6f, y + 15f, paint)

            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.color = TEAL
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText(fila.montoTexto, COLUMNA_TOTAL_X, y + 15f, paint)

            paint.typeface = Typeface.DEFAULT
            paint.color = MUTED
            canvas.drawText(fila.porcentajeTexto, COLUMNA_PORCENTAJE_X, y + 15f, paint)

            y += FormatoReporte.ALTURA_FILA
            dibujarSeparador(canvas, paint, y)
        }

        val total = bloque.totalTexto
        if (total != null) {
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 10f
            paint.color = TEXTO
            paint.textAlign = Paint.Align.LEFT
            canvas.drawText("Total", FormatoReporte.MARGEN + 6f, y + 17f, paint)

            paint.color = TEAL
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText(total, COLUMNA_TOTAL_X, y + 17f, paint)

            paint.typeface = Typeface.DEFAULT
            paint.color = MUTED
            canvas.drawText("100.0%", COLUMNA_PORCENTAJE_X, y + 17f, paint)
        }
        paint.textAlign = Paint.Align.LEFT
        paint.typeface = Typeface.DEFAULT
    }

    private fun dibujarTablaGastos(
        canvas: Canvas,
        paint: Paint,
        bloque: BloqueTablaGastos,
        top: Float
    ) {
        dibujarTituloSeccion(canvas, paint, bloque.titulo, top)
        val yCabecera = top + FormatoReporte.ALTURA_TITULO

        paint.style = Paint.Style.FILL
        paint.color = FONDO_CABECERA
        canvas.drawRect(
            FormatoReporte.MARGEN,
            yCabecera,
            FormatoReporte.DERECHA,
            yCabecera + FormatoReporte.ALTURA_CABECERA_TABLA,
            paint
        )

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 7.5f
        paint.color = MUTED
        for (i in titulosColumnasDetalle.indices) {
            if (i == titulosColumnasDetalle.lastIndex) {
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText(
                    titulosColumnasDetalle[i],
                    columnasDetalle[i] + FormatoReporte.COLUMNAS_DETALLE[i],
                    yCabecera + 16f,
                    paint
                )
            } else {
                paint.textAlign = Paint.Align.LEFT
                canvas.drawText(
                    titulosColumnasDetalle[i],
                    columnasDetalle[i] + 4f,
                    yCabecera + 16f,
                    paint
                )
            }
        }

        var y = yCabecera + FormatoReporte.ALTURA_CABECERA_TABLA
        for (fila in bloque.filas) {
            paint.typeface = Typeface.DEFAULT
            paint.textSize = 8f
            paint.color = TEXTO
            paint.textAlign = Paint.Align.LEFT
            paint.style = Paint.Style.FILL

            val base = y + 13f
            canvas.drawText(fila.fecha, columnasDetalle[0] + 4f, base, paint)
            canvas.drawText(fila.categoria, columnasDetalle[1] + 4f, base, paint)
            canvas.drawText(fila.perfil, columnasDetalle[2] + 4f, base, paint)
            fila.descripcionLineas.forEachIndexed { indiceLinea, linea ->
                canvas.drawText(
                    linea,
                    columnasDetalle[3] + 4f,
                    base + indiceLinea * FilaGasto.ALTURA_LINEA_DESCRIPCION,
                    paint
                )
            }

            paint.textSize = 7.5f
            paint.color = MUTED
            canvas.drawText(fila.quienPago, columnasDetalle[4] + 2f, base, paint)

            paint.textSize = 8.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.color = TEAL
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText(
                fila.montoTexto,
                columnasDetalle[5] + FormatoReporte.COLUMNAS_DETALLE[5],
                base,
                paint
            )

            y += fila.altura
            dibujarSeparador(canvas, paint, y)
        }

        val total = bloque.totalTexto
        if (total != null) {
            paint.style = Paint.Style.FILL
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 9.5f
            paint.color = TEXTO
            paint.textAlign = Paint.Align.LEFT
            canvas.drawText("Total", FormatoReporte.MARGEN + 4f, y + 17f, paint)

            paint.textSize = 10.5f
            paint.color = TEAL
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText(total, FormatoReporte.DERECHA, y + 17f, paint)
        }
        paint.textAlign = Paint.Align.LEFT
        paint.typeface = Typeface.DEFAULT
        paint.style = Paint.Style.FILL
    }

    private fun dibujarSeparador(canvas: Canvas, paint: Paint, y: Float) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.6f
        paint.color = SEPARADOR
        canvas.drawLine(FormatoReporte.MARGEN, y, FormatoReporte.DERECHA, y, paint)
        paint.style = Paint.Style.FILL
    }
}
