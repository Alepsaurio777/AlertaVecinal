package edu.itvo.alertavecinal.presentation.mapper

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import edu.itvo.alertavecinal.R
import edu.itvo.alertavecinal.domain.model.EstadoIncidencia
import edu.itvo.alertavecinal.presentation.theme.EstadoPendienteFondo
import edu.itvo.alertavecinal.presentation.theme.EstadoPendienteIndicador
import edu.itvo.alertavecinal.presentation.theme.EstadoPendienteTexto
import edu.itvo.alertavecinal.presentation.theme.EstadoResueltoFondo
import edu.itvo.alertavecinal.presentation.theme.EstadoResueltoIndicador
import edu.itvo.alertavecinal.presentation.theme.EstadoResueltoTexto
import edu.itvo.alertavecinal.presentation.theme.EstadoRevisionFondo
import edu.itvo.alertavecinal.presentation.theme.EstadoRevisionIndicador
import edu.itvo.alertavecinal.presentation.theme.EstadoRevisionTexto

data class EstadoUi(
    @param:StringRes val etiquetaRes: Int,
    val colorIndicador: Color,
    val colorFondo: Color,
    val colorTexto: Color
)

fun EstadoIncidencia.aUi(): EstadoUi = when (this) {
    EstadoIncidencia.PENDIENTE -> EstadoUi(
        etiquetaRes = R.string.estado_pendiente,
        colorIndicador = EstadoPendienteIndicador,
        colorFondo = EstadoPendienteFondo,
        colorTexto = EstadoPendienteTexto
    )
    EstadoIncidencia.EN_REVISION -> EstadoUi(
        etiquetaRes = R.string.estado_en_revision,
        colorIndicador = EstadoRevisionIndicador,
        colorFondo = EstadoRevisionFondo,
        colorTexto = EstadoRevisionTexto
    )
    EstadoIncidencia.RESUELTO -> EstadoUi(
        etiquetaRes = R.string.estado_resuelto,
        colorIndicador = EstadoResueltoIndicador,
        colorFondo = EstadoResueltoFondo,
        colorTexto = EstadoResueltoTexto
    )
}
