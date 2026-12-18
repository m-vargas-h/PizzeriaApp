package cl.duoc.pizzeriaapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.duoc.pizzeriaapp.data.crearMenu
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.ui.components.formularios.FormularioPedido
import cl.duoc.pizzeriaapp.ui.theme.PizzeriaAppTheme
import cl.duoc.pizzeriaapp.ui.viewmodel.ValidacionPedido
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Retroalimentación semana 7: FormularioPedido guarda el id del cliente y el nombre del producto (no su posición)
// Se prueba el componente solo, con listas que cambian mientras el formulario está abierto
@RunWith(AndroidJUnit4::class)
class FormularioPedidoTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val juan = Cliente("Juan Pérez", "+56 9 87654321", "juan@mail.com", "Av. Central 123", id = 1)
    private val sofia = Cliente("Sofía Díaz", "+56 9 11111111", "sofia@mail.cl", "Pasaje 7 #89", id = 4)
    private val camila = Cliente("Camila Torres", "+56 9 22222222", "camila@mail.cl", "Los Pinos 12", id = 5)
    private val catalogo = crearMenu()

    // Validación mínima para la prueba (la validación real vive en RegistroViewModel)
    private fun validar(cliente: Cliente?, producto: Producto?, cantidadTexto: String) = ValidacionPedido(
        cantidad = cantidadTexto.toIntOrNull(),
        errorCantidad = null,
        faltaSeleccion = cliente == null || producto == null
    )

    @Test
    fun laSeleccionSeConservaAunqueCambieElOrdenDeLasListas() {
        var clientes by mutableStateOf(listOf(juan, sofia))
        var productos by mutableStateOf(catalogo)
        composeRule.setContent {
            PizzeriaAppTheme {
                FormularioPedido(
                    clientes = clientes,
                    productos = productos,
                    validar = ::validar,
                    onCrear = { _, _, _, _ -> },
                    onCerrar = {}
                )
            }
        }

        // Sofía (posición 1) y Pepperoni (posición 0)
        composeRule.onAllNodesWithText("Seleccionar").onFirst().performClick()
        composeRule.onNodeWithText("Sofía Díaz").performClick()
        composeRule.onNodeWithText("Seleccionar").performClick()
        composeRule.onAllNodesWithText("Pepperoni -", substring = true).onFirst().performClick()

        // Llega un cliente nuevo al inicio y las listas cambian de orden:
        // con índices, la posición 1 sería Juan y la posición 0 otro producto
        composeRule.runOnIdle {
            clientes = listOf(camila, juan, sofia)
            productos = catalogo.reversed()
        }

        composeRule.onNodeWithText("Sofía Díaz").assertIsDisplayed()
        composeRule.onNodeWithText("Juan Pérez").assertDoesNotExist()
        composeRule.onAllNodesWithText("Pepperoni -", substring = true).onFirst().assertIsDisplayed()
    }
}
