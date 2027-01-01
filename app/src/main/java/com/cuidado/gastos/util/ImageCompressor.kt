package com.cuidado.gastos.util

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/** Comprime fotos de bauchers a ~1080 px de ancho y ~200 KB, y genera una miniatura. */
object ImageCompressor {

    const val ANCHO_MAX = 1080
    const val PESO_MAX_BYTES = 200 * 1024
    private const val ANCHO_MINIATURA = 240

    fun comprimirArchivo(origen: File, destino: File, miniatura: File? = null): Boolean {
        return try {
            val bitmap = decodificarArchivo(origen) ?: return false
            guardar(bitmap, destino, miniatura)
        } catch (_: Exception) {
            false
        }
    }

    fun comprimirUri(
        resolver: ContentResolver,
        uri: Uri,
        destino: File,
        miniatura: File? = null
    ): Boolean {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

            val opts = BitmapFactory.Options().apply {
                inSampleSize = calcularSampleSize(bounds.outWidth, bounds.outHeight)
            }
            var bitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return false

            val orientacion = try {
                resolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            } catch (_: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }

            bitmap = aplicarRotacion(bitmap, orientacion)
            bitmap = escalar(bitmap, ANCHO_MAX)
            guardar(bitmap, destino, miniatura)
        } catch (_: Exception) {
            false
        }
    }

    private fun decodificarArchivo(origen: File): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(origen.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val opts = BitmapFactory.Options().apply {
            inSampleSize = calcularSampleSize(bounds.outWidth, bounds.outHeight)
        }
        var bitmap = BitmapFactory.decodeFile(origen.absolutePath, opts) ?: return null

        val orientacion = try {
            ExifInterface(origen.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        bitmap = aplicarRotacion(bitmap, orientacion)
        return escalar(bitmap, ANCHO_MAX)
    }

    private fun calcularSampleSize(ancho: Int, alto: Int): Int {
        var sample = 1
        var w = ancho
        var h = alto
        val ladoMayor = maxOf(w, h)
        while (ladoMayor / sample > ANCHO_MAX * 2) {
            sample *= 2
        }
        return sample
    }

    private fun escalar(bitmap: Bitmap, anchoMax: Int): Bitmap {
        if (bitmap.width <= anchoMax) return bitmap
        val alto = (bitmap.height.toLong() * anchoMax / bitmap.width).toInt().coerceAtLeast(1)
        val salida = Bitmap.createScaledBitmap(bitmap, anchoMax, alto, true)
        if (salida !== bitmap) bitmap.recycle()
        return salida
    }

    private fun aplicarRotacion(bitmap: Bitmap, orientacion: Int): Bitmap {
        val matriz = Matrix()
        when (orientacion) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matriz.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matriz.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matriz.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matriz.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matriz.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matriz.postRotate(90f)
                matriz.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matriz.postRotate(270f)
                matriz.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        val salida = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matriz, true)
        if (salida !== bitmap) bitmap.recycle()
        return salida
    }

    private fun guardar(bitmap: Bitmap, destino: File, miniatura: File?): Boolean {
        return try {
            destino.parentFile?.mkdirs()
            var calidad = 85
            var escrito = false
            while (calidad >= 35) {
                val baos = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, calidad, baos)
                if (baos.size() <= PESO_MAX_BYTES || calidad <= 45) {
                    destino.writeBytes(baos.toByteArray())
                    escrito = true
                    break
                }
                calidad -= 10
            }
            if (!escrito) return false

            if (miniatura != null) {
                miniatura.parentFile?.mkdirs()
                val anchoMini = minOf(ANCHO_MINIATURA, bitmap.width)
                val altoMini = (bitmap.height.toLong() * anchoMini / bitmap.width).toInt().coerceAtLeast(1)
                val mini = Bitmap.createScaledBitmap(bitmap, anchoMini, altoMini, true)
                FileOutputStream(miniatura).use { out ->
                    mini.compress(Bitmap.CompressFormat.JPEG, 70, out)
                }
                if (mini !== bitmap) mini.recycle()
            }
            true
        } catch (_: Exception) {
            false
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }
}
