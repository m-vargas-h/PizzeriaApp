package cl.duoc.pizzeriaapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// ClientesActivity: formulario con validación en tiempo real y registro (Vista -> RegistroViewModel -> Model)
@RunWith(AndroidJUnit4::class)
class ClientesUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ClientesActivity>()

    private fun abrirFormulario() {
        composeRule.esperarHabilitado("Registrar cliente")
        composeRule.onNodeWithText("Registrar cliente").performClick()
    }

    @Test
    fun registrarClienteSeMuestraEnElListado() {
        abrirFormulario()
        composeRule.onNodeWithText("Nombre *").performTextInput("Camila Torres")
        closeSoftKeyboard()   // el teclado no debe tapar el botón del diálogo
        composeRule.onNodeWithText("Registrar").performClick()

        // RegistroViewModel publica el mensaje y la vista lo muestra en el Snackbar
        composeRule.esperarTexto("Cliente registrado: Camila Torres", substring = true)

        // El estado llega por StateFlow y el cliente queda al final del listado (fuera de la pantalla):
        // la búsqueda lo deja visible al inicio de la lista
        composeRule.onNodeWithText("Buscar usuarios").performTextInput("Camila Torres")
        composeRule.esperarTexto("Cliente: Camila Torres", substring = true)
    }

    @Test
    fun formularioClienteBloqueaRegistroConTelefonoInvalido() {
        abrirFormulario()
        composeRule.onNodeWithText("Nombre *").performTextInput("Pedro Soto")
        composeRule.onNodeWithText("Teléfono").performTextInput("123")
        closeSoftKeyboard()

        // RegistroViewModel.validarCliente marca el error en tiempo real y la vista deshabilita el botón
        composeRule.onNodeWithText("Formato: +56 9 12345678").assertIsDisplayed()
        composeRule.onNodeWithText("Registrar").assertIsNotEnabled()
    }
}
