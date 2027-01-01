# Changelog

Todos los cambios importantes de **Gastos de Cuidado** se documentan en este archivo.

## v1.1.0 - Mejora de exportación PDF

Se añade un **reporte PDF detallado** además del reporte simple que ya existía. No se modifica el esquema de la base de datos (sigue en versión 1), ni el generador anterior, ni las versiones de Kotlin, Compose, Hilt o Gradle, y no se agregan dependencias externas.

### Nuevo

- **Botón "Exportar PDF detallado"** en la pantalla de Reportes, debajo de "Exportar reporte a PDF". El botón anterior, su generador (`PdfReportGenerator.generar`) y el nombre de archivo anterior (`reporte_gastos_AAAA-MM.pdf`) se conservan sin cambios como opción simple/fallback.
- **`PdfReporteDetalladoGenerator.generateDetailedPdf(datos)`**: nuevo generador con `android.graphics.pdf.PdfDocument` nativo que recibe los datos ya calculados (`ReporteDetalladoData`) y devuelve los bytes del PDF.
- **Contenido del PDF detallado** (A4, varias páginas si hace falta):
  - Encabezado con título del reporte, rango de fechas ("Del 01/12/2026 al 31/12/2026"), fecha y hora de generación y filtros aplicados.
  - Resumen general: total del período, cantidad de gastos, promedio por gasto y categoría con mayor gasto.
  - Gráfico de barras horizontales por categoría (monto y porcentaje).
  - Desglose por categoría: total y porcentaje por categoría, con fila de total.
  - Desglose por padre / madre: total y porcentaje por perfil, con fila de total. Los gastos sin perfil aparecen como **"Sin asignar"**.
  - Detalle completo de gastos: fecha, categoría, padre/madre, descripción, quién pagó y monto, ordenados por fecha descendente. La columna **"Quién pagó"** muestra **"No registrado"** porque la app todavía no guarda ese dato (no se modificó el esquema).
  - Pie de página en todas las páginas con número de página ("Página X de Y") y fecha de generación.
  - Encabezado de columnas repetido cuando una tabla continúa en otra página.
- **Nombre de archivo con fecha y hora**: `reporte_gastos_YYYY-MM-DD_HHMM.pdf` (por ejemplo `reporte_gastos_2026-12-31_0945.pdf`).
- **Lógica pura y testeable** en Kotlin/JVM:
  - `ReporteDetallado.kt`: `ReporteDetalladoData`, `ItemDetalleGasto`, `TotalPorcentaje`, `FiltrosReporte`, `DetalleReporteBuilder` (totales, porcentajes, orden, período, filtros y nombre de archivo).
  - `DetalleReportePaginador.kt`: plan de páginas y bloques (`PlanReporte`, `BloquePortada`, `BloqueResumen`, `BloqueGrafico`, `BloqueTablaResumen`, `BloqueTablaGastos`, `BloqueNota`), recorte y ajuste de texto.
- **13 tests unitarios nuevos** en `ReporteDetalladoTest`: totales por categoría, totales por padre/madre (incluido "Sin asignar"), porcentajes (redondeo, 100 %, total 0), nombre de archivo con fecha/hora, período, filtros aplicados, orden y campos del detalle, secciones del plan, paginación extensa con cabecera repetida y límites de página, gráfico repartido en varias páginas, reporte vacío y textos largos recortados.

### Cambios internos

- `ReportsUiState` incorpora el campo `detalle: ReporteDetalladoData` (con valor por defecto). `ReportsViewModel` lo calcula en el mismo `combine` que ya existía, reutilizando `ExpenseFilters`; no se añadieron consultas ni se tocaron DAOs, entidades o migraciones.
- En Reportes, la fecha de generación y el nombre del archivo se refrescan al momento de tocar "Exportar PDF detallado".
- `versionName` pasa a `1.1.0` (`versionCode` 2).
- README y `GUIA_USO.md` actualizados con el nuevo export.

### Verificación

- `./gradlew testDebugUnitTest assembleDebug`: **BUILD SUCCESSFUL**, 31 tests en verde (18 existentes + 13 nuevos), sin warnings nuevos.
