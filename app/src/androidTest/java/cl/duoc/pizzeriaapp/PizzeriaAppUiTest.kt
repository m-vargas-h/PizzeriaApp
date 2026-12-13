package cl.duoc.pizzeriaapp

import android.app.Activity
import android.app.Instrumentation
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.anyIntent
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.RunWith

// Pantalla principal (MainActivity) en el AVD: resumen de MainViewModel y navegación con intents explícitos
// Se ejecuta con clic derecho -> Run 'PizzeriaAppUiTest' (requiere un emulador encendido)
@RunWith(AndroidJUnit4::class)
class PizzeriaAppUiTest {

    @get:Rule(order = 0)
    val permisos: TestRule = permisoNotificaciones()

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    // Espresso-Intents registra cada intent; las Activities de destino no se abren (respuesta simulada)
    @Before
    fun iniciarIntents() {
        Intents.init()
        intending(anyIntent()).respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, null))
    }

    @After
    fun liberarIntents() = Intents.release()

    // "Clientes registrados" solo existe en la tarjeta de resumen de Inicio
    private fun esperarInicio() = composeRule.esperarTexto("Clientes registrados")

    @Test
    fun inicioMuestraLogotipoYResumenEntregadoPorMainViewModel() {
        esperarInicio()
        composeRule.onNodeWithContentDescription("Logotipo de la pizzería").assertIsDisplayed()
        composeRule.onNodeWithText("Clientes registrados").assertIsDisplayed()
        composeRule.onNodeWithText("Pedidos realizados").assertIsDisplayed()
    }

    @Test
    fun botonesDeInicioAbrenCadaActivityConIntentExplicito() {
        esperarInicio()

        composeRule.onNodeWithText("Pedidos").performScrollTo().performClick()
        intended(hasComponent(PedidosActivity::class.java.name))

        composeRule.onNodeWithText("Repartidores").performScrollTo().performClick()
        intended(hasComponent(RepartidoresActivity::class.java.name))
    }

    @Test
    fun menuDesplegableAbreClientesConIntentExplicito() {
        esperarInicio()
        composeRule.onNodeWithContentDescription("Abrir menú").performClick()

        // La confirmación de pedido no aparece en el menú (solo se abre desde un enlace)
        composeRule.onNodeWithText("Detalle de un pedido").assertDoesNotExist()

        // Descripción de la opción del menú (el botón de Inicio también dice "Clientes")
        composeRule.onNodeWithText("Gestión de clientes").performClick()
        intended(hasComponent(ClientesActivity::class.java.name))
    }
}
