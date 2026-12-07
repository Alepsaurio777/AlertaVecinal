package edu.itvo.alertavecinal.presentation.mapper

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector
import edu.itvo.alertavecinal.R
import edu.itvo.alertavecinal.domain.model.CategoriaIncidencia

data class CategoriaUi(
    @param:StringRes val etiquetaRes: Int,
    val etiquetaCorta: String,
    val icono: ImageVector
)

fun CategoriaIncidencia.aUi(): CategoriaUi = when (this) {
    CategoriaIncidencia.BACHE_VIALIDAD -> CategoriaUi(
        etiquetaRes = R.string.categoria_bache_vialidad,
        etiquetaCorta = "Baches",
        icono = Icons.Rounded.Construction
    )
    CategoriaIncidencia.BLOQUEO_VIAL -> CategoriaUi(
        etiquetaRes = R.string.categoria_bloqueo_vial,
        etiquetaCorta = "Bloqueo",
        icono = Icons.Rounded.Block
    )
    CategoriaIncidencia.ALUMBRADO -> CategoriaUi(
        etiquetaRes = R.string.categoria_alumbrado,
        etiquetaCorta = "Alumbrado",
        icono = Icons.Rounded.Lightbulb
    )
    CategoriaIncidencia.AGUA_DRENAJE -> CategoriaUi(
        etiquetaRes = R.string.categoria_agua_drenaje,
        etiquetaCorta = "Agua",
        icono = Icons.Rounded.WaterDrop
    )
    CategoriaIncidencia.BASURA_LIMPIEZA -> CategoriaUi(
        etiquetaRes = R.string.categoria_basura_limpieza,
        etiquetaCorta = "Basura",
        icono = Icons.Rounded.DeleteOutline
    )
    CategoriaIncidencia.RIESGO_URBANO -> CategoriaUi(
        etiquetaRes = R.string.categoria_riesgo_urbano,
        etiquetaCorta = "Riesgo",
        icono = Icons.Rounded.WarningAmber
    )
}
