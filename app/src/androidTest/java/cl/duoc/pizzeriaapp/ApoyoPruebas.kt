package cl.duoc.pizzeriaapp

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.rule.GrantPermissionRule
import org.junit.rules.RuleChain
import org.junit.rules.TestRule

// Apoyo común de las pruebas instrumentadas (DRY): esperas y permisos

// Las operaciones del módulo :data tienen demoras simuladas (hasta 1,5 s)
const val ESPERA_MS = 10_000L

// substring = true: basta con que el texto esté contenido (mensajes con avisos agregados al final)
fun ComposeTestRule.esperarTexto(texto: String, substring: Boolean = false) =
    waitUntil(ESPERA_MS) { onAllNodesWithText(texto, substring = substring).fetchSemanticsNodes().isNotEmpty() }

fun ComposeTestRule.esperarNodo(matcher: SemanticsMatcher) =
    waitUntil(ESPERA_MS) { onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }

// Mientras un ViewModel carga, los botones de acción quedan deshabilitados
fun ComposeTestRule.esperarHabilitado(texto: String) = esperarNodo(hasText(texto) and isEnabled())

// MainActivity pide POST_NOTIFICATIONS (Android 13+): se concede antes para que el diálogo no tape la app
fun permisoNotificaciones(): TestRule =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)
    } else {
        RuleChain.emptyRuleChain()
    }
