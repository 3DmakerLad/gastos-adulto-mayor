package com.cuidado.gastos

import com.cuidado.gastos.data.backup.BackupFiles
import com.cuidado.gastos.data.backup.BackupManifest
import com.cuidado.gastos.data.backup.ResultadoRespaldo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupTest {

    @get:Rule
    val temp = TemporaryFolder()

    private fun manifest(
        version: Int = BackupManifest.FORMAT_VERSION,
        gastos: Int = 3,
        fotos: Int = 2
    ) = BackupManifest(
        formatVersion = version,
        appVersion = "1.0.0",
        exportedAt = 1_800_000_000_000L,
        expenseCount = gastos,
        photoCount = fotos
    )

    @Test
    fun manifestJsonRoundTrip() {
        val original = manifest()
        val json = original.toJson()
        val leido = BackupManifest.fromJson(json)
        assertEquals(original, leido)
        assertTrue(BackupManifest.compatible(leido!!))
    }

    @Test
    fun manifestInvalidoDevuelveNull() {
        assertNull(BackupManifest.fromJson("no es json"))
        assertNull(BackupManifest.fromJson("{}"))
        assertNull(BackupManifest.fromJson("""{"formatVersion":1,"appVersion":"","exportedAt":1,"expenseCount":0,"photoCount":0}"""))
        assertNull(BackupManifest.fromJson("""{"formatVersion":1,"appVersion":"1.0","exportedAt":1,"expenseCount":-1,"photoCount":0}"""))
    }

    @Test
    fun versionIncompatibleNoEsCompatible() {
        assertFalse(BackupManifest.compatible(manifest(version = 2)))
    }

    @Test
    fun nombreSugeridoUsaFechaYHora() {
        val zona = ZoneId.of("America/Guayaquil")
        val millis = LocalDateTime.of(2026, 12, 31, 9, 5).atZone(zona).toInstant().toEpochMilli()
        assertEquals("respaldo_gastos_2026-12-31_0905.zip", BackupManifest.nombreSugerido(millis, zona))
    }

    private fun crearRespaldoDePrueba(zip: File, manifest: BackupManifest = manifest()): File {
        val db = File(temp.root, "gastos.db").apply { writeBytes(ByteArray(2048) { it.toByte() }) }
        val receipts = File(temp.root, "receipts")
        File(receipts, "thumbs").mkdirs()
        File(receipts, "foto1.jpg").writeBytes(byteArrayOf(1, 2, 3, 4))
        File(receipts, "foto2.jpg").writeBytes(byteArrayOf(5, 6, 7))
        File(receipts, "thumbs/foto1.jpg").writeBytes(byteArrayOf(8, 9))
        File(receipts, "thumbs/foto2.jpg").writeBytes(byteArrayOf(10, 11))
        BackupFiles.crearZip(db, receipts, manifest, zip)
        return zip
    }

    @Test
    fun crearYValidarZipCorrecto() {
        val zip = crearRespaldoDePrueba(File(temp.root, "respaldo.zip"))
        val resultado = BackupFiles.validarZip(zip)
        assertTrue(resultado is ResultadoRespaldo.Valido)
        val valido = resultado as ResultadoRespaldo.Valido
        assertEquals(manifest(), valido.manifest)
        assertTrue(valido.entradas.contains("manifest.json"))
        assertTrue(valido.entradas.contains("database/gastos.db"))
        assertTrue(valido.entradas.contains("receipts/foto1.jpg"))
        assertTrue(valido.entradas.contains("receipts/thumbs/foto1.jpg"))
    }

    @Test
    fun extraerZipRecuperaBaseYFotos() {
        val zip = crearRespaldoDePrueba(File(temp.root, "respaldo.zip"))
        val destino = File(temp.root, "extraido")
        BackupFiles.extraerZip(zip, destino)
        assertTrue(File(destino, "manifest.json").isFile)
        assertTrue(File(destino, "database/gastos.db").isFile)
        assertEquals(2048L, File(destino, "database/gastos.db").length())
        assertTrue(File(destino, "receipts/foto1.jpg").isFile)
        assertTrue(File(destino, "receipts/thumbs/foto2.jpg").isFile)
        assertEquals(4, File(destino, "receipts/foto1.jpg").readBytes().size)
    }

    @Test
    fun zipConFotosQueNoCoincidenConManifiestoEsInvalido() {
        val zip = crearRespaldoDePrueba(
            File(temp.root, "malo.zip"),
            manifest(fotos = 5)
        )
        val resultado = BackupFiles.validarZip(zip)
        assertTrue(resultado is ResultadoRespaldo.Invalido)
        assertTrue((resultado as ResultadoRespaldo.Invalido).motivo.contains("manifiesto"))
    }

    @Test
    fun zipSinManifiestoEsInvalido() {
        val zip = File(temp.root, "sin_manifest.zip")
        ZipOutputStream(zip.outputStream()).use { out ->
            out.putNextEntry(ZipEntry("database/gastos.db"))
            out.write(byteArrayOf(1, 2, 3))
            out.closeEntry()
        }
        val resultado = BackupFiles.validarZip(zip)
        assertTrue(resultado is ResultadoRespaldo.Invalido)
        assertTrue((resultado as ResultadoRespaldo.Invalido).motivo.contains("manifest"))
    }

    @Test
    fun zipConVersionIncompatibleEsInvalido() {
        val zip = crearRespaldoDePrueba(
            File(temp.root, "v2.zip"),
            manifest(version = 2)
        )
        val resultado = BackupFiles.validarZip(zip)
        assertTrue(resultado is ResultadoRespaldo.Invalido)
        assertTrue((resultado as ResultadoRespaldo.Invalido).motivo.contains("compatible"))
    }

    @Test
    fun zipConRutaInseguraEsInvalido() {
        val zip = File(temp.root, "inseguro.zip")
        ZipOutputStream(zip.outputStream()).use { out ->
            out.putNextEntry(ZipEntry("manifest.json"))
            out.write(manifest().toJson().toByteArray())
            out.closeEntry()
            out.putNextEntry(ZipEntry("../malware.txt"))
            out.write(byteArrayOf(1))
            out.closeEntry()
        }
        val resultado = BackupFiles.validarZip(zip)
        assertTrue(resultado is ResultadoRespaldo.Invalido)
        assertTrue((resultado as ResultadoRespaldo.Invalido).motivo.contains("seguras"))
    }

    @Test
    fun archivoInexistenteEsInvalido() {
        val resultado = BackupFiles.validarZip(File(temp.root, "no_existe.zip"))
        assertTrue(resultado is ResultadoRespaldo.Invalido)
        assertNotNull((resultado as ResultadoRespaldo.Invalido).motivo)
    }
}
