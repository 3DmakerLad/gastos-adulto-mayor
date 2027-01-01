package com.cuidado.gastos.ui.reports

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.cuidado.gastos.util.CurrencyUtils
import java.io.ByteArrayOutputStream

/** Genera el reporte mensual en PDF con android.graphics.pdf.PdfDocument (sin librerias externas). */
object PdfReportGenerator {

    private const val ANCHO = 595
    private const val ALTO = 842
    private const val MARGEN = 40f

    fun generar(reporte: ReporteData): ByteArray {
        val documento = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        var numeroPagina = 0
        var pagina: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var y = 0f

        fun nuevaPagina(conCabecera: Boolean) {
            pagina?.let { documento.finishPage(it) }
            numeroPagina += 1
            val nueva = documento.startPage(
                PdfDocument.PageInfo.Builder(ANCHO, ALTO, numeroPagina).create()
            )
            pagina = nueva
            val c = nueva.canvas
            canvas = c
            c.drawColor(Color.WHITE)
            paint.textAlign = Paint.Align.LEFT
            if (conCabecera) {
                paint.color = Color.parseColor("#00695C")
                paint.style = Paint.Style.FILL
                c.drawRect(0f, 0f, ANCHO.toFloat(), 96f, paint)
                paint.color = Color.WHITE
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.textSize = 21f
                c.drawText("Reporte de gastos de cuidado", MARGEN, 45f, paint)
                paint.typeface = Typeface.DEFAULT
                paint.textSize = 13f
                c.drawText(reporte.mesEtiqueta, MARGEN, 70f, paint)
                y = 128f
            } else {
                paint.color = Color.parseColor("#00695C")
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.textSize = 12f
                c.drawText("Reporte de gastos · ${reporte.mesEtiqueta}", MARGEN, 34f, paint)
                y = 64f
            }
            paint.typeface = Typeface.DEFAULT
        }

        fun verificarEspacio(necesario: Float) {
            if (y + necesario > ALTO - 56f) nuevaPagina(false)
        }

        fun dibujarTituloSeccion(titulo: String) {
            verificarEspacio(50f)
            val c = canvas ?: return
            paint.color = Color.parseColor("#00695C")
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 15f
            paint.textAlign = Paint.Align.LEFT
            c.drawText(titulo, MARGEN, y, paint)
            y += 10f
            paint.color = Color.parseColor("#B2DFDB")
            paint.strokeWidth = 1.2f
            paint.style = Paint.Style.STROKE
            c.drawLine(MARGEN, y, ANCHO - MARGEN, y, paint)
            paint.style = Paint.Style.FILL
            y += 22f
            paint.typeface = Typeface.DEFAULT
        }

        fun dibujarFilas(items: List<ReporteItem>, textoVacio: String) {
            val c = canvas ?: return
            if (items.isEmpty()) {
                paint.color = Color.parseColor("#5F6B68")
                paint.textSize = 12f
                paint.textAlign = Paint.Align.LEFT
                c.drawText(textoVacio, MARGEN, y, paint)
                y += 24f
                return
            }
            for (item in items) {
                verificarEspacio(26f)
                val canvasActual = canvas ?: return
                paint.color = Color.parseColor("#1B1F1E")
                paint.textSize = 12.5f
                paint.textAlign = Paint.Align.LEFT
                canvasActual.drawText(item.nombre, MARGEN, y, paint)
                paint.color = Color.parseColor("#00695C")
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.textAlign = Paint.Align.RIGHT
                canvasActual.drawText(CurrencyUtils.formatUsd(item.total), ANCHO - MARGEN, y, paint)
                paint.typeface = Typeface.DEFAULT
                paint.textAlign = Paint.Align.LEFT
                y += 24f
            }
        }

        try {
            nuevaPagina(true)
            val c0 = canvas ?: return ByteArray(0)

            // Tarjeta de total del mes
            val rect = RectF(MARGEN, y, ANCHO - MARGEN, y + 86f)
            paint.color = Color.parseColor("#E0F2F1")
            paint.style = Paint.Style.FILL
            c0.drawRoundRect(rect, 14f, 14f, paint)

            paint.color = Color.parseColor("#3F4946")
            paint.textSize = 12f
            paint.textAlign = Paint.Align.LEFT
            c0.drawText("Total de ${reporte.mesEtiqueta}", MARGEN + 18f, y + 28f, paint)

            paint.color = Color.parseColor("#00695C")
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 30f
            c0.drawText(CurrencyUtils.formatUsd(reporte.total), MARGEN + 18f, y + 66f, paint)

            paint.typeface = Typeface.DEFAULT
            paint.color = Color.parseColor("#3F4946")
            paint.textSize = 12f
            paint.textAlign = Paint.Align.RIGHT
            c0.drawText(
                if (reporte.cantidadGastos == 1) "1 gasto registrado" else "${reporte.cantidadGastos} gastos registrados",
                ANCHO - MARGEN - 18f,
                y + 66f,
                paint
            )
            paint.textAlign = Paint.Align.LEFT
            y += 118f

            dibujarTituloSeccion("Total por categoría")
            dibujarFilas(reporte.porCategoria, "Sin gastos registrados en este mes.")

            y += 16f
            dibujarTituloSeccion("Total por padre / madre")
            dibujarFilas(reporte.porPerfil, "Sin gastos registrados en este mes.")

            // Pie de pagina
            val cFin = canvas ?: return ByteArray(0)
            paint.color = Color.parseColor("#8A9491")
            paint.textSize = 9.5f
            paint.textAlign = Paint.Align.LEFT
            cFin.drawText(
                "Gastos de Cuidado · Datos guardados solo en este celular",
                MARGEN,
                ALTO - 28f,
                paint
            )

            pagina?.let { documento.finishPage(it) }
            pagina = null

            val salida = ByteArrayOutputStream()
            documento.writeTo(salida)
            return salida.toByteArray()
        } finally {
            try {
                pagina?.let { documento.finishPage(it) }
            } catch (_: Exception) {
                // La pagina ya pudo haberse cerrado.
            }
            documento.close()
        }
    }
}
