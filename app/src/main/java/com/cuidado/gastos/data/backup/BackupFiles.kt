package com.cuidado.gastos.data.backup

import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

sealed class ResultadoRespaldo {
    data class Valido(val manifest: BackupManifest, val entradas: List<String>) : ResultadoRespaldo()
    data class Invalido(val motivo: String) : ResultadoRespaldo()
}

/**
 * Creacion, validacion y extraccion del .zip de respaldo.
 * No depende de Android: se puede probar con JUnit puro.
 */
object BackupFiles {

    private val extensionesFoto = setOf("jpg", "jpeg", "png", "webp")

    fun crearZip(dbFile: File, receiptsDir: File, manifest: BackupManifest, destino: File) {
        destino.parentFile?.mkdirs()
        ZipOutputStream(BufferedOutputStream(FileOutputStream(destino))).use { zip ->
            zip.putNextEntry(ZipEntry(BackupManifest.NOMBRE_MANIFEST))
            zip.write(manifest.toJson().toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry(BackupManifest.RUTA_DB))
            dbFile.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()

            if (receiptsDir.exists()) {
                receiptsDir.walkTopDown()
                    .filter { it.isFile }
                    .forEach { archivo ->
                        val relativa = archivo.relativeTo(receiptsDir).path.replace('\\', '/')
                        zip.putNextEntry(ZipEntry(BackupManifest.CARPETA_FOTOS + relativa))
                        archivo.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
            }
        }
    }

    fun contarFotosEnCarpeta(receiptsDir: File): Int =
        receiptsDir.listFiles()
            ?.count { it.isFile && it.extension.lowercase() in extensionesFoto }
            ?: 0

    fun validarZip(zipFile: File): ResultadoRespaldo {
        if (!zipFile.isFile) return ResultadoRespaldo.Invalido("El archivo del respaldo no existe")
        return try {
            ZipFile(zipFile).use { zip ->
                val entradas = ArrayList<ZipEntry>()
                val enumeracion = zip.entries()
                while (enumeracion.hasMoreElements()) entradas.add(enumeracion.nextElement())
                val nombres = entradas.map { it.name }

                for (nombre in nombres) {
                    val normalizado = nombre.replace('\\', '/')
                    if (normalizado.startsWith("/") || normalizado.contains("..")) {
                        return ResultadoRespaldo.Invalido("El respaldo contiene rutas no seguras")
                    }
                }

                val entradaManifest = zip.getEntry(BackupManifest.NOMBRE_MANIFEST)
                    ?: return ResultadoRespaldo.Invalido("Falta manifest.json en el respaldo")
                val json = zip.getInputStream(entradaManifest)
                    .bufferedReader(Charsets.UTF_8).use { it.readText() }
                val manifest = BackupManifest.fromJson(json)
                    ?: return ResultadoRespaldo.Invalido("El manifest.json no es válido")

                if (!BackupManifest.compatible(manifest)) {
                    return ResultadoRespaldo.Invalido(
                        "Versión de respaldo no compatible (formato ${manifest.formatVersion})"
                    )
                }

                val entradaDb = zip.getEntry(BackupManifest.RUTA_DB)
                    ?: return ResultadoRespaldo.Invalido("Falta la base de datos en el respaldo")
                if (entradaDb.size == 0L) {
                    return ResultadoRespaldo.Invalido("La base de datos del respaldo está vacía")
                }

                val fotos = entradas.count { entrada ->
                    val nombre = entrada.name.replace('\\', '/')
                    !entrada.isDirectory &&
                        nombre.startsWith(BackupManifest.CARPETA_FOTOS) &&
                        !nombre.startsWith(BackupManifest.CARPETA_FOTOS + "thumbs/")
                }
                if (fotos != manifest.photoCount) {
                    return ResultadoRespaldo.Invalido(
                        "El respaldo no coincide con su manifiesto (fotos: $fotos, esperadas: ${manifest.photoCount})"
                    )
                }

                ResultadoRespaldo.Valido(manifest, nombres)
            }
        } catch (e: Exception) {
            ResultadoRespaldo.Invalido("No se pudo leer el respaldo: ${e.message ?: "archivo dañado"}")
        }
    }

    fun extraerZip(zipFile: File, destino: File) {
        destino.mkdirs()
        val destinoCanonico = destino.canonicalFile
        ZipFile(zipFile).use { zip ->
            val enumeracion = zip.entries()
            while (enumeracion.hasMoreElements()) {
                val entrada = enumeracion.nextElement()
                if (entrada.isDirectory) continue
                val nombre = entrada.name.replace('\\', '/')
                val salida = File(destino, nombre)
                val salidaCanonica = salida.canonicalFile
                if (!salidaCanonica.path.startsWith(destinoCanonico.path + File.separator)) {
                    throw SecurityException("Ruta no segura dentro del respaldo: $nombre")
                }
                salida.parentFile?.mkdirs()
                zip.getInputStream(entrada).use { input ->
                    salida.outputStream().use { output -> input.copyTo(output) }
                }
            }
        }
    }
}
