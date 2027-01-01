package com.cuidado.gastos.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Gestiona las fotos de bauchers dentro del almacenamiento interno de la app. */
@Singleton
class PhotoStorage @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val receiptsDir: File
        get() = File(context.filesDir, "receipts").apply { mkdirs() }

    val thumbsDir: File
        get() = File(receiptsDir, "thumbs").apply { mkdirs() }

    val backupsDir: File
        get() = File(context.filesDir, "backups").apply { mkdirs() }

    val exportsDir: File
        get() = File(context.cacheDir, "exports").apply { mkdirs() }

    fun archivo(rutaRelativa: String): File =
        if (rutaRelativa.isBlank()) File("") else File(receiptsDir, rutaRelativa)

    fun existe(rutaRelativa: String): Boolean =
        rutaRelativa.isNotBlank() && archivo(rutaRelativa).isFile

    fun archivoCamara(): File =
        File(context.cacheDir, "capture_${UUID.randomUUID()}.jpg").apply {
            parentFile?.mkdirs()
        }

    fun uriPara(archivo: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)

    /** Guarda una foto de camara comprimida. Devuelve (rutaFoto, rutaMiniatura). */
    fun guardarDesdeArchivo(origen: File): Pair<String, String>? {
        val id = UUID.randomUUID().toString()
        val rutaFoto = "$id.jpg"
        val rutaMini = "thumbs/$id.jpg"
        val ok = ImageCompressor.comprimirArchivo(
            origen,
            File(receiptsDir, rutaFoto),
            File(receiptsDir, rutaMini)
        )
        if (!ok) {
            File(receiptsDir, rutaFoto).delete()
            File(receiptsDir, rutaMini).delete()
            return null
        }
        return rutaFoto to rutaMini
    }

    /** Guarda una foto elegida de la galeria, comprimida. Devuelve (rutaFoto, rutaMiniatura). */
    fun guardarDesdeUri(uri: Uri): Pair<String, String>? {
        val id = UUID.randomUUID().toString()
        val rutaFoto = "$id.jpg"
        val rutaMini = "thumbs/$id.jpg"
        val ok = ImageCompressor.comprimirUri(
            context.contentResolver,
            uri,
            File(receiptsDir, rutaFoto),
            File(receiptsDir, rutaMini)
        )
        if (!ok) {
            File(receiptsDir, rutaFoto).delete()
            File(receiptsDir, rutaMini).delete()
            return null
        }
        return rutaFoto to rutaMini
    }

    fun eliminar(rutaRelativa: String) {
        if (rutaRelativa.isBlank()) return
        try {
            archivo(rutaRelativa).delete()
        } catch (_: Exception) {
            // Se ignora si el archivo ya no existe.
        }
    }

    fun contarFotos(): Int {
        val extensiones = setOf("jpg", "jpeg", "png", "webp")
        return receiptsDir.listFiles()
            ?.count { it.isFile && it.extension.lowercase() in extensiones }
            ?: 0
    }

    fun limpiarFotos() {
        try {
            receiptsDir.deleteRecursively()
        } catch (_: Exception) {
            // Se recrea abajo.
        }
        receiptsDir.mkdirs()
        thumbsDir.mkdirs()
    }

    /** Reemplaza la carpeta de fotos actual por la de un respaldo restaurado. */
    fun copiarFotosDesde(origen: File) {
        limpiarFotos()
        if (!origen.exists()) return
        origen.walkTopDown().forEach { archivo ->
            if (archivo.isFile) {
                val relativa = archivo.relativeTo(origen).path.replace('\\', '/')
                val destino = File(receiptsDir, relativa)
                destino.parentFile?.mkdirs()
                archivo.copyTo(destino, overwrite = true)
            }
        }
    }
}
