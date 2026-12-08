package edu.itvo.alertavecinal.presentation.exploracion

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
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
    val escala = if (seleccionado) 1.18f else 1.0f
    val ancho = (36 * density * escala).roundToInt()
    val alto = (44 * density * escala).roundToInt()
    val bitmap = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val colorEstado = estado.aUi().colorIndicador.toArgb()
    val cx = ancho / 2f
    val radio = ancho * 0.42f
    val cy = radio + 2 * density

    // Sombra suave inferior
    val sombra = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33000000 }
    canvas.drawCircle(cx, alto - 3 * density, 5 * density, sombra)

    // Punta del pin
    val pinturaPin = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorEstado }
    val path = android.graphics.Path().apply {
        moveTo(cx - radio * 0.55f, cy + radio * 0.65f)
        lineTo(cx, alto - 3 * density)
        lineTo(cx + radio * 0.55f, cy + radio * 0.65f)
        close()
    }
    canvas.drawPath(path, pinturaPin)

    // Borde blanco + circulo principal
    val pinturaBorde = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (seleccionado) 0xFF1C314E.toInt() else 0xFFFFFFFF.toInt()
    }
    canvas.drawCircle(cx, cy, radio + 2 * density, pinturaBorde)
    canvas.drawCircle(cx, cy, radio - 1 * density, pinturaPin)

    // Simbolo vectorial blanco de la categoria al centro del pin
    dibujarSimboloCategoria(
        canvas = canvas,
        categoria = categoria,
        cx = cx,
        cy = cy,
        tamano = radio * 0.56f,
        grosor = 1.9f * density * escala
    )

    return BitmapDrawable(context.resources, bitmap)
}

private fun dibujarSimboloCategoria(
    canvas: Canvas,
    categoria: CategoriaIncidencia,
    cx: Float,
    cy: Float,
    tamano: Float,
    grosor: Float
) {
    val trazo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.STROKE
        strokeWidth = grosor
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val relleno = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.FILL
    }

    when (categoria) {
        CategoriaIncidencia.BACHE_VIALIDAD -> {
            // Cono/bache vial: linea de carretera con hueco central
            val path = android.graphics.Path().apply {
                moveTo(cx - tamano, cy + tamano * 0.1f)
                lineTo(cx - tamano * 0.45f, cy + tamano * 0.1f)
                quadTo(cx, cy + tamano * 0.9f, cx + tamano * 0.45f, cy + tamano * 0.1f)
                lineTo(cx + tamano, cy + tamano * 0.1f)
            }
            canvas.drawPath(path, trazo)
            // Pequeño cono arriba
            val cono = android.graphics.Path().apply {
                moveTo(cx, cy - tamano * 0.85f)
                lineTo(cx - tamano * 0.42f, cy - tamano * 0.15f)
                lineTo(cx + tamano * 0.42f, cy - tamano * 0.15f)
                close()
            }
            canvas.drawPath(cono, relleno)
        }

        CategoriaIncidencia.BLOQUEO_VIAL -> {
            // Circulo con diagonal (prohibido el paso)
            val r = tamano * 0.82f
            canvas.drawCircle(cx, cy, r, trazo)
            val d = r * 0.68f
            canvas.drawLine(cx - d, cy - d, cx + d, cy + d, trazo)
        }

        CategoriaIncidencia.ALUMBRADO -> {
            // Bombilla / foco
            val r = tamano * 0.52f
            canvas.drawCircle(cx, cy - tamano * 0.22f, r, trazo)
            canvas.drawLine(cx - r * 0.55f, cy + tamano * 0.52f, cx + r * 0.55f, cy + tamano * 0.52f, trazo)
            canvas.drawLine(cx - r * 0.35f, cy + tamano * 0.82f, cx + r * 0.35f, cy + tamano * 0.82f, trazo)
        }

        CategoriaIncidencia.AGUA_DRENAJE -> {
            // Gota de agua
            val gota = android.graphics.Path().apply {
                moveTo(cx, cy - tamano * 0.92f)
                cubicTo(
                    cx + tamano * 0.85f, cy + tamano * 0.05f,
                    cx + tamano * 0.72f, cy + tamano * 0.88f,
                    cx, cy + tamano * 0.88f
                )
                cubicTo(
                    cx - tamano * 0.72f, cy + tamano * 0.88f,
                    cx - tamano * 0.85f, cy + tamano * 0.05f,
                    cx, cy - tamano * 0.92f
                )
                close()
            }
            canvas.drawPath(gota, relleno)
        }

        CategoriaIncidencia.BASURA_LIMPIEZA -> {
            // Bote de basura con tapa
            val w = tamano * 0.68f
            val top = cy - tamano * 0.45f
            val bottom = cy + tamano * 0.75f
            canvas.drawLine(cx - w * 1.15f, top, cx + w * 1.15f, top, trazo)
            canvas.drawLine(cx - w * 0.35f, top - tamano * 0.28f, cx + w * 0.35f, top - tamano * 0.28f, trazo)
            val cuerpo = android.graphics.Path().apply {
                moveTo(cx - w * 0.85f, top)
                lineTo(cx - w * 0.68f, bottom)
                lineTo(cx + w * 0.68f, bottom)
                lineTo(cx + w * 0.85f, top)
            }
            canvas.drawPath(cuerpo, trazo)
            canvas.drawLine(cx, top + tamano * 0.25f, cx, bottom - tamano * 0.22f, trazo)
        }

        CategoriaIncidencia.RIESGO_URBANO -> {
            // Triangulo de advertencia con signo !
            val tri = android.graphics.Path().apply {
                moveTo(cx, cy - tamano * 0.88f)
                lineTo(cx - tamano * 0.88f, cy + tamano * 0.72f)
                lineTo(cx + tamano * 0.88f, cy + tamano * 0.72f)
                close()
            }
            canvas.drawPath(tri, trazo)
            canvas.drawLine(cx, cy - tamano * 0.25f, cx, cy + tamano * 0.22f, trazo)
            canvas.drawCircle(cx, cy + tamano * 0.48f, grosor * 0.6f, relleno)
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
