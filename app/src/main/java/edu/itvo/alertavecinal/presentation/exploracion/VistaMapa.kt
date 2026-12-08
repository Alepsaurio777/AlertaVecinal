package edu.itvo.alertavecinal.presentation.exploracion

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import edu.itvo.alertavecinal.data.contrato.ConstantesLocales
import edu.itvo.alertavecinal.domain.model.CategoriaIncidencia
import edu.itvo.alertavecinal.domain.model.EstadoIncidencia
import edu.itvo.alertavecinal.domain.model.PuntoGeo
import edu.itvo.alertavecinal.domain.model.ReporteIncidencia
import edu.itvo.alertavecinal.presentation.mapper.aUi
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun VistaMapa(
    centro: PuntoGeo,
    radioKm: Int,
    reportes: List<ReporteIncidencia>,
    reporteSeleccionadoId: String?,
    triggerCentrarMapa: Int,
    onSeleccionarReporte: (ReporteIncidencia?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(ConstantesLocales.MapaOaxaca.ZOOM_INICIAL)
            controller.setCenter(GeoPoint(centro.latitud, centro.longitud))
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    LaunchedEffect(triggerCentrarMapa) {
        if (triggerCentrarMapa > 0) {
            mapView.controller.animateTo(
                GeoPoint(centro.latitud, centro.longitud),
                ConstantesLocales.MapaOaxaca.ZOOM_INICIAL,
                600L
            )
        }
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { mapView },
        update = { mapa ->
            mapa.overlays.clear()

            // Toque en zona vacia del mapa cierra la tarjeta preview
            val eventosOverlay = MapEventsOverlay(object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                    onSeleccionarReporte(null)
                    return false
                }

                override fun longPressHelper(p: GeoPoint?): Boolean = false
            })
            mapa.overlays.add(eventosOverlay)

            val puntoCentro = GeoPoint(centro.latitud, centro.longitud)

            // Circulo de radio de cobertura (sin globo InfoWindow al tocar)
            val circulo = Polygon(mapa).apply {
                points = Polygon.pointsAsCircle(puntoCentro, radioKm * 1000.0)
                fillPaint.color = 0x1A1C314E
                outlinePaint.color = 0x661C314E
                outlinePaint.strokeWidth = 3f
                infoWindow = null
                setOnClickListener { _, _, _ -> false }
            }
            mapa.overlays.add(circulo)

            // Marcador de centro / ubicacion actual
            val marcadorCentro = Marker(mapa).apply {
                position = puntoCentro
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = crearIconoUbicacionUsuario(context)
                setInfoWindow(null)
            }
            mapa.overlays.add(marcadorCentro)

            // Marcadores diferenciados por estado y categoria.
            // Si varios reportes coinciden en el mismo punto GPS, se separan visualmente en abanico.
            val gruposPorPosicion = reportes.groupBy { reporte ->
                val latKey = (reporte.ubicacion.latitud * 10_000).roundToInt()
                val lonKey = (reporte.ubicacion.longitud * 10_000).roundToInt()
                latKey to lonKey
            }

            gruposPorPosicion.values.forEach { grupo ->
                grupo.forEachIndexed { indice, reporte ->
                    val posicionVisual = calcularPosicionVisual(
                        ubicacion = reporte.ubicacion,
                        indiceEnGrupo = indice,
                        totalEnGrupo = grupo.size
                    )
                    val seleccionado = reporte.id == reporteSeleccionadoId
                    val marcador = Marker(mapa).apply {
                        position = posicionVisual
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        title = reporte.titulo
                        icon = crearIconoReporte(
                            context = context,
                            estado = reporte.estado,
                            categoria = reporte.categoria,
                            seleccionado = seleccionado
                        )
                        setInfoWindow(null)
                        setOnMarkerClickListener { _, _ ->
                            onSeleccionarReporte(reporte)
                            true
                        }
                    }
                    mapa.overlays.add(marcador)
                }
            }

            mapa.invalidate()
        }
    )
}

private fun crearIconoUbicacionUsuario(context: Context): Drawable {
    val density = context.resources.displayMetrics.density
    val size = (34 * density).roundToInt()
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f
    val cy = size / 2f

    val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33D94848 }
    val borde = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    val nucleo = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD94848.toInt() }

    canvas.drawCircle(cx, cy, size * 0.48f, halo)
    canvas.drawCircle(cx, cy, size * 0.28f, borde)
    canvas.drawCircle(cx, cy, size * 0.20f, nucleo)

    return BitmapDrawable(context.resources, bitmap)
}

private fun crearIconoReporte(
    context: Context,
    estado: EstadoIncidencia,
    categoria: CategoriaIncidencia,
    seleccionado: Boolean
): Drawable {
    val density = context.resources.displayMetrics.density
    val escala = if (seleccionado) 1.16f else 1.0f
    val ancho = (40 * density * escala).roundToInt()
    val alto = (48 * density * escala).roundToInt()
    val bitmap = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val colorEstado = estado.aUi().colorIndicador.toArgb()
    val cx = ancho / 2f
    val radio = ancho * 0.41f
    val cy = radio + 3 * density
    val puntaY = alto - 3.5f * density

    // Sombra suave inferior
    val sombra = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33000000 }
    canvas.drawOval(
        RectF(cx - radio * 0.44f, puntaY - 2f * density, cx + radio * 0.44f, puntaY + 2.5f * density),
        sombra
    )

    // Borde exterior blanco (o azul marino al seleccionar) en forma cuadrada redondeada + piquito
    val pinturaBorde = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (seleccionado) 0xFF1C314E.toInt() else 0xFFFFFFFF.toInt()
    }
    val bordeExtra = 2.4f * density * escala
    val rExt = radio + bordeExtra
    val puntaBorde = android.graphics.Path().apply {
        moveTo(cx - radio * 0.42f, cy + rExt - 3f * density)
        lineTo(cx, puntaY + 1.5f * density)
        lineTo(cx + radio * 0.42f, cy + rExt - 3f * density)
        close()
    }
    canvas.drawPath(puntaBorde, pinturaBorde)
    canvas.drawRoundRect(
        RectF(cx - rExt, cy - rExt, cx + rExt, cy + rExt),
        radio * 0.56f,
        radio * 0.56f,
        pinturaBorde
    )

    // Cuerpo principal en color del estado (Pendiente rojo / En revision ambar / Resuelto verde)
    val pinturaPin = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorEstado }
    val puntaPin = android.graphics.Path().apply {
        moveTo(cx - radio * 0.34f, cy + radio - 2f * density)
        lineTo(cx, puntaY - 1.2f * density)
        lineTo(cx + radio * 0.34f, cy + radio - 2f * density)
        close()
    }
    canvas.drawPath(puntaPin, pinturaPin)
    canvas.drawRoundRect(
        RectF(cx - radio, cy - radio, cx + radio, cy + radio),
        radio * 0.46f,
        radio * 0.46f,
        pinturaPin
    )

    // Simbolo solido blanco de la categoria al centro del marcador
    dibujarSimboloCategoria(
        canvas = canvas,
        categoria = categoria,
        cx = cx,
        cy = cy,
        tamano = radio * 0.64f,
        grosor = 1.9f * density * escala,
        colorFondo = colorEstado
    )

    return BitmapDrawable(context.resources, bitmap)
}

private fun dibujarSimboloCategoria(
    canvas: Canvas,
    categoria: CategoriaIncidencia,
    cx: Float,
    cy: Float,
    tamano: Float,
    grosor: Float,
    colorFondo: Int
) {
    val rellenoBlanco = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.FILL
    }
    val trazoBlanco = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.STROKE
        strokeWidth = grosor
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val recorte = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorFondo
        style = Paint.Style.FILL
    }
    val trazoRecorte = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorFondo
        style = Paint.Style.STROKE
        strokeWidth = grosor * 0.85f
        strokeCap = Paint.Cap.ROUND
    }

    when (categoria) {
        CategoriaIncidencia.BACHE_VIALIDAD -> {
            // Cono vial con franjas horizontales
            val tw = tamano * 0.20f
            val bw = tamano * 0.64f
            val topY = cy - tamano * 0.80f
            val botY = cy + tamano * 0.58f
            val cono = android.graphics.Path().apply {
                moveTo(cx - tw, topY)
                lineTo(cx + tw, topY)
                lineTo(cx + bw, botY)
                lineTo(cx - bw, botY)
                close()
            }
            canvas.drawPath(cono, rellenoBlanco)
            // Base del cono
            canvas.drawRoundRect(
                RectF(cx - tamano * 0.82f, botY - grosor * 0.3f, cx + tamano * 0.82f, botY + tamano * 0.24f),
                grosor * 0.6f,
                grosor * 0.6f,
                rellenoBlanco
            )
            // Dos franjas recortadas con el color del pin
            for (frac in floatArrayOf(0.32f, 0.64f)) {
                val y1 = topY + (botY - topY) * frac
                val y2 = y1 + (botY - topY) * 0.15f
                val hw = tw + (bw - tw) * (frac + 0.20f)
                canvas.drawRect(cx - hw, y1, cx + hw, y2, recorte)
            }
        }

        CategoriaIncidencia.BLOQUEO_VIAL -> {
            // Octagono ALTO / cierre vial con barra horizontal central
            val r = tamano * 0.84f
            val octagono = android.graphics.Path()
            for (i in 0 until 8) {
                val ang = Math.toRadians(22.5 + 45.0 * i)
                val x = cx + (r * cos(ang)).toFloat()
                val y = cy + (r * sin(ang)).toFloat()
                if (i == 0) octagono.moveTo(x, y) else octagono.lineTo(x, y)
            }
            octagono.close()
            canvas.drawPath(octagono, rellenoBlanco)
            canvas.drawRoundRect(
                RectF(cx - tamano * 0.48f, cy - tamano * 0.16f, cx + tamano * 0.48f, cy + tamano * 0.16f),
                grosor * 0.5f,
                grosor * 0.5f,
                recorte
            )
        }

        CategoriaIncidencia.ALUMBRADO -> {
            // Foco solido con rayos alrededor
            val r = tamano * 0.46f
            val by = cy - tamano * 0.12f
            canvas.drawCircle(cx, by, r, rellenoBlanco)
            canvas.drawRect(
                cx - r * 0.54f,
                by + r * 0.62f,
                cx + r * 0.54f,
                by + r * 1.24f,
                rellenoBlanco
            )
            canvas.drawRoundRect(
                RectF(cx - r * 0.38f, by + r * 1.32f, cx + r * 0.38f, by + r * 1.66f),
                grosor * 0.4f,
                grosor * 0.4f,
                rellenoBlanco
            )
            val rayos = intArrayOf(-145, -90, -35, 10, 170)
            for (deg in rayos) {
                val rad = Math.toRadians(deg.toDouble())
                val x1 = cx + (cos(rad) * r * 1.35f).toFloat()
                val y1 = by + (sin(rad) * r * 1.35f).toFloat()
                val x2 = cx + (cos(rad) * r * 1.78f).toFloat()
                val y2 = by + (sin(rad) * r * 1.78f).toFloat()
                canvas.drawLine(x1, y1, x2, y2, trazoBlanco)
            }
        }

        CategoriaIncidencia.AGUA_DRENAJE -> {
            // Grifo / tuberia con gota saliendo
            canvas.drawRoundRect(
                RectF(cx - tamano * 0.80f, cy - tamano * 0.28f, cx + tamano * 0.44f, cy + tamano * 0.10f),
                grosor * 0.7f,
                grosor * 0.7f,
                rellenoBlanco
            )
            canvas.drawRoundRect(
                RectF(cx + tamano * 0.10f, cy - tamano * 0.22f, cx + tamano * 0.50f, cy + tamano * 0.34f),
                grosor * 0.7f,
                grosor * 0.7f,
                rellenoBlanco
            )
            // Manija superior
            val trazoGrueso = Paint(trazoBlanco).apply { strokeWidth = grosor * 1.35f }
            canvas.drawLine(cx - tamano * 0.32f, cy - tamano * 0.62f, cx + tamano * 0.16f, cy - tamano * 0.62f, trazoGrueso)
            canvas.drawLine(cx - tamano * 0.08f, cy - tamano * 0.62f, cx - tamano * 0.08f, cy - tamano * 0.24f, trazoGrueso)
            // Gota debajo del grifo
            canvas.drawOval(
                RectF(cx + tamano * 0.14f, cy + tamano * 0.46f, cx + tamano * 0.48f, cy + tamano * 0.84f),
                rellenoBlanco
            )
        }

        CategoriaIncidencia.BASURA_LIMPIEZA -> {
            // Bote de basura solido con tapa y ranuras limpias
            val bw = tamano * 0.56f
            val top = cy - tamano * 0.36f
            val bot = cy + tamano * 0.74f
            canvas.drawRoundRect(
                RectF(cx - bw * 1.26f, top - tamano * 0.20f, cx + bw * 1.26f, top - tamano * 0.02f),
                grosor * 0.5f,
                grosor * 0.5f,
                rellenoBlanco
            )
            canvas.drawRoundRect(
                RectF(cx - bw * 0.46f, top - tamano * 0.40f, cx + bw * 0.46f, top - tamano * 0.16f),
                grosor * 0.5f,
                grosor * 0.5f,
                rellenoBlanco
            )
            val cuerpo = android.graphics.Path().apply {
                moveTo(cx - bw, top + tamano * 0.06f)
                lineTo(cx + bw, top + tamano * 0.06f)
                lineTo(cx + bw * 0.80f, bot)
                lineTo(cx - bw * 0.80f, bot)
                close()
            }
            canvas.drawPath(cuerpo, rellenoBlanco)
            for (dx in floatArrayOf(-bw * 0.34f, 0f, bw * 0.34f)) {
                canvas.drawLine(cx + dx, top + tamano * 0.24f, cx + dx * 0.88f, bot - tamano * 0.18f, trazoRecorte)
            }
        }

        CategoriaIncidencia.RIESGO_URBANO -> {
            // Triangulo solido de advertencia con signo ! recortado
            val tri = android.graphics.Path().apply {
                moveTo(cx, cy - tamano * 0.82f)
                lineTo(cx - tamano * 0.86f, cy + tamano * 0.68f)
                lineTo(cx + tamano * 0.86f, cy + tamano * 0.68f)
                close()
            }
            canvas.drawPath(tri, rellenoBlanco)
            canvas.drawRoundRect(
                RectF(cx - grosor * 0.62f, cy - tamano * 0.32f, cx + grosor * 0.62f, cy + tamano * 0.22f),
                grosor * 0.5f,
                grosor * 0.5f,
                recorte
            )
            canvas.drawCircle(cx, cy + tamano * 0.44f, grosor * 0.72f, recorte)
        }
    }
}

private fun calcularPosicionVisual(
    ubicacion: PuntoGeo,
    indiceEnGrupo: Int,
    totalEnGrupo: Int
): GeoPoint {
    if (totalEnGrupo <= 1) {
        return GeoPoint(ubicacion.latitud, ubicacion.longitud)
    }
    val angulo = (2.0 * PI * indiceEnGrupo) / totalEnGrupo
    val radioGrados = 0.00022
    val deltaLat = radioGrados * cos(angulo)
    val deltaLon = radioGrados * sin(angulo) / cos(Math.toRadians(ubicacion.latitud)).coerceAtLeast(0.2)
    return GeoPoint(
        ubicacion.latitud + deltaLat,
        ubicacion.longitud + deltaLon
    )
}

internal fun formatearDistancia(origen: PuntoGeo, destino: PuntoGeo): String {
    val radioTierraKm = 6371.0
    val dLat = Math.toRadians(destino.latitud - origen.latitud)
    val dLon = Math.toRadians(destino.longitud - origen.longitud)
    val sinLat = sin(dLat / 2).pow(2)
    val sinLon = sin(dLon / 2).pow(2)
    val h = sinLat + cos(Math.toRadians(origen.latitud)) * cos(Math.toRadians(destino.latitud)) * sinLon
    val metros = (2 * radioTierraKm * atan2(sqrt(h), sqrt(1 - h)) * 1000.0).roundToInt()

    return if (metros < 1000) {
        "$metros m"
    } else {
        val km = metros / 1000.0
        String.format("%.1f km", km)
    }
}
