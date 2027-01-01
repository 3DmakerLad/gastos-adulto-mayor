package com.cuidado.gastos.data.backup

import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Contenido de manifest.json dentro del respaldo .zip. */
data class BackupManifest(
    val formatVersion: Int = FORMAT_VERSION,
    val appVersion: String,
    val exportedAt: Long,
    val expenseCount: Int,
    val photoCount: Int
) {
    fun toJson(): String = JSONObject().apply {
        put("formatVersion", formatVersion)
        put("appVersion", appVersion)
        put("exportedAt", exportedAt)
        put("expenseCount", expenseCount)
        put("photoCount", photoCount)
    }.toString(2)

    companion object {
        const val FORMAT_VERSION = 1
        const val NOMBRE_MANIFEST = "manifest.json"
        const val RUTA_DB = "database/gastos.db"
        const val CARPETA_FOTOS = "receipts/"

        fun fromJson(json: String): BackupManifest? {
            return try {
                val obj = JSONObject(json)
                if (!obj.has("formatVersion") || !obj.has("appVersion") ||
                    !obj.has("exportedAt") || !obj.has("expenseCount") ||
                    !obj.has("photoCount")
                ) {
                    return null
                }
                val version = obj.getInt("formatVersion")
                val appVersion = obj.getString("appVersion")
                val exportedAt = obj.getLong("exportedAt")
                val expenseCount = obj.getInt("expenseCount")
                val photoCount = obj.getInt("photoCount")
                if (appVersion.isBlank() || exportedAt <= 0L || expenseCount < 0 || photoCount < 0) {
                    null
                } else {
                    BackupManifest(version, appVersion, exportedAt, expenseCount, photoCount)
                }
            } catch (_: Exception) {
                null
            }
        }

        fun compatible(manifest: BackupManifest): Boolean =
            manifest.formatVersion == FORMAT_VERSION

        fun nombreSugerido(millis: Long = System.currentTimeMillis(), zona: ZoneId = ZoneId.systemDefault()): String {
            val sello = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmm")
                .format(Instant.ofEpochMilli(millis).atZone(zona))
            return "respaldo_gastos_$sello.zip"
        }
    }
}
