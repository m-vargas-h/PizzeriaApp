package cl.duoc.pizzeriaapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso.closeSoftKeyboard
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
    // substring = true: basta con que el texto esté contenido (mensajes con avisos agregados al final)
    private fun esperarTexto(texto: String, substring: Boolean = false) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(texto, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun esperarQueDesaparezca(texto: String) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(texto).fetchSemanticsNodes().isEmpty()
        }
    }

    // Espera a que un botón esté habilitado: mientras un ViewModel carga, los botones de registro se deshabilitan
    private fun esperarHabilitado(texto: String) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText(texto) and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    // "Clientes registrados" solo existe en la tarjeta de resumen de Inicio
    // ("Resumen de la jornada" también es la descripción de Inicio en el menú desplegable)
    private fun esperarInicio() = esperarTexto("Clientes registrados")

    private fun navegarA(pantalla: String) {
        composeRule.onNodeWithContentDescription("Abrir menú").performClick()
        composeRule.onNodeWithText(pantalla).performClick()
    }

    @Test
    fun inicioMuestraElResumenEntregadoPorMainViewModel() {
        esperarInicio()
        composeRule.onNodeWithText("Clientes registrados").assertIsDisplayed()
        composeRule.onNodeWithText("Pedidos realizados").assertIsDisplayed()
    }

    @Test
    fun productosMuestraElCatalogoEntregadoPorConsultaViewModel() {
        esperarInicio()
        navegarA("Productos")
        esperarTexto("Pepperoni")
        composeRule.onNodeWithText("Pepperoni").assertIsDisplayed()
    }

    @Test
    fun registrarClienteSeReflejaEnElResumenDeInicio() {
        esperarInicio()
        navegarA("Clientes")

        esperarHabilitado("Registrar cliente")
        composeRule.onNodeWithText("Registrar cliente").performClick()
        composeRule.onNodeWithText("Nombre *").performTextInput("Camila Torres")
        closeSoftKeyboard()   // el teclado no debe tapar el botón del diálogo
        composeRule.onNodeWithText("Registrar").performClick()

        // RegistroViewModel publica el mensaje y la vista lo muestra en el Snackbar
        // Sin teléfono ni correo, el mensaje agrega el aviso "(sin teléfono ni correo válido)"
        esperarTexto("Cliente registrado: Camila Torres", substring = true)

        // MainViewModel ya tiene el estado actualizado: Camila es el último cliente
        navegarA("Inicio")
        esperarTexto("Camila Torres")
        composeRule.onNodeWithText("Camila Torres").assertIsDisplayed()
    }

    // --- Retroalimentación semana 6: navegación, formularios y transiciones ---

    @Test
    fun navegarReemplazaLaPantallaConTransicionFade() {
        esperarInicio()
        navegarA("Productos")

        // Fade Out de Inicio (su tarjeta de resumen deja de existir) -> Fade In de Productos (catálogo)
        esperarQueDesaparezca("Clientes registrados")
        esperarTexto("Pepperoni")
        composeRule.onNodeWithText("Pepperoni").assertIsDisplayed()
    }

    @Test
    fun formularioClienteBloqueaRegistroConTelefonoInvalido() {
        esperarInicio()
        navegarA("Clientes")
        esperarHabilitado("Registrar cliente")
        composeRule.onNodeWithText("Registrar cliente").performClick()

        composeRule.onNodeWithText("Nombre *").performTextInput("Pedro Soto")
        composeRule.onNodeWithText("Teléfono").performTextInput("123")
        closeSoftKeyboard()

        // RegistroViewModel.validarCliente marca el error y la vista deshabilita el botón
        composeRule.onNodeWithText("Formato: +56 9 12345678").assertIsDisplayed()
        composeRule.onNodeWithText("Registrar").assertIsNotEnabled()
    }

    @Test
    fun formularioPedidoValidaLaCantidad() {
        abrirFormularioPedidoConSeleccion()

        composeRule.onNodeWithText("Cantidad").performTextClearance()
        composeRule.onNodeWithText("Cantidad").performTextInput("0")
        composeRule.onNodeWithText("Entre 1 y 100").assertIsDisplayed()
        composeRule.onNodeWithText("Crear pedido").assertIsNotEnabled()

        composeRule.onNodeWithText("Cantidad").performTextClearance()
        composeRule.onNodeWithText("Cantidad").performTextInput("2")
        composeRule.onNodeWithText("Crear pedido").assertIsEnabled()
    }

    @Test
    fun formularioPedidoConservaLaSeleccionAlRecrearLaActivity() {
        abrirFormularioPedidoConSeleccion()

        // recreate(): misma recreación que ocurre al rotar la pantalla (cambio de configuración)
        composeRule.activityRule.scenario.recreate()

        esperarTexto("Sofía Díaz")
        composeRule.onNodeWithText("Sofía Díaz").assertIsDisplayed()
        composeRule.onAllNodesWithText("Pepperoni -", substring = true).onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("Crear pedido").assertIsEnabled()
    }

    // Abre "Nuevo pedido" en Pedidos y elige cliente (Sofía Díaz) y producto (Pepperoni)
    private fun abrirFormularioPedidoConSeleccion() {
        esperarInicio()
        navegarA("Pedidos")
        // Al entrar a Pedidos se genera el resumen: el botón queda deshabilitado hasta que termina
        esperarHabilitado("Nuevo pedido")
        composeRule.onNodeWithText("Nuevo pedido").performClick()
        esperarTexto("Seleccionar")

        composeRule.onAllNodesWithText("Seleccionar").onFirst().performClick()
        composeRule.onNodeWithText("Sofía Díaz").performClick()
        composeRule.onNodeWithText("Seleccionar").performClick()
        composeRule.onAllNodesWithText("Pepperoni -", substring = true).onFirst().performClick()
    }
}
