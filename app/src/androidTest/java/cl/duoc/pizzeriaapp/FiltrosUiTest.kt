package cl.duoc.pizzeriaapp

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.duoc.pizzeriaapp.ui.screens.TAG_LISTA_PEDIDOS
import cl.duoc.pizzeriaapp.ui.screens.tagPedido
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Búsqueda y filtros de los listados con los datos precargados
// Pedidos: #1001 Juan, #1002 Ana (en camino), #1003 Pedro, #1004 Sofía (rechazado)
@RunWith(AndroidJUnit4::class)
class FiltrosUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun buscarPorClienteMuestraSoloSusPedidos() {
        ActivityScenario.launch(PedidosActivity::class.java).use {
            composeRule.esperarNodo(hasTestTag(TAG_LISTA_PEDIDOS))
            composeRule.onNodeWithText("Buscar pedidos").performTextInput("Ana Soto")

            composeRule.onNodeWithTag(TAG_LISTA_PEDIDOS).performScrollToNode(hasTestTag(tagPedido(1002L)))
            composeRule.onNodeWithTag(tagPedido(1001L)).assertDoesNotExist()
        }
    }

    @Test
    fun filtrarPorEstadoRechazadoMuestraSoloRechazados() {
        ActivityScenario.launch(PedidosActivity::class.java).use {
            composeRule.esperarNodo(hasTestTag(TAG_LISTA_PEDIDOS))
            // hasClickAction: el chip (el estado escrito en las tarjetas no es clickeable)
            composeRule.onNode(hasText("Rechazado") and hasClickAction()).performScrollTo().performClick()

            composeRule.onNodeWithTag(TAG_LISTA_PEDIDOS).performScrollToNode(hasTestTag(tagPedido(1004L)))
            composeRule.onNodeWithTag(tagPedido(1002L)).assertDoesNotExist()
        }
    }

    @Test
    fun unaBusquedaSinResultadosOfreceLimpiarFiltros() {
        ActivityScenario.launch(PedidosActivity::class.java).use {
            composeRule.esperarNodo(hasTestTag(TAG_LISTA_PEDIDOS))
            composeRule.onNodeWithText("Buscar pedidos").performTextInput("hawaiana")

            composeRule.esperarTexto("Ningún pedido coincide con la búsqueda")
            composeRule.onNodeWithTag(tagPedido(1001L)).assertDoesNotExist()

            // Hay dos botones (resumen del filtro y estado vacío): cualquiera vuelve a mostrar todo
            composeRule.onAllNodes(hasText("Limpiar filtros") and hasClickAction()).onFirst().performClick()
            composeRule.onNodeWithTag(TAG_LISTA_PEDIDOS).performScrollToNode(hasTestTag(tagPedido(1001L)))
        }
    }

    @Test
    fun buscarUsuariosFiltraClientesYRepartidores() {
        ActivityScenario.launch(ClientesActivity::class.java).use {
            composeRule.esperarTexto("Buscar usuarios")
            composeRule.onNodeWithText("Buscar usuarios").performTextInput("carlos")

            composeRule.esperarTexto("Repartidor: Carlos", substring = true)
            composeRule.onNodeWithText("Cliente: Juan Pérez", substring = true).assertDoesNotExist()
        }
    }

    @Test
    fun filtrarProductosPorCategoria() {
        ActivityScenario.launch(ProductosActivity::class.java).use {
            composeRule.esperarTexto("Pepperoni")
            composeRule.onNode(hasText("Bebida") and hasClickAction()).performScrollTo().performClick()

            composeRule.esperarTexto("Bebida 1.5L")
            composeRule.onNodeWithText("Pepperoni").assertDoesNotExist()
        }
    }
}
