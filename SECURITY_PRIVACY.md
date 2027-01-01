# Seguridad y privacidad

## Resumen

**Gastos de Cuidado** guarda toda la información únicamente en el celular donde se instala. La app **no tiene permiso de internet**, no usa cuentas, no se conecta a servidores, Firebase, Supabase ni a ningún servicio en la nube, y no incluye analítica ni publicidad.

## ¿Dónde se guardan los datos?

| Dato | Ubicación |
|---|---|
| Gastos, categorías y perfiles | Base de datos Room/SQLite en el almacenamiento interno privado de la app: `/data/data/com.cuidado.gastos/databases/gastos.db` |
| Fotos de bauchers y miniaturas | Almacenamiento interno privado: `/data/data/com.cuidado.gastos/files/receipts/` |
| Copias automáticas previas a una importación | `/data/data/com.cuidado.gastos/files/backups/` |
| Respaldo temporal para compartir | Caché interna de la app (`cache/exports/`) |
| Foto temporal de cámara | Caché interna de la app y se borra al comprimirla |

Ningún otro usuario ni otra app puede leer estos archivos (almacenamiento interno privado). El sistema Android puede incluir estos datos en la copia de seguridad del dispositivo si el usuario tiene activado el respaldo del sistema; la app no envía nada por su cuenta.

## Permisos

- La app **no declara el permiso `INTERNET`**.
- No pide ubicación, contactos, micrófono, almacenamiento externo ni acceso a fotos más allá de la foto que el usuario elige.
- La foto de cámara se toma con la app de cámara del sistema mediante `TakePicture`, sin solicitar el permiso `CAMERA`.
- La galería usa el selector de fotos de Android (`PickVisualMedia`), que solo entrega la imagen que el usuario selecciona.
- `FileProvider` solo comparte archivos concretos (respaldo `.zip` o foto temporal) cuando el usuario pulsa "Compartir" o "Tomar foto".

## Respaldo

- El respaldo `.zip` se crea solo cuando el usuario lo pide y se guarda donde el usuario elige (Descargas, Drive, etc.) o se comparte con la app que el usuario seleccione.
- El `.zip` **no está cifrado**: contiene la base de datos y las fotos. Guárdalo en un lugar seguro y compártelo solo con personas de confianza.
- Antes de importar un respaldo, la app valida `manifest.json`, la versión del formato, la existencia de la base de datos, la cantidad de fotos y que no haya rutas inseguras dentro del `.zip`.
- Antes de restaurar se guarda una copia automática de la base actual en `files/backups/gastos_backup_<timestamp>.db`.

## Eliminación de datos

- **Eliminar un gasto** borra el gasto, su foto y su miniatura.
- **Borrar todos los datos** (Configuración → Borrar todos los datos, con doble confirmación) elimina todos los gastos, todas las fotos y miniaturas. Las categorías y perfiles se mantienen.
- **Desinstalar la app** elimina todos los datos internos, incluidas las copias automáticas. Los respaldos `.zip` que el usuario haya exportado a Descargas o compartido fuera de la app no se borran al desinstalar.

## Buenas prácticas recomendadas

1. Haz un respaldo periódico y guárdalo en un lugar seguro (por ejemplo, tu Drive personal).
2. Protege el celular con bloqueo de pantalla; la app no tiene PIN propio.
3. No compartas el respaldo `.zip` por canales públicos porque contiene información médica y personal.
4. Si prestas el celular, usa el bloqueo del sistema o borra los datos antes de entregarlo.

## Contacto

Este es un proyecto personal de ejemplo. No está afiliado a Banco Pichincha, Deuna ni a ninguna entidad de salud.
