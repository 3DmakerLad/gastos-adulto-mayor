package com.cuidado.gastos

import com.cuidado.gastos.data.local.ExpenseEntity
import com.cuidado.gastos.ui.reports.BloqueGrafico
import com.cuidado.gastos.ui.reports.BloqueNota
import com.cuidado.gastos.ui.reports.BloquePortada
import com.cuidado.gastos.ui.reports.BloqueResumen
import com.cuidado.gastos.ui.reports.BloqueTablaGastos
import com.cuidado.gastos.ui.reports.BloqueTablaResumen
import com.cuidado.gastos.ui.reports.DetalleReporteBuilder
import com.cuidado.gastos.ui.reports.DetalleReportePaginador
import com.cuidado.gastos.ui.reports.FiltrosReporte
import com.cuidado.gastos.ui.reports.FormatoReporte
import com.cuidado.gastos.ui.reports.QUIEN_PAGO_NO_REGISTRADO
import com.cuidado.gastos.ui.reports.ReporteDetalladoData
import com.cuidado.gastos.ui.reports.TipoResumen
import com.cuidado.gastos.ui.reports.formatearPorcentaje
import com.cuidado.gastos.util.CurrencyUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

class ReporteDetalladoTest {

    private val zona: ZoneId = ZoneId.of("America/Guayaquil")
    private val categorias = mapOf(1L to "Medicinas", 2L to "Consulta médica", 3L to "Transporte")
    private val perfiles = mapOf(1L to "Papá", 2L to "Mamá", 3L to "Ambos")
    private val diciembre = YearMonth.of(2026, 12)
    private val generado = ms(2026, 12, 31, 9, 45)

    private fun ms(y: Int, m: Int, d: Int, h: Int = 10, min: Int = 0): Long =
        LocalDateTime.of(y, m, d, h, min).atZone(zona).toInstant().toEpochMilli()

    private fun gasto(
        id: Long,
        monto: Double,
        fecha: Long,
        categoria: Long = 1L,
        perfil: Long? = 1L,
        descripcion: String = ""
    ) = ExpenseEntity(
        id = id,
        amount = monto,
        date = fecha,
        categoryId = categoria,
        description = descripcion,
        parentId = perfil
    )

    private fun construir(
        gastos: List<ExpenseEntity>,
        ym: YearMonth = diciembre,
        filtros: FiltrosReporte? = null
    ): ReporteDetalladoData = DetalleReporteBuilder.construir(
        gastos = gastos,
        categorias = categorias,
        perfiles = perfiles,
        yearMonth = ym,
        generadoEn = generado,
        zona = zona,
        filtros = filtros
    )

    private val gastosBase = listOf(
        gasto(1, 50.00, ms(2026, 12, 15), 1, 1, "Medicinas gripe"),
        gasto(2, 25.00, ms(2026, 12, 10), 1, 2, "Jarabe para la tos"),
        gasto(3, 25.00, ms(2026, 12, 5), 2, null, "Consulta de control"),
        gasto(4, 80.00, ms(2026, 12, 3), 3, 2, "Taxi a la clínica"),
        gasto(5, 999.00, ms(2026, 11, 28), 1, 1, "Gasto de noviembre")
    )

    // ---------- Totales y porcentajes ----------

    @Test
    fun totalesYPorcentajesPorCategoria() {
        val datos = construir(gastosBase)
        // Solo diciembre: 50 + 25 + 25 + 80 = 180
        assertEquals(180.0, datos.total, 0.001)
        assertEquals(4, datos.cantidadGastos)
        assertEquals(45.0, datos.promedioPorGasto, 0.001)

        // Medicinas 75, Transporte 80, Consulta médica 25 -> ordenados de mayor a menor
        assertEquals(3, datos.porCategoria.size)
        assertEquals("Transporte", datos.porCategoria[0].nombre)
        assertEquals(80.0, datos.porCategoria[0].total, 0.001)
        assertEquals("Medicinas", datos.porCategoria[1].nombre)
        assertEquals(75.0, datos.porCategoria[1].total, 0.001)
        assertEquals("Consulta médica", datos.porCategoria[2].nombre)
        assertEquals(25.0, datos.porCategoria[2].total, 0.001)

        // Porcentajes: 80/180 = 44.444 %, 75/180 = 41.667 %, 25/180 = 13.889 %
        assertEquals(44.4444, datos.porCategoria[0].porcentaje, 0.001)
        assertEquals(41.6667, datos.porCategoria[1].porcentaje, 0.001)
        assertEquals(13.8889, datos.porCategoria[2].porcentaje, 0.001)
        assertEquals(100.0, datos.porCategoria.sumOf { it.porcentaje }, 0.001)
        assertEquals(datos.total, datos.porCategoria.sumOf { it.total }, 0.001)

        assertNotNull(datos.categoriaMayor)
        assertEquals("Transporte", datos.categoriaMayor?.nombre)
    }

    @Test
    fun totalesPorPerfilIncluyeSinAsignar() {
        val gastos = listOf(
            gasto(1, 50.00, ms(2026, 12, 15), 1, 1),
            gasto(2, 30.00, ms(2026, 12, 14), 1, 2),
            gasto(3, 20.00, ms(2026, 12, 13), 2, null)
        )
        val datos = construir(gastos)
        assertEquals(100.0, datos.total, 0.001)
        assertEquals(3, datos.porPerfil.size)
        assertEquals("Papá", datos.porPerfil[0].nombre)
        assertEquals(50.0, datos.porPerfil[0].porcentaje, 0.001)
        assertEquals("Mamá", datos.porPerfil[1].nombre)
        assertEquals(30.0, datos.porPerfil[1].porcentaje, 0.001)
        assertEquals("Sin asignar", datos.porPerfil[2].nombre)
        assertEquals(20.0, datos.porPerfil[2].total, 0.001)
        assertEquals(20.0, datos.porPerfil[2].porcentaje, 0.001)
        assertEquals(100.0, datos.porPerfil.sumOf { it.total }, 0.001)
        assertEquals(100.0, datos.porPerfil.sumOf { it.porcentaje }, 0.001)
    }

    @Test
    fun porcentajesCuandoNoHayGastosOSoloUnaCategoria() {
        assertEquals(0.0, DetalleReporteBuilder.porcentaje(10.0, 0.0), 0.0)

        val vacio = construir(emptyList())
        assertEquals(0.0, vacio.total, 0.0)
        assertEquals(0, vacio.cantidadGastos)
        assertEquals(0.0, vacio.promedioPorGasto, 0.0)
        assertNull(vacio.categoriaMayor)
        assertTrue(vacio.porCategoria.isEmpty())
        assertTrue(vacio.porPerfil.isEmpty())
        assertTrue(vacio.gastos.isEmpty())

        val soloUno = construir(listOf(gasto(1, 12.50, ms(2026, 12, 20), 3, 2, "Bus")))
        assertEquals(1, soloUno.porCategoria.size)
        assertEquals(100.0, soloUno.porCategoria[0].porcentaje, 0.001)
        assertEquals(100.0, soloUno.porPerfil[0].porcentaje, 0.001)
        assertEquals("Transporte", soloUno.categoriaMayor?.nombre)
    }

    @Test
    fun formatoDePorcentaje() {
        assertEquals("0.0%", formatearPorcentaje(0.0))
        assertEquals("75.0%", formatearPorcentaje(75.0))
        assertEquals("100.0%", formatearPorcentaje(100.0))
        assertEquals("33.3%", formatearPorcentaje(33.3333))
        assertEquals("12.3%", formatearPorcentaje(12.34))
        assertEquals("44.4%", formatearPorcentaje(44.4444))
    }

    // ---------- Nombre de archivo, período y filtros ----------

    @Test
    fun nombreDeArchivoConFechaYHora() {
        assertEquals(
            "reporte_gastos_2026-12-31_0945.pdf",
            DetalleReporteBuilder.nombreArchivo(generado, zona)
        )
        assertEquals(
            "reporte_gastos_2026-01-05_2359.pdf",
            DetalleReporteBuilder.nombreArchivo(ms(2026, 1, 5, 23, 59), zona)
        )
        assertEquals(
            "reporte_gastos_2027-02-03_0705.pdf",
            DetalleReporteBuilder.nombreArchivo(ms(2027, 2, 3, 7, 5), zona)
        )
        assertEquals("reporte_gastos_2026-12-31_0945.pdf", construir(gastosBase).nombreArchivo)

        val datos = construir(gastosBase)
        val actualizado = DetalleReporteBuilder.conGeneradoEn(datos, ms(2027, 1, 2, 7, 5), zona)
        assertEquals("02/01/2027 07:05", actualizado.generadoTexto)
        assertEquals("reporte_gastos_2027-01-02_0705.pdf", actualizado.nombreArchivo)
        // El resto de los datos no cambia al refrescar la fecha de generación.
        assertEquals(datos.total, actualizado.total, 0.0)
        assertEquals(datos.gastos.size, actualizado.gastos.size)
        assertEquals(datos.generadoTexto, "31/12/2026 09:45")
    }

    @Test
    fun periodoYFechaDeGeneracion() {
        val datos = construir(gastosBase)
        assertEquals(2026, datos.year)
        assertEquals(12, datos.month)
        assertEquals("Diciembre 2026", datos.mesEtiqueta)
        assertEquals("Del 01/12/2026 al 31/12/2026", datos.periodoTexto)
        assertEquals(ms(2026, 12, 1, 0, 0), datos.fechaDesde)
        assertEquals(ms(2027, 1, 1, 0, 0) - 1, datos.fechaHasta)
        assertEquals("31/12/2026 09:45", datos.generadoTexto)
        assertEquals("Diciembre 2026", datos.filtros.periodo)

        val febrero = construir(gastosBase, YearMonth.of(2028, 2))
        assertEquals("Del 01/02/2028 al 29/02/2028", febrero.periodoTexto)
        assertEquals("Febrero 2028", febrero.mesEtiqueta)
    }

    @Test
    fun filtrosAplicadosSeReflejanEnLosDatosYEnElPlan() {
        val porDefecto = construir(gastosBase)
        assertTrue(porDefecto.filtros.resumen().contains("Período: Diciembre 2026"))
        assertTrue(porDefecto.filtros.resumen().contains("Categorías: Todas las categorías"))
        assertTrue(porDefecto.filtros.resumen().contains("Perfiles: Todos los perfiles"))

        val filtrado = construir(
            gastosBase,
            filtros = FiltrosReporte(
                periodo = "Diciembre 2026",
                categorias = "Medicinas",
                perfiles = "Papá"
            )
        )
        assertTrue(filtrado.filtros.resumen().contains("Categorías: Medicinas"))
        assertTrue(filtrado.filtros.resumen().contains("Perfiles: Papá"))

        val plan = DetalleReportePaginador.paginar(filtrado)
        val portada = plan.bloques().filterIsInstance<BloquePortada>().single()
        assertEquals("Del 01/12/2026 al 31/12/2026", portada.periodo)
        assertEquals("Generado: 31/12/2026 09:45", portada.generado)
        val filtrosImpresos = portada.filtrosLineas.joinToString(" ")
        assertTrue(filtrosImpresos.contains("Filtros aplicados"))
        assertTrue(filtrosImpresos.contains("Categorías: Medicinas"))
        assertTrue(filtrosImpresos.contains("Perfiles: Papá"))
        assertTrue(portada.filtrosLineas.size <= FormatoReporte.MAX_LINEAS_FILTROS)
    }

    // ---------- Detalle de gastos ----------

    @Test
    fun detalleDeGastosCompletoYOrdenado() {
        val gastos = listOf(
            gasto(1, 10.00, ms(2026, 12, 10, 10), 1, 1, "  Jarabe para la tos  "),
            gasto(2, 20.00, ms(2026, 12, 15, 9), 2, null, ""),
            gasto(3, 30.00, ms(2026, 12, 15, 11), 2, 2, "Control"),
            gasto(4, 40.00, ms(2026, 12, 15, 11), 99, 99, "Categoría y perfil borrados"),
            gasto(5, 999.00, ms(2026, 11, 30, 23), 1, 1, "Noviembre"),
            gasto(6, 999.00, ms(2027, 1, 1, 0), 1, 1, "Enero")
        )
        val datos = construir(gastos)

        assertEquals(100.0, datos.total, 0.001)
        assertEquals(4, datos.cantidadGastos)
        // Orden: fecha descendente y, a igual fecha, id descendente.
        assertEquals(listOf(4L, 3L, 2L, 1L), datos.gastos.map { it.id })

        val primero = datos.gastos[0]
        assertEquals("15/12/2026", primero.fechaTexto)
        assertEquals("Sin categoría", primero.categoria)
        assertEquals("Sin asignar", primero.perfil)
        assertEquals("Categoría y perfil borrados", primero.descripcion)
        assertEquals(40.0, primero.monto, 0.0)
        assertEquals(QUIEN_PAGO_NO_REGISTRADO, primero.quienPago)
        assertEquals("No registrado", primero.quienPago)

        val segundo = datos.gastos[1]
        assertEquals(3L, segundo.id)
        assertEquals("Consulta médica", segundo.categoria)
        assertEquals("Mamá", segundo.perfil)
        assertEquals("Control", segundo.descripcion)
        assertEquals(30.0, segundo.monto, 0.0)
        assertEquals(QUIEN_PAGO_NO_REGISTRADO, segundo.quienPago)

        val tercero = datos.gastos[2]
        assertEquals(2L, tercero.id)
        assertEquals("Consulta médica", tercero.categoria)
        assertEquals("Sin asignar", tercero.perfil)
        assertEquals("", tercero.descripcion)
        assertEquals(20.0, tercero.monto, 0.0)

        val cuarto = datos.gastos[3]
        assertEquals("10/12/2026", cuarto.fechaTexto)
        assertEquals("Medicinas", cuarto.categoria)
        assertEquals("Papá", cuarto.perfil)
        assertEquals("Jarabe para la tos", cuarto.descripcion)
        assertTrue(datos.gastos.all { it.quienPago == "No registrado" })
    }

    // ---------- Plan de páginas ----------

    @Test
    fun planContieneTodasLasSecciones() {
        val datos = construir(gastosBase, diciembre, FiltrosReporte(periodo = "Diciembre 2026"))
        val plan = DetalleReportePaginador.paginar(datos)

        // Numeración consecutiva y total coherente en todas las páginas.
        assertEquals((1..plan.totalPaginas).toList(), plan.paginas.map { it.numero })
        assertTrue(plan.paginas.all { it.totalPaginas == plan.totalPaginas })
        assertTrue(plan.paginas.all { it.bloques.isNotEmpty() })

        val bloques = plan.bloques()
        val portada = bloques.filterIsInstance<BloquePortada>().single()
        assertEquals("Reporte detallado de gastos de cuidado", portada.titulo)
        assertEquals("Del 01/12/2026 al 31/12/2026", portada.periodo)
        assertEquals("Generado: 31/12/2026 09:45", portada.generado)

        val resumen = bloques.filterIsInstance<BloqueResumen>().single()
        assertEquals("$180.00", resumen.totalTexto)
        assertEquals("4 gastos registrados", resumen.cantidadTexto)
        assertEquals("Promedio por gasto: $45.00", resumen.promedioTexto)
        assertEquals("Categoría con mayor gasto: Transporte", resumen.categoriaMayorTexto)

        val grafico = bloques.filterIsInstance<BloqueGrafico>().single()
        assertEquals("Distribución por categoría", grafico.titulo)
        assertEquals(3, grafico.barras.size)
        assertEquals("Transporte", grafico.barras[0].nombre)
        assertEquals("44.4%", grafico.barras[0].porcentajeTexto)
        assertEquals("$80.00", grafico.barras[0].montoTexto)
        assertEquals(80f / 180f, grafico.barras[0].fraccion, 0.001f)

        val tablasResumen = bloques.filterIsInstance<BloqueTablaResumen>()
        val categorias = tablasResumen.filter { it.tipo == TipoResumen.CATEGORIAS }
        assertEquals(1, categorias.size)
        assertEquals("Total por categoría", categorias[0].titulo)
        assertEquals(listOf("Transporte", "Medicinas", "Consulta médica"), categorias[0].filas.map { it.nombre })
        assertEquals(listOf("$80.00", "$75.00", "$25.00"), categorias[0].filas.map { it.montoTexto })
        assertEquals(listOf("44.4%", "41.7%", "13.9%"), categorias[0].filas.map { it.porcentajeTexto })
        assertEquals("$180.00", categorias[0].totalTexto)

        val perfilesTabla = tablasResumen.filter { it.tipo == TipoResumen.PERFILES }.single()
        assertEquals("Total por padre / madre", perfilesTabla.titulo)
        assertEquals(listOf("Mamá", "Papá", "Sin asignar"), perfilesTabla.filas.map { it.nombre })
        assertEquals(listOf("$105.00", "$50.00", "$25.00"), perfilesTabla.filas.map { it.montoTexto })
        assertEquals("$180.00", perfilesTabla.totalTexto)

        val bloquesDetalle = bloques.filterIsInstance<BloqueTablaGastos>()
        assertEquals("Detalle de gastos (4)", bloquesDetalle.first().titulo)
        bloquesDetalle.drop(1).forEach { assertTrue(it.titulo, it.titulo.contains("(continuación)")) }
        assertEquals("$180.00", bloquesDetalle.last().totalTexto)
        // La fila de total solo va en el último bloque del detalle (la tabla puede partirse entre páginas).
        assertEquals(1, bloquesDetalle.count { it.totalTexto != null })
        val detalle = bloquesDetalle.flatMap { it.filas }
        assertEquals(4, detalle.size)
        // Orden fecha descendente: 15/12, 10/12, 05/12, 03/12
        assertEquals(
            listOf("15/12/2026", "10/12/2026", "05/12/2026", "03/12/2026"),
            detalle.map { it.fecha }
        )
        assertEquals(
            listOf("Medicinas", "Medicinas", "Consulta médica", "Transporte"),
            detalle.map { it.categoria }
        )
        assertEquals(
            listOf("Papá", "Mamá", "Sin asignar", "Mamá"),
            detalle.map { it.perfil }
        )
        assertEquals(
            listOf("$50.00", "$25.00", "$25.00", "$80.00"),
            detalle.map { it.montoTexto }
        )
        assertTrue(detalle.all { it.quienPago == "No registrado" })
        assertEquals(listOf("Medicinas gripe"), detalle[0].descripcionLineas)
        assertEquals(listOf("Jarabe para la tos"), detalle[1].descripcionLineas)
        // La primera página contiene portada + resumen + gráfico + tablas de resumen.
        val primera = plan.paginas.first().bloques
        assertTrue(primera[0] is BloquePortada)
        assertTrue(primera[1] is BloqueResumen)
        assertTrue(primera.any { it is BloqueGrafico })
    }

    @Test
    fun paginacionExtensaRepiteCabeceraYRespetaLimites() {
        // 40 gastos con descripción larga (2 líneas cada uno) para forzar varias páginas de detalle.
        val descripcionLarga = "Compra de medicamentos en la farmacia del barrio con receta médica " +
            "y control de la tensión arterial del adulto mayor"
        val gastos = (1..40).map { i ->
            gasto(
                id = i.toLong(),
                monto = i.toDouble(),
                fecha = ms(2026, 12, 15, 10, 0),
                categoria = ((i % 3) + 1).toLong(),
                perfil = when (i % 3) {
                    0 -> 1L
                    1 -> 2L
                    else -> null
                },
                descripcion = descripcionLarga
            )
        }
        val datos = construir(gastos)
        val plan = DetalleReportePaginador.paginar(datos)

        assertTrue("Debe haber varias páginas", plan.totalPaginas >= 3)
        assertEquals((1..plan.totalPaginas).toList(), plan.paginas.map { it.numero })
        assertTrue(plan.paginas.all { it.totalPaginas == plan.totalPaginas })

        // Ninguna página excede el área útil (la primera arranca arriba; las demás llevan cabecera compacta).
        plan.paginas.forEach { pagina ->
            val usado = pagina.bloques.sumOf { it.altura.toDouble() }
            val offset = if (pagina.numero == 1) 0.0 else FormatoReporte.CABECERA_CONTINUACION.toDouble()
            val limite = FormatoReporte.LIMITE_Y.toDouble() + 0.01
            assertTrue(
                "Página ${pagina.numero} se pasa del límite: ${usado + offset}",
                usado + offset <= limite
            )
        }

        val bloquesGastos = plan.bloques().filterIsInstance<BloqueTablaGastos>()
        assertTrue("La tabla de detalle debe partirse en varias páginas", bloquesGastos.size >= 3)
        assertEquals("Detalle de gastos (40)", bloquesGastos.first().titulo)
        bloquesGastos.drop(1).forEach {
            assertTrue(it.titulo, it.titulo.contains("(continuación)"))
            assertTrue(it.filas.isNotEmpty())
        }
        // Solo el último bloque de detalle lleva la fila de total.
        assertEquals(1, bloquesGastos.count { it.totalTexto != null })
        assertEquals("$820.00", bloquesGastos.last().totalTexto)

        // Las filas aparecen una sola vez, en orden (id 40 -> id 1, monto = id) y con la columna de pagador.
        val filas = bloquesGastos.flatMap { it.filas }
        assertEquals(40, filas.size)
        assertEquals(
            (40 downTo 1).map { CurrencyUtils.formatUsd(it.toDouble()) },
            filas.map { it.montoTexto }
        )
        assertTrue(filas.all { it.quienPago == "No registrado" })
        // Descripción larga: máximo 2 líneas por fila, dentro del ancho y con "…" al final.
        filas.forEach { fila ->
            assertTrue(fila.descripcionLineas.size in 1..FormatoReporte.MAX_LINEAS_DESCRIPCION)
            assertTrue(fila.descripcionLineas.all { it.length <= FormatoReporte.MAX_CARACTERES_DESCRIPCION })
            assertEquals(2, fila.descripcionLineas.size)
            assertTrue(fila.descripcionLineas.last().endsWith("…"))
        }
        // Las páginas que continúan el detalle lo hacen con la tabla al inicio (cabecera de columnas repetida).
        plan.paginas.drop(1).forEach { pagina ->
            assertTrue(pagina.bloques.first() is BloqueTablaGastos)
        }
    }

    @Test
    fun graficoExtensoSeReparteEnVariasPaginas() {
        val categoriasMuchas = (1L..30L).associateWith { "Categoría $it" }
        val gastos = (1L..30L).map { i ->
            gasto(i, i.toDouble(), ms(2026, 12, 10), i, 1L, "Gasto $i")
        }
        val datos = DetalleReporteBuilder.construir(
            gastos = gastos,
            categorias = categoriasMuchas,
            perfiles = perfiles,
            yearMonth = diciembre,
            generadoEn = generado,
            zona = zona
        )
        val plan = DetalleReportePaginador.paginar(datos)
        val graficos = plan.bloques().filterIsInstance<BloqueGrafico>()
        assertTrue(graficos.size >= 2)
        assertEquals("Distribución por categoría", graficos.first().titulo)
        graficos.drop(1).forEach { assertTrue(it.titulo.contains("(continuación)")) }
        val barras = graficos.flatMap { it.barras }
        assertEquals(30, barras.size)
        assertEquals(30, barras.map { it.nombre }.toSet().size)
        barras.forEach {
            assertTrue(it.nombre.length <= FormatoReporte.MAX_CARACTERES_NOMBRE_GRAFICO)
            assertTrue(it.fraccion in 0f..1f)
        }
        // Las tablas de resumen siguen apareciendo completas (30 filas de categorías, 1 de perfil).
        val tablas = plan.bloques().filterIsInstance<BloqueTablaResumen>()
        val filasCategorias = tablas.filter { it.tipo == TipoResumen.CATEGORIAS }.flatMap { it.filas }
        assertEquals(30, filasCategorias.size)
        assertEquals(1, tablas.filter { it.tipo == TipoResumen.CATEGORIAS }.count { it.totalTexto != null })
        val gastosTabla = plan.bloques().filterIsInstance<BloqueTablaGastos>().flatMap { it.filas }
        assertEquals(30, gastosTabla.size)
    }

    @Test
    fun sinGastosElPlanMuestraNotaYNoTablas() {
        val datos = DetalleReporteBuilder.construir(
            gastos = emptyList(),
            categorias = categorias,
            perfiles = perfiles,
            yearMonth = diciembre,
            generadoEn = generado,
            zona = zona
        )
        val plan = DetalleReportePaginador.paginar(datos)
        assertEquals(1, plan.totalPaginas)
        val bloques = plan.paginas.single().bloques
        assertEquals(3, bloques.size)
        assertTrue(bloques[0] is BloquePortada)
        assertTrue(bloques[1] is BloqueResumen)
        val resumen = bloques[1] as BloqueResumen
        assertEquals("$0.00", resumen.totalTexto)
        assertEquals("0 gastos registrados", resumen.cantidadTexto)
        assertEquals("Promedio por gasto: $0.00", resumen.promedioTexto)
        assertEquals("Categoría con mayor gasto: —", resumen.categoriaMayorTexto)
        val nota = bloques[2] as BloqueNota
        assertEquals("No hay gastos registrados en este período.", nota.texto)
        assertTrue(plan.bloques().none { it is BloqueTablaGastos || it is BloqueTablaResumen || it is BloqueGrafico })

        // Si solo hay gastos de otro mes, el reporte de diciembre también queda vacío.
        val otroMes = construir(listOf(gasto(1, 10.0, ms(2026, 11, 15), 1, 1, "Noviembre")))
        val planOtro = DetalleReportePaginador.paginar(otroMes)
        assertTrue(planOtro.bloques().any { it is BloqueNota })
        assertTrue(planOtro.bloques().none { it is BloqueTablaGastos })
    }

    @Test
    fun singularUnGastoYTextoRecortado() {
        val nombreCategoriaLargo = "Categoría con un nombre extremadamente largo que no cabe en el gráfico"
        val datos = DetalleReporteBuilder.construir(
            gastos = listOf(gasto(1, 7.50, ms(2026, 12, 20), 1, null, "   ")),
            categorias = mapOf(1L to nombreCategoriaLargo),
            perfiles = perfiles,
            yearMonth = diciembre,
            generadoEn = generado,
            zona = zona
        )
        val plan = DetalleReportePaginador.paginar(datos)
        val resumen = plan.bloques().filterIsInstance<BloqueResumen>().single()
        assertEquals("1 gasto registrado", resumen.cantidadTexto)
        assertEquals("$7.50", resumen.totalTexto)
        val barra = plan.bloques().filterIsInstance<BloqueGrafico>().first().barras.single()
        assertTrue(barra.nombre.endsWith("…"))
        assertTrue(barra.nombre.length <= FormatoReporte.MAX_CARACTERES_NOMBRE_GRAFICO)
        assertEquals("100.0%", barra.porcentajeTexto)
        val tabla = plan.bloques().filterIsInstance<BloqueTablaResumen>()
            .first { it.tipo == TipoResumen.CATEGORIAS }
        assertTrue(tabla.filas.single().nombre.endsWith("…"))
        assertTrue(tabla.filas.single().nombre.length <= FormatoReporte.MAX_CARACTERES_NOMBRE_TABLA)
        val fila = plan.bloques().filterIsInstance<BloqueTablaGastos>().flatMap { it.filas }.single()
        assertEquals(listOf("Sin descripción"), fila.descripcionLineas)
        assertEquals("Sin asignar", fila.perfil)
        assertEquals("Sin asignar", datos.gastos.single().perfil)
    }
}
