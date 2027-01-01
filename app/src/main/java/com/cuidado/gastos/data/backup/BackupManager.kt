package com.cuidado.gastos.data.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.room.withTransaction
import com.cuidado.gastos.data.local.AppDatabase
import com.cuidado.gastos.data.local.CategoryDao
import com.cuidado.gastos.data.local.CategoryEntity
import com.cuidado.gastos.data.local.ExpenseDao
import com.cuidado.gastos.data.local.ExpenseEntity
import com.cuidado.gastos.data.local.ParentDao
import com.cuidado.gastos.data.local.ParentEntity
import com.cuidado.gastos.util.PhotoStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.sql.Timestamp
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Exporta e importa respaldos .zip con:
 *  - database/gastos.db (copia de la base Room)
 *  - receipts/ (fotos de bauchers y miniaturas)
 *  - manifest.json
 */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val expenseDao: ExpenseDao,
    private val categoryDao: CategoryDao,
    private val parentDao: ParentDao,
    private val photoStorage: PhotoStorage
) {

    suspend fun exportarA(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val temp = File(context.cacheDir, "export_${System.currentTimeMillis()}.zip")
            val manifest = crearZipEn(temp)
            val salida = context.contentResolver.openOutputStream(uri)
                ?: return@withContext Result.failure(IOException("No se pudo abrir el destino"))
            salida.use { out ->
                temp.inputStream().use { input -> input.copyTo(out) }
            }
            temp.delete()
            Result.success("Respaldo exportado: ${manifest.expenseCount} gastos y ${manifest.photoCount} fotos")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportarParaCompartir(): Result<File> = withContext(Dispatchers.IO) {
        try {
            photoStorage.exportsDir.mkdirs()
            val destino = File(photoStorage.exportsDir, BackupManifest.nombreSugerido())
            crearZipEn(destino)
            Result.success(destino)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun crearZipEn(destino: File): BackupManifest {
        hacerCheckpoint()
        val dbFile = context.getDatabasePath(AppDatabase.NOMBRE_ARCHIVO)
        val manifest = BackupManifest(
            formatVersion = BackupManifest.FORMAT_VERSION,
            appVersion = versionName(),
            exportedAt = System.currentTimeMillis(),
            expenseCount = expenseDao.countAll(),
            photoCount = photoStorage.contarFotos()
        )
        BackupFiles.crearZip(dbFile, photoStorage.receiptsDir, manifest, destino)
        return manifest
    }

    suspend fun importarDesde(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        val tempZip = File(context.cacheDir, "import_${System.currentTimeMillis()}.zip")
        var tempDir: File? = null
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IOException("No se pudo leer el archivo"))
            input.use { entrada ->
                tempZip.outputStream().use { salida -> entrada.copyTo(salida) }
            }

            val validacion = BackupFiles.validarZip(tempZip)
            if (validacion is ResultadoRespaldo.Invalido) {
                return@withContext Result.failure(IllegalArgumentException(validacion.motivo))
            }
            val manifest = (validacion as ResultadoRespaldo.Valido).manifest

            // Copia de seguridad automatica de la base actual antes de reemplazarla.
            try {
                val sello = Timestamp(System.currentTimeMillis()).time
                val respaldoPrevio = File(photoStorage.backupsDir, "gastos_backup_$sello.db")
                val dbActual = context.getDatabasePath(AppDatabase.NOMBRE_ARCHIVO)
                if (dbActual.isFile) dbActual.copyTo(respaldoPrevio, overwrite = true)
                hacerCheckpoint()
            } catch (_: Exception) {
                // Si falla la copia previa no se bloquea la importacion.
            }

            tempDir = File(context.cacheDir, "restore_${System.currentTimeMillis()}").apply { mkdirs() }
            BackupFiles.extraerZip(tempZip, tempDir)
            val dbExtraida = File(tempDir, BackupManifest.RUTA_DB)
            val datos = leerBaseRespaldo(dbExtraida)

            if (datos.gastos.size != manifest.expenseCount) {
                return@withContext Result.failure(
                    IllegalArgumentException(
                        "El respaldo no coincide con su manifiesto (gastos: ${datos.gastos.size}, esperados: ${manifest.expenseCount})"
                    )
                )
            }

            db.withTransaction {
                expenseDao.deleteAll()
                categoryDao.deleteAll()
                parentDao.deleteAll()
                if (datos.categorias.isNotEmpty()) categoryDao.insertAll(datos.categorias)
                if (datos.perfiles.isNotEmpty()) parentDao.insertAll(datos.perfiles)
                if (datos.gastos.isNotEmpty()) expenseDao.insertAll(datos.gastos)
            }
            photoStorage.copiarFotosDesde(File(tempDir, "receipts"))

            Result.success(
                "Respaldo restaurado: ${datos.gastos.size} gastos y ${manifest.photoCount} fotos"
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            tempZip.delete()
            tempDir?.deleteRecursively()
        }
    }

    suspend fun borrarTodosLosDatos(): Result<String> = withContext(Dispatchers.IO) {
        try {
            db.withTransaction { expenseDao.deleteAll() }
            photoStorage.limpiarFotos()
            Result.success("Se borraron todos los gastos y las fotos")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private data class DatosRespaldo(
        val categorias: List<CategoryEntity>,
        val perfiles: List<ParentEntity>,
        val gastos: List<ExpenseEntity>
    )

    private fun leerBaseRespaldo(dbFile: File): DatosRespaldo {
        val sqlite = SQLiteDatabase.openDatabase(
            dbFile.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        )
        try {
            val categorias = ArrayList<CategoryEntity>()
            sqlite.rawQuery("SELECT id, name, isDefault FROM categories ORDER BY id ASC", null).use { c ->
                while (c.moveToNext()) {
                    categorias.add(CategoryEntity(c.getLong(0), c.getString(1), c.getInt(2) != 0))
                }
            }

            val perfiles = ArrayList<ParentEntity>()
            sqlite.rawQuery("SELECT id, name FROM parents ORDER BY id ASC", null).use { c ->
                while (c.moveToNext()) {
                    perfiles.add(ParentEntity(c.getLong(0), c.getString(1)))
                }
            }

            val gastos = ArrayList<ExpenseEntity>()
            val sql = "SELECT id, amount, date, categoryId, description, parentId, " +
                "photoPath, photoThumbPath, createdAt, updatedAt FROM expenses ORDER BY id ASC"
            sqlite.rawQuery(sql, null).use { c ->
                while (c.moveToNext()) {
                    gastos.add(
                        ExpenseEntity(
                            id = c.getLong(0),
                            amount = c.getDouble(1),
                            date = c.getLong(2),
                            categoryId = c.getLong(3),
                            description = c.getString(4) ?: "",
                            parentId = if (c.isNull(5)) null else c.getLong(5),
                            photoPath = c.getString(6) ?: "",
                            photoThumbPath = c.getString(7) ?: "",
                            createdAt = c.getLong(8),
                            updatedAt = c.getLong(9)
                        )
                    )
                }
            }
            return DatosRespaldo(categorias, perfiles, gastos)
        } finally {
            sqlite.close()
        }
    }

    private fun hacerCheckpoint() {
        try {
            db.openHelper.writableDatabase
                .query("PRAGMA wal_checkpoint(TRUNCATE)")
                .use { cursor -> cursor.moveToFirst() }
        } catch (_: Exception) {
            // La base usa journal TRUNCATE; si no hay WAL simplemente no hace nada.
        }
    }

    private fun versionName(): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
    } catch (_: Exception) {
        "1.0.0"
    }
}
