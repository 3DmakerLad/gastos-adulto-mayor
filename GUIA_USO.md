# Guía rápida: Gastos de Cuidado

Esta app sirve para anotar y guardar los gastos del cuidado de un adulto mayor: medicinas, consultas, pañales, alimentación, transporte, etc. Todo queda guardado **solo en tu celular** y funciona **sin internet**.

## 1. Instalar la app

1. En el celular, abre el enlace del **Release** de GitHub y descarga el archivo `.apk`.
2. Si el celular lo pide, activa **Instalar apps desconocidas** para el navegador o el administrador de archivos.
3. Abre el archivo descargado y toca **Instalar**.
4. Cuando termines, abre la app **Gastos de Cuidado**.

## 2. Pantalla de inicio

Verás:
- **Total de este mes** en grande.
- Botón **Registrar gasto** (abajo).
- Botones **Ver todos los gastos** y **Reportes**.
- Los **últimos 5 gastos** con su foto pequeña, categoría, fecha y monto.
- El engranaje ⚙ arriba a la derecha abre **Configuración y respaldo**.

## 3. Registrar un gasto

1. Toca **Registrar gasto**.
2. **Foto del bauché**: toca **Tomar foto** (abre la cámara) o **Galería** (elige una foto). Puedes dejarlo sin foto si no la tienes.
3. Escribe el **Monto** en dólares, por ejemplo `12.50` o `12,50`.
4. Revisa la **Fecha** (por defecto es hoy). Toca el botón de fecha para cambiarla.
5. Elige la **Categoría** (Medicinas, Consulta médica, Alimentación, etc.).
6. Elige **Padre / madre**: Papá, Mamá, Ambos o "Sin asignar".
7. Si quieres, escribe una **Descripción** (por ejemplo "Ibuprofeno 400 mg").
8. Toca **Guardar**.

La foto se comprime automáticamente para que no ocupe mucho espacio.

## 4. Ver, editar o borrar un gasto

- Desde el inicio toca un gasto de la lista de últimos, o entra a **Ver todos los gastos** y toca uno.
- En el detalle verás la foto en grande y todos los datos.
- Toca **Editar** para corregir algo.
- Toca **Eliminar** para borrarlo. La app te pedirá confirmación; se borrarán también la foto y la miniatura.

## 5. Buscar y filtrar gastos

En **Ver todos los gastos**:
- Escribe en el buscador para encontrar por descripción.
- Filtra por **Fecha**: Todo, Hoy, Esta semana o Este mes.
- Filtra por **Categoría**.
- Filtra por **Padre / madre** (o "Sin asignar").
- Abajo se muestra el **Total filtrado**.
- El botón **Limpiar** quita todos los filtros.

## 6. Reportes y PDF

1. En el inicio toca **Reportes**.
2. Usa las flechas ◀ ▶ para ver otro mes, o toca **Ir al mes actual**.
3. Verás el total del mes, el total por categoría y el total por padre/madre con barras de colores.
4. Toca **Exportar reporte a PDF** y elige dónde guardarlo (por ejemplo Descargas). Es un resumen con los totales del mes.
5. Toca **Exportar PDF detallado** para un reporte completo: rango de fechas, resumen general, gráfico y desglose por categoría y por padre/madre con porcentajes, y la lista de todos los gastos (fecha, categoría, perfil, descripción, quién pagó y monto). El archivo se llama `reporte_gastos_AAAA-MM-DD_HHMM.pdf`.
   - Los gastos sin perfil aparecen como **Sin asignar**.
   - La columna **Quién pagó** dice **No registrado**, porque la app todavía no guarda ese dato.
6. Toca **Compartir resumen** para enviar el resumen en texto por WhatsApp o correo.

## 7. Categorías y perfiles

En **Configuración y respaldo**:
- **Categorías → Agregar**: crea una categoría nueva.
- Toca el lápiz ✏️ para cambiar el nombre o el tacho 🗑 para eliminarla.
- **Padre / madre → Agregar**: crea un perfil nuevo (por ejemplo "Abuela").
- No se puede eliminar una categoría o perfil que tenga gastos; primero cambia esos gastos a otra categoría/perfil o elimínalos.

## 8. Respaldo (copia de seguridad)

### Exportar
1. **Configuración y respaldo → Exportar respaldo (.zip)**.
2. Elige una carpeta (por ejemplo Descargas) y guarda.
3. También puedes tocar **Compartir respaldo** para enviarlo por WhatsApp, Drive o correo.

El respaldo guarda los gastos, las categorías, los perfiles y todas las fotos.

### Importar (restaurar)
1. **Configuración y respaldo → Importar respaldo (.zip)**.
2. Elige el archivo `.zip` que guardaste antes.
3. Lee el aviso: se reemplazarán los datos actuales. Toca **Importar y reemplazar**.
4. Espera el mensaje de confirmación. La app guarda antes una copia automática de la base actual.

> **Importante:** guarda el respaldo en un lugar seguro. El archivo contiene fotos de bauchers y datos médicos personales.

## 9. Borrar todo

En **Configuración y respaldo → Borrar todos los datos**:
1. La app pide confirmación dos veces.
2. Se borran todos los gastos y todas las fotos del celular. Las categorías y perfiles se mantienen.

## Preguntas frecuentes

**¿Necesito internet?** No. La app funciona completamente sin conexión.

**¿Mis datos se suben a algún lado?** No. Todo se guarda solo en el celular. Solo sale algo si tú tocas "Compartir" o "Exportar".

**¿Qué pasa si desinstalo la app?** Se borran los gastos y fotos del celular. Los respaldos `.zip` que hayas guardado en Descargas o compartido no se borran.

**¿Puedo usar la app en dos celulares?** No está pensada para sincronizarse; para pasar los datos a otro celular usa Exportar respaldo en uno e Importar respaldo en el otro.

**¿Puedo ponerle contraseña?** Esta versión no tiene PIN; usa el bloqueo de pantalla del celular.
