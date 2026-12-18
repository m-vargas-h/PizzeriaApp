package cl.duoc.pizzeriaapp.ui.components.animaciones

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

private const val DURACION_FADE_IN = 400
private const val DURACION_FADE_OUT = 250

// Fade In / Fade Out reutilizable (DRY): el contenido aparece y desaparece suavemente
// y el espacio que ocupa se abre o cierra junto con la transición (sin saltos en el resto de la pantalla)
@Composable
fun FadeVisible(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(DURACION_FADE_IN)) + expandVertically(tween(DURACION_FADE_IN)),
        exit = fadeOut(tween(DURACION_FADE_OUT)) + shrinkVertically(tween(DURACION_FADE_OUT))
    ) {
        content()
    }
}
