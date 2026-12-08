package edu.itvo.alertavecinal.presentation.detalle

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import edu.itvo.alertavecinal.R
import edu.itvo.alertavecinal.domain.model.EstadoIncidencia
import edu.itvo.alertavecinal.domain.model.EstadoSincronizacion
import edu.itvo.alertavecinal.domain.model.ReporteIncidencia
import edu.itvo.alertavecinal.presentation.mapper.aUi
import java.io.File

@Composable
fun DetalleRoute(
    onVolver: () -> Unit,
    onIrALogin: () -> Unit,
    viewModel: DetalleViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.efectos.collect { efecto ->
            when (efecto) {
                DetalleEfecto.RequiereLogin -> {
                    Toast.makeText(
                        context,
                        "Inicia sesión para confirmar o actualizar reportes.",
                        Toast.LENGTH_SHORT
                    ).show()
                    onIrALogin()
                }
            }
        }
    }

    DetalleScreen(
        estado = estado,
        onEvento = viewModel::onEvento,
        onVolver = onVolver
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetalleScreen(
    estado: DetalleUiState,
    onEvento: (DetalleUiEvent) -> Unit,
    onVolver: () -> Unit
) {
    val reporte = estado.reporte

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (reporte != null) {
                BarraAccionesDetalle(
                    reporte = reporte,
                    estado = estado,
                    onAlternarVoto = { onEvento(DetalleUiEvent.AlternarVoto) },
                    onResolver = { onEvento(DetalleUiEvent.CambiarEstado(EstadoIncidencia.RESUELTO)) }
                )
            }
        }
    ) { padding ->
        if (estado.cargando) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        if (reporte == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "No se encontró el reporte",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(12.dp))
                FilledTonalButton(onClick = onVolver, shape = CircleShape) {
                    Text("Volver al mapa")
                }
            }
            return@Scaffold
        }

        val categoriaUi = reporte.categoria.aUi()
        val pendienteOffline = reporte.estadoSincronizacion != EstadoSincronizacion.SINCRONIZADO

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
        ) {
            // Cabecera fotografica superior con boton atras flotante
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoriaUi.icono,
                    contentDescription = stringResource(categoriaUi.etiquetaRes),
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                )

                val modeloFoto = resolverModeloFoto(reporte.rutaFoto)
                if (modeloFoto != null) {
                    AsyncImage(
                        model = modeloFoto,
                        contentDescription = reporte.titulo,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                Surface(
                    onClick = onVolver,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(16.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shadowElevation = 4.dp
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver",
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Tarjeta principal superpuesta con esquinas superiores redondeadas
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-24).dp),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Chip de categoria + indicador pendiente si aplica
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = categoriaUi.icono,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(categoriaUi.etiquetaRes),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        if (pendienteOffline) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CloudOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Pendiente de envío",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    // Titulo principal
                    Text(
                        text = reporte.titulo,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Ciclo de vida: Pendiente · En revision · Resuelto
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EstadoIncidencia.entries.forEach { paso ->
                            val ui = paso.aUi()
                            val esActual = paso == reporte.estado
                            Surface(
                                modifier = Modifier.alpha(if (esActual) 1f else 0.42f),
                                color = ui.colorFondo,
                                shape = CircleShape,
                                border = if (esActual) {
                                    BorderStroke(1.2.dp, ui.colorIndicador)
                                } else {
                                    null
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(ui.colorIndicador)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(ui.etiquetaRes),
                                        color = ui.colorTexto,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (esActual) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Direccion, tiempo relativo y confirmaciones vecinales
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val tiempoTexto = formatearTiempoRelativo(reporte.creadoEnMs)
                        val lineaUbicacion = buildString {
                            if (!reporte.referenciaDireccion.isNullOrBlank()) {
                                append(reporte.referenciaDireccion)
                                append(" · ")
                            }
                            append(tiempoTexto)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = lineaUbicacion,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = pluralStringResource(
                                id = R.plurals.confirmaciones_vecinales,
                                count = reporte.totalVotos,
                                reporte.totalVotos
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Descripcion completa
                    Text(
                        text = reporte.descripcion,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Accion adicional para el autor si aun esta en PENDIENTE
                    if (estado.puedeMarcarEnRevision) {
                        FilledTonalButton(
                            onClick = { onEvento(DetalleUiEvent.CambiarEstado(EstadoIncidencia.EN_REVISION)) },
                            enabled = !estado.procesandoEstado,
                            shape = CircleShape
                        ) {
                            Text("Marcar en revisión")
                        }
                    }

                    if (estado.mensajeError != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = estado.mensajeError,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (estado.mensajeInfo != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = estado.mensajeInfo,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BarraAccionesDetalle(
    reporte: ReporteIncidencia,
    estado: DetalleUiState,
    onAlternarVoto: () -> Unit,
    onResolver: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Boton Confirmar / Confirmado · N
            Button(
                onClick = onAlternarVoto,
                enabled = !estado.procesandoVoto &&
                    reporte.estadoSincronizacion == EstadoSincronizacion.SINCRONIZADO,
                modifier = Modifier
                    .weight(1.2f)
                    .height(48.dp),
                shape = CircleShape,
                colors = if (reporte.usuarioVoto) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            ) {
                if (estado.procesandoVoto) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = if (reporte.usuarioVoto) {
                            Icons.Rounded.ThumbUp
                        } else {
                            Icons.Outlined.ThumbUp
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val textoVoto = if (reporte.usuarioVoto) {
                        "Confirmado · ${reporte.totalVotos}"
                    } else {
                        "Confirmar · ${reporte.totalVotos}"
                    }
                    Text(
                        text = textoVoto,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Boton Resolver (habilitado solo para el autor cuando no esta RESUELTO)
            val habilitarResolver = estado.puedeMarcarResuelto &&
                !estado.procesandoEstado &&
                reporte.estadoSincronizacion == EstadoSincronizacion.SINCRONIZADO
            OutlinedButton(
                onClick = onResolver,
                enabled = habilitarResolver,
                modifier = Modifier
                    .weight(0.9f)
                    .height(48.dp),
                shape = CircleShape
            ) {
                if (estado.procesandoEstado) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = if (estado.esAutor || reporte.estado == EstadoIncidencia.RESUELTO) {
                            Icons.Rounded.CheckCircle
                        } else {
                            Icons.Outlined.Lock
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (reporte.estado == EstadoIncidencia.RESUELTO) "Resuelto" else "Resolver",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

private fun resolverModeloFoto(rutaFoto: String?): Any? {
    val ruta = rutaFoto?.takeIf { it.isNotBlank() } ?: return null
    return if (ruta.startsWith("http://") || ruta.startsWith("https://")) {
        ruta
    } else {
        File(ruta).takeIf { it.exists() }
    }
}

private fun formatearTiempoRelativo(creadoEnMs: Long): String {
    val diffMs = (System.currentTimeMillis() - creadoEnMs).coerceAtLeast(0L)
    val minutos = diffMs / 60_000L
    val horas = minutos / 60L
    val dias = horas / 24L
    return when {
        minutos < 1L -> "Hace un momento"
        minutos < 60L -> "Hace $minutos min"
        horas < 24L -> "Hace $horas h"
        dias == 1L -> "Hace 1 día"
        else -> "Hace $dias días"
    }
}
