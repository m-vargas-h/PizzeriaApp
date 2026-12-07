package cl.duoc.pizzeriaapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Prueba de integración en el AVD: Vista (Compose) -> ViewModel -> Model, con la app completa
// Se ejecuta con clic derecho -> Run 'PizzeriaAppUiTest' (requiere un emulador encendido)
@RunWith(AndroidJUnit4::class)
class PizzeriaAppUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    // Espera a que aparezca un texto (las operaciones tienen demoras simuladas)
    private fun esperarTexto(texto: String) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun navegarA(pantalla: String) {
        composeRule.onNodeWithContentDescription("Abrir menú").performClick()
        composeRule.onNodeWithText(pantalla).performClick()
    }

    @Test
    fun inicioMuestraElResumenEntregadoPorMainViewModel() {
        esperarTexto("Resumen de la jornada")
        composeRule.onNodeWithText("Clientes registrados").assertIsDisplayed()
        composeRule.onNodeWithText("Pedidos realizados").assertIsDisplayed()
    }

    @Test
    fun productosMuestraElCatalogoEntregadoPorConsultaViewModel() {
        esperarTexto("Resumen de la jornada")
        navegarA("Productos")
        esperarTexto("Pepperoni")
        composeRule.onNodeWithText("Pepperoni").assertIsDisplayed()
    }

    @Test
    fun registrarClienteSeReflejaEnElResumenDeInicio() {
        esperarTexto("Resumen de la jornada")
        navegarA("Clientes")

        esperarTexto("Registrar cliente")
        composeRule.onNodeWithText("Registrar cliente").performClick()
        composeRule.onNodeWithText("Nombre *").performTextInput("Camila Torres")
        composeRule.onNodeWithText("Registrar").performClick()

        // RegistroViewModel publica el mensaje y la vista lo muestra en el Snackbar
        esperarTexto("Cliente registrado: Camila Torres")

        // MainViewModel ya tiene el estado actualizado: Camila es el último cliente
        navegarA("Inicio")
        esperarTexto("Camila Torres")
        composeRule.onNodeWithText("Camila Torres").assertIsDisplayed()
    }
}
