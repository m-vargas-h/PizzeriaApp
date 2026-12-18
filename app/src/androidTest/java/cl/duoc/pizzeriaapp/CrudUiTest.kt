package cl.duoc.pizzeriaapp

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.Pedido
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// CRUD desde la interfaz: editar un cliente, impedir eliminar uno con pedidos en curso y editar la entrega
// Cada prueba crea su propio cliente y pedido (en preparación) para no depender de los datos precargados,
// que otras pruebas modifican
@RunWith(AndroidJUnit4::class)
class CrudUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private lateinit var cliente: Cliente
    private lateinit var pedido: Pedido

    @Before
    fun crearClienteConPedidoEnCurso() = runBlocking {
        val container = ApplicationProvider.getApplicationContext<PizzeriaApplication>().container
        cliente = container.clienteRepository.registrarCliente("Tomás Vera", "923456789", "tomas@mail.cl", "Los Pinos 12")
        val pepperoni = container.productoRepository.obtenerCatalogo().first { it.nombre == "Pepperoni" }
        pedido = container.pedidoRepository.crearPedido(cliente, pepperoni, 1, "")
    }

    @Test
    fun editarUnClienteActualizaSusPreferencias() {
        ActivityScenario.launch(ClientesActivity::class.java).use {
            buscarCliente()
            composeRule.onNodeWithContentDescription("Editar cliente Tomás Vera").performClick()

            composeRule.esperarTexto("Preferencias de compra")
            composeRule.onNodeWithText("Preferencias de compra").performTextReplacement("Sin cebolla")
            composeRule.onNodeWithText("Guardar").performClick()

            composeRule.esperarTexto("Cliente actualizado: Tomás Vera", substring = true)
            composeRule.esperarTexto("Preferencias: Sin cebolla")
        }
    }

    @Test
    fun unClienteConPedidosEnCursoNoSeElimina() {
        ActivityScenario.launch(ClientesActivity::class.java).use {
            buscarCliente()
            composeRule.onNodeWithContentDescription("Eliminar cliente Tomás Vera").performClick()

            composeRule.esperarTexto("¿Eliminar a Tomás Vera?")
            composeRule.onNodeWithText("Eliminar cliente").performClick()

            composeRule.esperarTexto("tiene pedidos en curso", substring = true)
            composeRule.onNodeWithText("Cliente: Tomás Vera", substring = true).assertExists()
        }
    }

    @Test
    fun editarLaEntregaDeUnPedidoMuestraLaHoraNueva() {
        ActivityScenario.launch(PedidosActivity::class.java).use {
            composeRule.esperarTexto("Buscar pedidos")
            composeRule.onNodeWithText("Buscar pedidos").performTextInput("#${pedido.idPedido}")
            composeRule.esperarHabilitado("Nuevo pedido")
            composeRule.onNodeWithContentDescription("Editar pedido #${pedido.idPedido}").performClick()

            composeRule.esperarTexto("Hora de entrega (opcional)")
            composeRule.onNodeWithText("Hora de entrega (opcional)").performTextInput("21:15")
            composeRule.onNodeWithText("Guardar").performClick()

            composeRule.esperarTexto("entrega actualizada", substring = true)
            composeRule.esperarTexto("a las 21:15", substring = true)
        }
    }

    // La búsqueda deja al cliente al inicio de la lista (visible sin desplazarse)
    private fun buscarCliente() {
        composeRule.esperarHabilitado("Registrar cliente")
        composeRule.onNodeWithText("Buscar usuarios").performTextInput("Tomás Vera")
        composeRule.esperarTexto("Cliente: Tomás Vera", substring = true)
    }
}
