# Gastos de Cuidado

App Android (Kotlin + Jetpack Compose) para registrar los gastos del cuidado de un adulto mayor en **un solo celular**, **100% offline** y sin cuentas ni nube.

![Portada de Gastos de Cuidado](docs/imagenes/portada.png)

## Imágenes de referencia

Mockups del diseño de cada pantalla (son ilustraciones de referencia del diseño, no capturas de emulador). Se pueden regenerar con `python docs/referencia/generar_mockups.py`.

<table>
  <tr>
    <td align="center"><img src="docs/imagenes/01_inicio.png" width="260" alt="Inicio"><br><b>Inicio / Dashboard</b></td>
    <td align="center"><img src="docs/imagenes/02_registrar_gasto.png" width="260" alt="Registrar gasto"><br><b>Registrar gasto</b></td>
    <td align="center"><img src="docs/imagenes/03_lista_gastos.png" width="260" alt="Lista de gastos"><br><b>Lista de gastos</b></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/imagenes/04_reportes.png" width="260" alt="Reportes"><br><b>Reportes</b></td>
    <td align="center"><img src="docs/imagenes/05_configuracion_respaldo.png" width="260" alt="Configuración y respaldo"><br><b>Configuración y respaldo</b></td>
    <td align="center"><img src="docs/imagenes/portada.png" width="260" alt="Portada"><br><b>Portada</b></td>
  </tr>
</table>

## Qué hace

- **Inicio / Dashboard**: total del mes actual, últimos 5 gastos con miniatura, accesos a "Ver todos los gastos", "Reportes" y "Registrar gasto".
- **Registrar gasto**: foto del bauché (cámara o galería), monto en USD, fecha, categoría, padre/madre (Papá, Mamá, Ambos o el que crees), descripción opcional.
- **Detalle del gasto**: foto grande, monto, fecha, categoría, perfil y descripción; botones **Editar** y **Eliminar** con confirmación.
- **Lista de gastos**: búsqueda por descripción y filtros por fecha (hoy / esta semana / este mes / todo), categoría y padre/madre; muestra el total filtrado.
- **Reportes**: total del mes seleccionado, total por categoría y por padre/madre con barras, selector de mes, **exportar reporte a PDF** (resumen simple), **exportar PDF detallado** (con desgloses, porcentajes, gráfico y lista completa de gastos) y compartir resumen en texto.
- **Configuración y respaldo**: categorías y perfiles editables (crear, editar, eliminar), exportar/importar respaldo `.zip`, compartir respaldo, borrar todos los datos con doble confirmación y "Acerca de".

## Stack

- Kotlin 2.0.21 · AGP 8.7.3 · Gradle 8.9 · KSP 2.0.21-1.0.28
- Jetpack Compose + Material 3 (Material You con colores dinámicos en Android 12+)
- Navigation Compose 2.8.5
- Hilt 2.52
- Room 2.6.1 (SQLite)
- ActivityResultContracts.TakePicture + FileProvider (cámara) y PickVisualMedia (galería)
- ExifInterface 1.3.7 (rotación de fotos)
- `android.graphics.pdf.PdfDocument` nativo para el PDF simple y el PDF detallado (sin librerías externas)
- minSdk 26 (Android 8.0) · targetSdk 34 · compileSdk 35

## Estructura del proyecto

```
app/src/main/java/com/cuidado/gastos/
├── GastosApp.kt / MainActivity.kt
├── data/
│   ├── local/        # Entidades Room, DAOs, AppDatabase, SeedData
│   ├── repository/   # ExpenseRepository, CategoryRepository, ParentRepository
│   └── backup/       # BackupManifest, BackupFiles (zip), BackupManager
├── di/AppModule.kt   # Hilt: base de datos y DAOs
├── ui/
│   ├── theme/        # Tema Material 3
│   ├── navigation/   # Rutas y NavHost
│   ├── home/         # Dashboard
│   ├── expense/      # Registrar/editar, detalle, lista
│   ├── reports/      # Reportes + PDF simple (PdfReportGenerator) y PDF detallado
│   ├── settings/     # Categorías, perfiles, respaldo, borrar datos
│   └── components/   # Filas, selector desplegable, diálogos, foto
└── util/             # Fechas, moneda, filtros/totales, fotos, compresión
```

## Modelo de datos (Room)

Base de datos `gastos.db` (versión 1):

- **`expenses`**: `id`, `amount` (Double, USD), `date` (Long, ms), `categoryId` (FK), `description`, `parentId` (FK opcional), `photoPath`, `photoThumbPath`, `createdAt`, `updatedAt`.
- **`categories`**: `id`, `name`, `isDefault`. Se crean 9 categorías por defecto: Medicinas, Consulta médica, Exámenes / laboratorio, Alimentación, Transporte, Servicios (luz, agua, gas), Pañales / insumos, Cuidado personal, Otros.
- **`parents`**: `id`, `name`. Se crean Papá, Mamá y Ambos.

Los nombres de categoría y perfil se guardan por ID: si editas una categoría o perfil, todos los gastos asociados se actualizan automáticamente. No se puede eliminar una categoría con gastos ni un perfil con gastos asignados.

## Cómo se guardan las fotos

- Las fotos se guardan en el **almacenamiento interno de la app**: `filesDir/receipts/`.
- La foto original se comprime a ~1080 px de ancho y ~200 KB (JPEG, calidad ajustada automáticamente) antes de guardarse.
- Se genera una miniatura de 240 px en `filesDir/receipts/thumbs/` para las listas.
- En Room solo se guarda la ruta relativa (`foto.jpg` y `thumbs/foto.jpg`), nunca la imagen completa.
- Al eliminar un gasto se borran también su foto y su miniatura.

## Respaldo: exportar e importar

El respaldo es un `.zip` llamado `respaldo_gastos_YYYY-MM-DD_HHMM.zip` con:

```
manifest.json           # formatVersion, appVersion, exportedAt, expenseCount, photoCount
database/gastos.db      # copia de la base Room (journal TRUNCATE: un solo archivo)
receipts/               # todas las fotos de bauchers y sus miniaturas
```

**Exportar**
1. Ve a **Configuración y respaldo → Exportar respaldo (.zip)**.
2. Elige dónde guardarlo (Descargas, Drive, etc.) con el selector de archivos de Android.
3. También puedes usar **Compartir respaldo** para enviarlo por WhatsApp, correo o Drive.

**Importar**
1. Ve a **Configuración y respaldo → Importar respaldo (.zip)** y elige el archivo.
2. La app valida `manifest.json`, la versión del formato, que exista la base de datos, que las fotos coincidan con el manifiesto y que no haya rutas inseguras.
3. Pide confirmación (reemplaza los datos actuales) y guarda automáticamente una copia de la base actual en `filesDir/backups/gastos_backup_<timestamp>.db`.
4. Restaura la base y las fotos; las pantallas se actualizan solas.

## Reportes en PDF

En **Reportes** hay dos botones de exportación (ambos usan el selector de archivos de Android para elegir dónde guardar):

### Exportar reporte a PDF (resumen simple, se conserva igual)

- Genera `reporte_gastos_AAAA-MM.pdf` (por ejemplo `reporte_gastos_2026-12.pdf`) con el total del mes y los desgloses por categoría y por padre/madre.
- Lo genera `PdfReportGenerator.generar(reporte)` con `android.graphics.pdf.PdfDocument`. No se modificó.

### Exportar PDF detallado (nuevo en v1.1.0)

- Nombre de archivo con fecha y hora: `reporte_gastos_YYYY-MM-DD_HHMM.pdf` (por ejemplo `reporte_gastos_2026-12-31_0945.pdf`).
- Lo genera `PdfReporteDetalladoGenerator.generateDetailedPdf(datos)` a partir de un `ReporteDetalladoData` ya calculado (no consulta Room directamente).
- Contenido (A4, con saltos de página automáticos):
  1. **Encabezado**: título, rango de fechas ("Del 01/12/2026 al 31/12/2026"), fecha y hora de generación y filtros aplicados.
  2. **Resumen general**: total del período, cantidad de gastos, promedio por gasto y categoría con mayor gasto.
  3. **Gráfico de barras** horizontal por categoría, con monto y porcentaje.
  4. **Desglose por categoría**: total y porcentaje por categoría, con fila de total.
  5. **Desglose por padre / madre**: total y porcentaje por perfil, con fila de total. Los gastos sin perfil se muestran como **"Sin asignar"**.
  6. **Detalle de gastos**: fecha, categoría, padre/madre, descripción (hasta 2 líneas), quién pagó y monto, ordenados por fecha descendente. Como la app no guarda quién pagó, esa columna muestra **"No registrado"** (no se cambió la base de datos).
  7. **Pie de página** en todas las páginas: "Generado el ..." y "Página X de Y".
- Si una tabla no cabe en la página, continúa en la siguiente con el encabezado de columnas repetido y el título "(continuación)".
- Si el mes no tiene gastos, el PDF muestra "No hay gastos registrados en este período.".
- Cómo está organizado el código:
  - `ui/reports/ReporteDetallado.kt`: modelo (`ReporteDetalladoData`, `TotalPorcentaje`, `ItemDetalleGasto`, `FiltrosReporte`) y `DetalleReporteBuilder` (totales, porcentajes, período, filtros, orden y nombre de archivo). Kotlin puro, testeable en JVM.
  - `ui/reports/DetalleReportePaginador.kt`: `FormatoReporte`, bloques del PDF y `DetalleReportePaginador`, que arma el plan de páginas (qué bloque va en cada página) sin depender de Android.
  - `ui/reports/PdfReporteDetalladoGenerator.kt`: dibuja el plan con `Canvas`/`Paint` sobre `PdfDocument`.
  - `ui/reports/ReportsViewModel.kt`: añade `detalle` a `ReportsUiState` en el mismo `combine` existente; no hay consultas ni DAOs nuevos.
- No se añadieron dependencias ni se cambió el esquema de Room (sigue en versión 1).

## Compilar localmente

Requisitos: JDK 17 y Android SDK (compileSdk 35). Crea `local.properties` con `sdk.dir=...` o define `ANDROID_HOME`.

```bash
./gradlew testDebugUnitTest assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

En Windows PowerShell:

```powershell
$env:JAVA_HOME = "C:\ruta\al\jdk-17"
$env:ANDROID_HOME = "C:\Users\tu_usuario\AppData\Local\Android\Sdk"
.\gradlew.bat --no-daemon testDebugUnitTest assembleDebug
```

## Publicar el APK vía GitHub Actions

El workflow `.github/workflows/build.yml` se ejecuta en cada push a `main` (y en pull requests / manualmente):

1. Configura JDK 17 y Gradle.
2. Ejecuta `testDebugUnitTest assembleDebug`.
3. Copia el APK como `gastos-adulto-mayor-v1.0.<run_number>.apk`.
4. Lo sube como artefacto del workflow.
5. En push a `main`, crea un **Release** de GitHub con el APK adjunto.

## Tests

```bash
./gradlew testDebugUnitTest
```

- `ExpenseFiltersTest`: totales generales, por categoría y por perfil; filtros por fecha (día/semana/mes/todo), categoría, perfil, "sin asignar" y texto; rangos de fechas; conversión DatePicker; formato/parseo de moneda.
- `BackupTest`: generación y lectura de `manifest.json`, validación de versión, creación/validación/extracción del `.zip`, detección de manifiesto inválido, fotos que no coinciden, ausencia de base o manifest y rutas inseguras.
- `ReporteDetalladoTest`: totales por categoría, totales por padre/madre (incluido "Sin asignar"), porcentajes (redondeo, 100 %, total 0), nombre de archivo `reporte_gastos_YYYY-MM-DD_HHMM.pdf`, período y fecha de generación, filtros aplicados, orden y campos del detalle ("No registrado" en quién pagó), secciones del plan de páginas, paginación extensa con cabecera repetida y límites de página, gráfico repartido en varias páginas, reporte sin gastos y textos largos recortados.

Total: **31 tests unitarios** (18 anteriores + 13 nuevos).

## Documentación e imágenes

- [`GUIA_USO.md`](GUIA_USO.md): guía rápida en lenguaje sencillo para el cuidador.
- [`CHANGELOG.md`](CHANGELOG.md): historial de versiones (v1.1.0: mejora de exportación PDF).
- [`SECURITY_PRIVACY.md`](SECURITY_PRIVACY.md): privacidad y seguridad de los datos.
- [`docs/imagenes/`](docs/imagenes): portada e imágenes de referencia de las 5 pantallas principales.
- [`docs/referencia/generar_mockups.py`](docs/referencia/generar_mockups.py): script Python (Pillow) que genera esas imágenes.

## Aviso

Proyecto de ejemplo para uso personal. Los datos se guardan solo en el celular; no está afiliado a ningún banco ni servicio de salud.
