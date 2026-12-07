package edu.itvo.alertavecinal.presentation.exploracion

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import edu.itvo.alertavecinal.R
import edu.itvo.alertavecinal.domain.model.PuntoGeo
import edu.itvo.alertavecinal.domain.model.ReporteIncidencia
import edu.itvo.alertavecinal.presentation.components.SelectorSegmentado
import edu.itvo.alertavecinal.presentation.mapper.aUi

@Composable
fun ExploracionRoute(
    onIrANuevoReporte: () -> Unit,
    onIrADetalle: (String) -> Unit,
    onIrAAjustes: () -> Unit,
    viewModel: ExploracionViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    val lanzadorPermisos = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { resultados ->
        val concedido = resultados[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            resultados[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onEvento(ExploracionUiEvent.PermisoUbicacionResultado(concedido))
    }

    LaunchedEffect(Unit) {
        val yaConcedido = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (yaConcedido) {
            viewModel.onEvento(ExploracionUiEvent.PermisoUbicacionResultado(true))
        } else {
            lanzadorPermisos.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    ExploracionScreen(
        estado = estado,
        onEvento = viewModel::onEvento,
        onSolicitarCentrarUbicacion = {
            if (estado.permisoUbicacionConcedido) {
                viewModel.onEvento(ExploracionUiEvent.CentrarEnMiUbicacion)
            } else {
                lanzadorPermisos.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        },
        onIrANuevoReporte = onIrANuevoReporte,
        onIrADetalle = onIrADetalle,
        onIrAAjustes = onIrAAjustes
    )
}

@Composable
fun ExploracionScreen(
    estado: ExploracionUiState,
    onEvento: (ExploracionUiEvent) -> Unit,
    onSolicitarCentrarUbicacion: () -> Unit,
    onIrANuevoReporte: () -> Unit,
    onIrADetalle: (String) -> Unit,
    onIrAAjustes: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Contenido principal: Mapa o Lista
        when (estado.pestana) {
            PestanaExploracion.MAPA -> {
                VistaMapa(
                    centro = estado.centro,
                    radioKm = estado.radioKm,
                    reportes = estado.reportes,
                    reporteSeleccionadoId = estado.reporteSeleccionado?.id,
                    triggerCentrarMapa = estado.triggerCentrarMapa,
                    onSeleccionarReporte = {
                        onEvento(ExploracionUiEvent.SeleccionarReporte(it))
                    }
                )
            }
            PestanaExploracion.LISTA -> {
                VistaLista(
                    centro = estado.centro,
                    reportes = estado.reportes,
                    cargando = estado.cargando,
                    sinConexion = estado.sinConexion,
                    onRefrescar = { onEvento(ExploracionUiEvent.Refrescar) },
                    onAbrirDetalle = onIrADetalle,
                    onAbrirFiltros = { onEvento(ExploracionUiEvent.AbrirFiltros) }
                )
            }
        }

        // Pildora superior flotante ("N reportes · X km" + boton filtros) + banner sin conexion
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = { onEvento(ExploracionUiEvent.AbrirFiltros) },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (estado.cargando && estado.pestana == PestanaExploracion.MAPA) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp
                        )
                    }
                    val etiquetaConteo = if (estado.reportes.size == 1) {
                        "1 reporte"
                    } else {
                        "${estado.reportes.size} reportes"
                    }
                    Text(
                        text = "$etiquetaConteo · ${estado.radioKm} km",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Filtros",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (estado.sinConexion) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudOff,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = stringResource(R.string.modo_sin_conexion_banner),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Controles inferiores flotantes (tarjeta preview, botones circulares, switch Mapa|Lista y FAB +)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (estado.pestana == PestanaExploracion.MAPA && estado.reporteSeleccionado != null) {
                    TarjetaPreviewMapa(
                        reporte = estado.reporteSeleccionado,
                        centro = estado.centro,
                        onAbrirDetalle = { onIrADetalle(estado.reporteSeleccionado.id) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                // Botones circulares laterales (Ajustes + Mi ubicacion en Mapa)
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SmallFloatingActionButton(
                        onClick = onIrAAjustes,
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Ajustes",
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (estado.pestana == PestanaExploracion.MAPA) {
                        SmallFloatingActionButton(
                            onClick = onSolicitarCentrarUbicacion,
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary,
                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = "Mi ubicación",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Fila inferior: Switch [Mapa | Lista] centrado + FAB azul marino [+]
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    shadowElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    SelectorSegmentado(
                        opciones = PestanaExploracion.entries,
                        seleccionada = estado.pestana,
                        etiqueta = { pestana ->
                            when (pestana) {
                                PestanaExploracion.MAPA -> "Mapa"
                                PestanaExploracion.LISTA -> "Lista"
                            }
                        },
                        onSeleccionar = { onEvento(ExploracionUiEvent.CambiarPestana(it)) }
                    )
                }

                FloatingActionButton(
                    onClick = onIrANuevoReporte,
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Nuevo reporte"
                    )
                }
            }
        }
    }

    if (estado.mostrarFiltros) {
        HojaFiltros(
            radioInicialKm = estado.radioKm,
            categoriasIniciales = estado.categoriasVisibles,
            totalReportesActuales = estado.reportes.size,
            onAplicar = { radio, categorias ->
                onEvento(ExploracionUiEvent.AplicarFiltros(radio, categorias))
            },
            onDescartar = { onEvento(ExploracionUiEvent.CerrarFiltros) }
        )
    }
}

@Composable
private fun TarjetaPreviewMapa(
    reporte: ReporteIncidencia,
    centro: PuntoGeo,
    onAbrirDetalle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val estadoUi = reporte.estado.aUi()
    val distancia = formatearDistancia(centro, reporte.ubicacion)

    Card(
        onClick = onAbrirDetalle,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = reporte.titulo,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (reporte.usuarioVoto) {
                            Icons.Rounded.ThumbUp
                        } else {
                            Icons.Outlined.ThumbUp
                        },
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = reporte.totalVotos.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Surface(
                color = estadoUi.colorFondo,
                shape = CircleShape
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(estadoUi.colorIndicador)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(estadoUi.etiquetaRes),
                        color = estadoUi.colorTexto,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val ubicacionTexto = buildString {
                    append(distancia)
                    if (!reporte.referenciaDireccion.isNullOrBlank()) {
                        append(" · ")
                        append(reporte.referenciaDireccion)
                    }
                }
                Text(
                    text = ubicacionTexto,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Ver",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
