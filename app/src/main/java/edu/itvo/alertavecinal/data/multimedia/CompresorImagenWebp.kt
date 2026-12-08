package edu.itvo.alertavecinal.data.multimedia

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import edu.itvo.alertavecinal.data.contrato.ConstantesLocales
import edu.itvo.alertavecinal.domain.multimedia.ProcesadorFoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

@Singleton
class CompresorImagenWebp @Inject constructor(
    @param:ApplicationContext private val context: Context
) : ProcesadorFoto {

    override suspend fun comprimirDesdeUri(uriOrigen: String): String = withContext(Dispatchers.IO) {
        val uri = Uri.parse(uriOrigen)
        val ladoMaximo = ConstantesLocales.Multimedia.LADO_MAXIMO_PX

        // Paso 1: Leer rotación EXIF antes de decodificar
        val gradosRotacion = leerRotacionExif(uri)

        // Paso 2: Leer dimensiones sin cargar la imagen en RAM y decodificar con submuestreo
        val opcionesLimites = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        val streamLimites = context.contentResolver.openInputStream(uri)
            ?: throw IOException("No se pudo abrir la imagen desde la URI: $uri")
        streamLimites.use { stream ->
            BitmapFactory.decodeStream(stream, null, opcionesLimites)
        }
        if (opcionesLimites.outWidth <= 0 || opcionesLimites.outHeight <= 0) {
            throw IOException("No se pudieron leer las dimensiones de la imagen: $uri")
        }

        val opcionesDecodificacion = BitmapFactory.Options().apply {
            inSampleSize = calcularInSampleSize(
                ancho = opcionesLimites.outWidth,
                alto = opcionesLimites.outHeight,
                ladoMaximo = ladoMaximo
            )
        }

        val bitmapDecodificado = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opcionesDecodificacion)
        } ?: throw IOException("No se pudo decodificar la imagen desde la URI: $uri")

        // Paso 3: Escalar y rotar con Matrix si hace falta
        val bitmapFinal = transformarBitmap(
            origen = bitmapDecodificado,
            ladoMaximo = ladoMaximo,
            grados = gradosRotacion
        )

        // Paso 4: Preparar archivo persistente en filesDir
        val carpetaEvidencias = File(
            context.filesDir,
            ConstantesLocales.Multimedia.SUBCARPETA_EVIDENCIAS
        ).apply { mkdirs() }

        val nombreArchivo = "evidencia_${UUID.randomUUID()}.${ConstantesLocales.Multimedia.EXTENSION_WEBP}"
        val archivoDestino = File(carpetaEvidencias, nombreArchivo)

        // Paso 5: Comprimir a WebP y liberar memoria del Bitmap
        try {
            FileOutputStream(archivoDestino).use { salida ->
                val exito = bitmapFinal.compress(
                    obtenerFormatoWebp(),
                    ConstantesLocales.Multimedia.CALIDAD_WEBP,
                    salida
                )
                if (!exito) {
                    throw IOException("Falló la compresión WebP de la imagen")
                }
            }
        } catch (e: Throwable) {
            archivoDestino.delete()
            throw e
        } finally {
            bitmapFinal.recycle()
        }

        archivoDestino.absolutePath
    }

    override fun crearRutaTemporalCamara(): String {
        val carpetaTemporal = File(
            context.cacheDir,
            ConstantesLocales.Multimedia.SUBCARPETA_CAMARA_TEMPORAL
        ).apply { mkdirs() }

        return File(carpetaTemporal, "captura_${UUID.randomUUID()}.jpg").absolutePath
    }

    private fun leerRotacionExif(uri: Uri): Float = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }
    }.getOrNull() ?: 0f

    private fun calcularInSampleSize(ancho: Int, alto: Int, ladoMaximo: Int): Int {
        var inSampleSize = 1
        var ladoMayor = max(ancho, alto)
        while (ladoMayor / 2 >= ladoMaximo) {
            inSampleSize *= 2
            ladoMayor /= 2
        }
        return inSampleSize
    }

    private fun transformarBitmap(origen: Bitmap, ladoMaximo: Int, grados: Float): Bitmap {
        val ladoMayorActual = max(origen.width, origen.height)
        val necesitaEscalar = ladoMayorActual > ladoMaximo
        val necesitaRotar = grados != 0f

        if (!necesitaEscalar && !necesitaRotar) return origen

        val matriz = Matrix().apply {
            if (necesitaEscalar) {
                val factor = ladoMaximo.toFloat() / ladoMayorActual.toFloat()
                postScale(factor, factor)
            }
            if (necesitaRotar) {
                postRotate(grados)
            }
        }

        val transformado = Bitmap.createBitmap(
            origen,
            0,
            0,
            origen.width,
            origen.height,
            matriz,
            true
        )

        if (transformado !== origen) {
            origen.recycle()
        }
        return transformado
    }

    @Suppress("DEPRECATION")
    private fun obtenerFormatoWebp(): Bitmap.CompressFormat {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.WEBP
        }
    }
}
