package edu.itvo.alertavecinal.presentation.navigation

import kotlinx.serialization.Serializable

/**
 * Destinos tipados de navegacion de AlertaVecinal.
 */
sealed interface Ruta {
    @Serializable
    data object Exploracion : Ruta

    @Serializable
    data object Login : Ruta

    @Serializable
    data object NuevoReporte : Ruta

    @Serializable
    data class Detalle(val incidenciaId: String) : Ruta

    @Serializable
    data object Ajustes : Ruta
}
