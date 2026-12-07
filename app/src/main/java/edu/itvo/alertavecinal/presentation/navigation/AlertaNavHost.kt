package edu.itvo.alertavecinal.presentation.navigation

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import edu.itvo.alertavecinal.R
import edu.itvo.alertavecinal.domain.model.CategoriaIncidencia
import edu.itvo.alertavecinal.domain.model.EstadoIncidencia
import edu.itvo.alertavecinal.domain.model.ModoTema
import edu.itvo.alertavecinal.presentation.components.SelectorSegmentado
import edu.itvo.alertavecinal.presentation.login.LoginRoute
import edu.itvo.alertavecinal.presentation.mapper.aUi

@Composable
fun AlertaNavHost(
    modoTemaActual: ModoTema,
    correoUsuario: String?,
    onCambiarTema: (ModoTema) -> Unit,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Ruta.Exploracion
    ) {
        composable<Ruta.Exploracion> {
            PantallaPrototipoBase(
                modoTemaActual = modoTemaActual,
                correoUsuario = correoUsuario,
                onCambiarTema = onCambiarTema,
                onIrALogin = { navController.navigate(Ruta.Login) },
                onIrANuevoReporte = { navController.navigate(Ruta.NuevoReporte) },
                onIrADetalleDemo = { navController.navigate(Ruta.Detalle("demo-1")) },
                onIrAAjustes = { navController.navigate(Ruta.Ajustes) }
            )
        }

        composable<Ruta.Login> {
            LoginRoute(
                onAccesoExitoso = { navController.popBackStack() },
                onContinuarSinCuenta = { navController.popBackStack() }
            )
        }

        composable<Ruta.NuevoReporte> {
            PantallaEnConstruccion(
                titulo = "Nuevo reporte",
                subtitulo = "Formulario en 3 pasos con foto y GPS (Subfase 5.4)",
                onVolver = { navController.popBackStack() }
            )
        }

        composable<Ruta.Detalle> { entrada ->
            val ruta = entrada.toRoute<Ruta.Detalle>()
            PantallaEnConstruccion(
                titulo = "Detalle de incidencia",
                subtitulo = "Ruta tipada recibida: id = ${ruta.incidenciaId} (Subfase 5.5)",
                onVolver = { navController.popBackStack() }
            )
        }

        composable<Ruta.Ajustes> {
            PantallaEnConstruccion(
                titulo = "Ajustes",
                subtitulo = "Cuenta, radio de cobertura y apariencia (Subfase 5.6)",
                onVolver = { navController.popBackStack() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PantallaPrototipoBase(
    modoTemaActual: ModoTema,
    correoUsuario: String?,
    onCambiarTema: (ModoTema) -> Unit,
    onIrALogin: () -> Unit,
    onIrANuevoReporte: () -> Unit,
    onIrADetalleDemo: () -> Unit,
    onIrAAjustes: () -> Unit
) {
    val bordeTarjeta = BorderStroke(
        width = 1.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (correoUsuario != null) {
                                "Sesión: $correoUsuario"
                            } else {
                                "Modo invitado · lectura pública"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Tarjeta 1: Apariencia (selector segmentado tipo pildora conectado a DataStore)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = bordeTarjeta,
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Apariencia",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    SelectorSegmentado(
                        opciones = ModoTema.entries,
                        seleccionada = modoTemaActual,
                        etiqueta = { modo ->
                            when (modo) {
                                ModoTema.CLARO -> "Claro"
                                ModoTema.OSCURO -> "Oscuro"
                                ModoTema.SISTEMA -> "Sistema"
                            }
                        },
                        onSeleccionar = onCambiarTema
                    )
                }
            }

            // Tarjeta 2: Ciclo de vida de incidencias
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = bordeTarjeta,
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Estados de reporte",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EstadoIncidencia.entries.forEach { estado ->
                            val ui = estado.aUi()
                            Surface(
                                color = ui.colorFondo,
                                shape = CircleShape
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(ui.colorIndicador)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = stringResource(ui.etiquetaRes),
                                        color = ui.colorTexto,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium,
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

            // Tarjeta 3: Grid 3x2 de categorias (mismo estilo de Filtros y Nuevo reporte)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = bordeTarjeta,
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Categorías urbanas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    CategoriaIncidencia.entries.chunked(3).forEach { fila ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            fila.forEach { categoria ->
                                val ui = categoria.aUi()
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    border = bordeTarjeta
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = ui.icono,
                                            contentDescription = stringResource(ui.etiquetaRes),
                                            modifier = Modifier.size(22.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = ui.etiquetaCorta,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Tarjeta 4: Rutas registradas en AlertaNavHost
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = bordeTarjeta,
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Pantallas conectadas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    FilaRuta(
                        titulo = "Iniciar sesión",
                        subtitulo = if (correoUsuario != null) "Conectado como $correoUsuario" else "Disponible · Supabase Auth",
                        onClick = onIrALogin
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    FilaRuta(titulo = "Nuevo reporte", subtitulo = "Subfase 5.4", onClick = onIrANuevoReporte)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    FilaRuta(titulo = "Detalle de incidencia", subtitulo = "Subfase 5.5 · demo-1", onClick = onIrADetalleDemo)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    FilaRuta(titulo = "Ajustes", subtitulo = "Subfase 5.6", onClick = onIrAAjustes)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun FilaRuta(
    titulo: String,
    subtitulo: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PantallaEnConstruccion(
    titulo: String,
    subtitulo: String,
    onVolver: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = { Text(titulo, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitulo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
