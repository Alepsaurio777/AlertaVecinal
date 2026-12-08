package edu.itvo.alertavecinal.presentation.nuevo

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import edu.itvo.alertavecinal.domain.model.CategoriaIncidencia
import edu.itvo.alertavecinal.domain.reglas.ReglasDominio
import edu.itvo.alertavecinal.presentation.mapper.aUi
import java.io.File

@Composable
fun NuevoReporteRoute(
    onVolver: () -> Unit,
    viewModel: NuevoReporteViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    var uriCapturaPendiente by rememberSaveable { mutableStateOf<Uri?>(null) }

    val lanzadorCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { tomada ->
        val uri = uriCapturaPendiente
        if (tomada && uri != null) {
            viewModel.onEvento(NuevoReporteUiEvent.ProcesarFotoUri(uri.toString()))
        }
    }

    fun abrirCamara() {
        val archivoTemporal = File(viewModel.crearRutaTemporalCamara())
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            archivoTemporal
        )
        uriCapturaPendiente = uri
        lanzadorCamara.launch(uri)
    }

    val lanzadorPermisoCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            abrirCamara()
        } else {
            Toast.makeText(
                context,
                "Permiso de cámara denegado. Puedes elegir una foto desde tu galería.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val lanzadorGaleria = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onEvento(NuevoReporteUiEvent.ProcesarFotoUri(uri.toString()))
        }
    }

    val lanzadorPermisoUbicacion = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { resultados ->
        val concedido = resultados[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            resultados[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (concedido) {
            viewModel.onEvento(NuevoReporteUiEvent.DetectarUbicacion)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.efectos.collect { efecto ->
            when (efecto) {
                is NuevoReporteEfecto.ReporteCreado -> {
                    val mensaje = if (efecto.pendienteOffline) {
                        "Sin conexión: reporte guardado y programado para sincronizar."
                    } else {
                        "Reporte publicado correctamente."
                    }
                    Toast.makeText(context, mensaje, Toast.LENGTH_LONG).show()
                    onVolver()
                }
                NuevoReporteEfecto.Salir -> onVolver()
            }
        }
    }

    BackHandler(enabled = !estado.enviando) {
        viewModel.onEvento(NuevoReporteUiEvent.PasoAnterior)
    }

    NuevoReporteScreen(
        estado = estado,
        onEvento = viewModel::onEvento,
        onTomarFoto = {
            val tienePermiso = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            if (tienePermiso) {
                abrirCamara()
            } else {
                lanzadorPermisoCamara.launch(Manifest.permission.CAMERA)
            }
        },
        onElegirGaleria = {
            lanzadorGaleria.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onSolicitarGps = {
            val tieneUbicacion = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

            if (tieneUbicacion) {
                viewModel.onEvento(NuevoReporteUiEvent.DetectarUbicacion)
            } else {
                lanzadorPermisoUbicacion.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NuevoReporteScreen(
    estado: NuevoReporteUiState,
    onEvento: (NuevoReporteUiEvent) -> Unit,
    onTomarFoto: () -> Unit,
    onElegirGaleria: () -> Unit,
    onSolicitarGps: () -> Unit
) {
    val subtituloPaso = when (estado.paso) {
        1 -> "Paso 1 de 3 · Evidencia y categoría"
        2 -> "Paso 2 de 3 · Detalles del reporte"
        else -> "Paso 3 de 3 · Confirmar y publicar"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = "Nuevo reporte",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { onEvento(NuevoReporteUiEvent.PasoAnterior) },
                        enabled = !estado.enviando
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    if (estado.mensajeError != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = estado.mensajeError,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (estado.paso < 3) {
                                onEvento(NuevoReporteUiEvent.SiguientePaso)
                            } else {
                                onEvento(NuevoReporteUiEvent.Publicar)
                            }
                        },
                        enabled = !estado.enviando && !estado.comprimiendoFoto,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = CircleShape
                    ) {
                        if (estado.enviando) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(
                                text = if (estado.paso < 3) "Continuar" else "Publicar reporte",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Barra de progreso de 3 segmentos
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (indice in 1..3) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(
                                    if (indice <= estado.paso) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                        )
                    }
                }
                Text(
                    text = subtituloPaso,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            when (estado.paso) {
                1 -> PasoEvidenciaYCategoria(
                    estado = estado,
                    onEvento = onEvento,
                    onTomarFoto = onTomarFoto,
                    onElegirGaleria = onElegirGaleria,
                    onSolicitarGps = onSolicitarGps
                )
                2 -> PasoDetalles(
                    estado = estado,
                    onEvento = onEvento
                )
                else -> PasoConfirmacion(estado = estado)
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PasoEvidenciaYCategoria(
    estado: NuevoReporteUiState,
    onEvento: (NuevoReporteUiEvent) -> Unit,
    onTomarFoto: () -> Unit,
    onElegirGaleria: () -> Unit,
    onSolicitarGps: () -> Unit
) {
    // Caja de evidencia fotografica
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        if (estado.comprimiendoFoto) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Optimizando fotografía (WebP)...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (estado.rutaFotoComprimida != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
            ) {
                AsyncImage(
                    model = File(estado.rutaFotoComprimida),
                    contentDescription = "Evidencia seleccionada",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Surface(
                    onClick = { onEvento(NuevoReporteUiEvent.QuitarFoto) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Quitar foto",
                        modifier = Modifier
                            .padding(6.dp)
                            .size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 22.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(34.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Tomar foto o subir evidencia",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(onClick = onTomarFoto, shape = CircleShape) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cámara")
                    }
                    OutlinedButton(onClick = onElegirGaleria, shape = CircleShape) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Galería")
                    }
                }
            }
        }
    }

    // Pildora de ubicacion GPS
    Surface(
        onClick = onSolicitarGps,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = when {
                            estado.buscandoUbicacion -> "Detectando ubicación GPS..."
                            estado.ubicacionDetectadaGps -> "Ubicación actual detectada"
                            else -> "Ubicación base (toca para GPS)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = String.format(
                            "%.4f, %.4f",
                            estado.ubicacion.latitud,
                            estado.ubicacion.longitud
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (estado.buscandoUbicacion) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = "Actualizar ubicación",
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    // Grid 3x2 de categorias
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Selecciona una categoría",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        CategoriaIncidencia.entries.chunked(3).forEach { fila ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                fila.forEach { categoria ->
                    val seleccionada = categoria == estado.categoria
                    val ui = categoria.aUi()
                    Surface(
                        onClick = { onEvento(NuevoReporteUiEvent.SeleccionarCategoria(categoria)) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = if (seleccionada) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (seleccionada) 1.5.dp else 1.dp,
                            color = if (seleccionada) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                            }
                        )
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (seleccionada) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(16.dp)
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = ui.icono,
                                    contentDescription = stringResource(ui.etiquetaRes),
                                    modifier = Modifier.size(22.dp),
                                    tint = if (seleccionada) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Text(
                                    text = ui.etiquetaCorta,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (seleccionada) FontWeight.SemiBold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PasoDetalles(
    estado: NuevoReporteUiState,
    onEvento: (NuevoReporteUiEvent) -> Unit
) {
    val formaCampo = RoundedCornerShape(16.dp)
    val coloresCampo = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    )

    OutlinedTextField(
        value = estado.titulo,
        onValueChange = { onEvento(NuevoReporteUiEvent.CambiarTitulo(it)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = formaCampo,
        colors = coloresCampo,
        label = { Text("Título del problema") },
        placeholder = { Text("Ej. Bache profundo frente al mercado") },
        supportingText = {
            Text("${estado.titulo.trim().length}/${ReglasDominio.TITULO_MAXIMO} (mínimo ${ReglasDominio.TITULO_MINIMO})")
        }
    )

    OutlinedTextField(
        value = estado.descripcion,
        onValueChange = { onEvento(NuevoReporteUiEvent.CambiarDescripcion(it)) },
        modifier = Modifier.fillMaxWidth(),
        minLines = 4,
        maxLines = 6,
        shape = formaCampo,
        colors = coloresCampo,
        label = { Text("Descripción") },
        placeholder = { Text("Describe qué ocurre y por qué representa un problema para la zona") },
        supportingText = {
            Text("${estado.descripcion.trim().length}/${ReglasDominio.DESCRIPCION_MAXIMA} (mínimo ${ReglasDominio.DESCRIPCION_MINIMA})")
        }
    )

    OutlinedTextField(
        value = estado.referenciaDireccion,
        onValueChange = { onEvento(NuevoReporteUiEvent.CambiarReferencia(it)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = formaCampo,
        colors = coloresCampo,
        label = { Text("Referencia de dirección (opcional)") },
        placeholder = { Text("Ej. Av. Juárez 402, esquina Reforma") }
    )
}

@Composable
private fun PasoConfirmacion(estado: NuevoReporteUiState) {
    val categoriaUi = estado.categoria.aUi()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (estado.rutaFotoComprimida != null) {
                AsyncImage(
                    model = File(estado.rutaFotoComprimida),
                    contentDescription = "Evidencia del reporte",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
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
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = stringResource(categoriaUi.etiquetaRes),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Text(
                text = estado.titulo.trim(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = estado.descripcion.trim(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (estado.referenciaDireccion.isNotBlank()) {
                Text(
                    text = "Referencia: ${estado.referenciaDireccion.trim()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = String.format(
                    "Coordenadas: %.5f, %.5f",
                    estado.ubicacion.latitud,
                    estado.ubicacion.longitud
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
