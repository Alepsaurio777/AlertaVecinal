package edu.itvo.alertavecinal.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import edu.itvo.alertavecinal.presentation.ajustes.AjustesRoute
import edu.itvo.alertavecinal.presentation.detalle.DetalleRoute
import edu.itvo.alertavecinal.presentation.exploracion.ExploracionRoute
import edu.itvo.alertavecinal.presentation.login.LoginRoute
import edu.itvo.alertavecinal.presentation.nuevo.NuevoReporteRoute

@Composable
fun AlertaNavHost(
    correoUsuario: String?,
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
            NuevoReporteRoute(
                onVolver = { navController.popBackStack() }
            )
        }

        composable<Ruta.Detalle> {
            DetalleRoute(
                onVolver = { navController.popBackStack() },
                onIrALogin = { navController.navigate(Ruta.Login) }
            )
        }

        composable<Ruta.Ajustes> {
            AjustesRoute(
                onVolver = { navController.popBackStack() },
                onIrALogin = { navController.navigate(Ruta.Login) }
            )
        }
    }
}
