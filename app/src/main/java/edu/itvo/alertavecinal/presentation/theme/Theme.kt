package edu.itvo.alertavecinal.presentation.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import edu.itvo.alertavecinal.domain.model.ModoTema

private val EsquemaClaro = lightColorScheme(
    primary = AzulMarino,
    onPrimary = Color.White,
    primaryContainer = AzulMarinoContenedor,
    onPrimaryContainer = AzulMarinoOscuro,
    secondary = AzulAcero,
    onSecondary = Color.White,
    background = FondoClaro,
    onBackground = TextoPrincipalClaro,
    surface = SuperficieClara,
    onSurface = TextoPrincipalClaro,
    surfaceVariant = SuperficieVarianteClara,
    onSurfaceVariant = TextoSecundarioClaro,
    outline = BordeClaro,
    error = EstadoPendienteIndicador,
    onError = Color.White
)

private val EsquemaOscuro = darkColorScheme(
    primary = AzulAcentoClaro,
    onPrimary = AzulMarinoOscuro,
    primaryContainer = AzulMarino,
    onPrimaryContainer = Color.White,
    secondary = AzulMarinoContenedor,
    onSecondary = AzulMarinoOscuro,
    background = FondoOscuro,
    onBackground = TextoPrincipalOscuro,
    surface = SuperficieOscura,
    onSurface = TextoPrincipalOscuro,
    surfaceVariant = SuperficieVarianteOscura,
    onSurfaceVariant = TextoSecundarioOscuro,
    outline = BordeOscuro,
    error = Color(0xFFFF8A8A),
    onError = Color(0xFF5A0E0E)
)

@Composable
fun AlertaVecinalTheme(
    modoTema: ModoTema = ModoTema.SISTEMA,
    content: @Composable () -> Unit
) {
    val usarOscuro = when (modoTema) {
        ModoTema.CLARO -> false
        ModoTema.OSCURO -> true
        ModoTema.SISTEMA -> isSystemInDarkTheme()
    }

    val vista = LocalView.current
    if (!vista.isInEditMode) {
        SideEffect {
            val ventana = (vista.context as? Activity)?.window ?: return@SideEffect
            val controlador = WindowCompat.getInsetsController(ventana, vista)
            controlador.isAppearanceLightStatusBars = !usarOscuro
            controlador.isAppearanceLightNavigationBars = !usarOscuro
        }
    }

    MaterialTheme(
        colorScheme = if (usarOscuro) EsquemaOscuro else EsquemaClaro,
        content = content
    )
}
