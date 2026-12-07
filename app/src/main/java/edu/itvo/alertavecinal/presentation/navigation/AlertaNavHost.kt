package edu.itvo.alertavecinal.presentation.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import edu.itvo.alertavecinal.domain.model.ModoTema
import edu.itvo.alertavecinal.presentation.components.SelectorSegmentado
import edu.itvo.alertavecinal.presentation.exploracion.ExploracionRoute
import edu.itvo.alertavecinal.presentation.login.LoginRoute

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
            ExploracionRoute(
                onIrANuevoReporte = {
                    if (correoUsuario != null) {
                        navController.navigate(Ruta.NuevoReporte)
                    } else {
                        navController.navigate(Ruta.Login)
                    }
                },
                onIrADetalle = { incidenciaId ->
                    navController.navigate(Ruta.Detalle(incidenciaId))
                },
                onIrAAjustes = {
                    navController.navigate(Ruta.Ajustes)
                }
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
                subtitulo = "Reporte seleccionado: ${ruta.incidenciaId} (Subfase 5.5)",
                onVolver = { navController.popBackStack() }
            )
        }

        composable<Ruta.Ajustes> {
            PantallaAjustesTemporal(
                correoUsuario = correoUsuario,
                modoTemaActual = modoTemaActual,
                onCambiarTema = onCambiarTema,
                onIrALogin = { navController.navigate(Ruta.Login) },
                onVolver = { navController.popBackStack() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PantallaAjustesTemporal(
    correoUsuario: String?,
    modoTemaActual: ModoTema,
    onCambiarTema: (ModoTema) -> Unit,
    onIrALogin: () -> Unit,
    onVolver: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = { Text("Ajustes", fontWeight = FontWeight.SemiBold) },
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (correoUsuario != null) "Sesión: $correoUsuario" else "Modo invitado",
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
            if (correoUsuario == null) {
                Button(
                    onClick = onIrALogin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = CircleShape
                ) {
                    Text("Iniciar sesión / Crear cuenta")
                }
            }
            Text(
                text = "La pantalla completa de Ajustes se conectará en Subfase 5.6.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
