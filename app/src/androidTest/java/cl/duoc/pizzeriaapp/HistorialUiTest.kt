package cl.duoc.pizzeriaapp

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.duoc.pizzeriaapp.ui.screens.TAG_LISTA_PEDIDOS
import cl.duoc.pizzeriaapp.ui.screens.tagPedido
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Registro de actividades en la interfaz: línea de tiempo del pedido, historial del cliente y actividad reciente
@RunWith(AndroidJUnit4::class)
class HistorialUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun verHistorialDeUnPedidoMuestraSuLineaDeTiempo() {
        ActivityScenario.launch(PedidosActivity::class.java).use {
            val tarjeta = hasAnyAncestor(hasTestTag(tagPedido(1001L)))
            composeRule.esperarNodo(hasTestTag(TAG_LISTA_PEDIDOS))
            composeRule.onNodeWithTag(TAG_LISTA_PEDIDOS).performScrollToNode(hasTestTag(tagPedido(1001L)))

            composeRule.onNode(hasText("Ver historial", substring = true) and tarjeta).performClick()

            composeRule.esperarNodo(hasText("Pedido #1001 creado", substring = true) and tarjeta)
            composeRule.onNode(hasText("Ocultar historial") and tarjeta).assertExists()
        }
    }

    @Test
    fun elHistorialDelClienteMuestraSusPedidos() {
        ActivityScenario.launch(ClientesActivity::class.java).use {
            composeRule.esperarTexto("Buscar usuarios")
            composeRule.onNodeWithText("Buscar usuarios").performTextInput("Juan Pérez")
            composeRule.esperarTexto("Cliente: Juan Pérez", substring = true)

            composeRule.onNodeWithContentDescription("Historial de Juan Pérez").performClick()

            composeRule.esperarTexto("Historial de Juan Pérez")
            composeRule.esperarTexto("Pedido #1001 creado", substring = true)
        }
    }

    @Test
    fun inicioMuestraLaActividadReciente() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.esperarTexto("Clientes registrados")
            // "Actividad reciente" es el último elemento de Inicio: la LazyColumn lo dibuja recién al desplazarse
            composeRule.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText("Actividad reciente"))
            composeRule.esperarTexto("Actividad reciente")
        }
    }
}
