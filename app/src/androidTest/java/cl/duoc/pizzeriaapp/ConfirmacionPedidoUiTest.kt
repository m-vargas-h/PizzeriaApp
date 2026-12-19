package cl.duoc.pizzeriaapp

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// ConfirmacionPedidoActivity abierta como lo haría un enlace externo: ACTION_VIEW con la URI pizzeriaapp://pedido/{id}
@RunWith(AndroidJUnit4::class)
class ConfirmacionPedidoUiTest {

    // Regla sin Activity: cada prueba la abre con su propio intent
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun abrirEnlace(enlace: String): ActivityScenario<ConfirmacionPedidoActivity> {
        val contexto = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(enlace))
            .setClass(contexto, ConfirmacionPedidoActivity::class.java)
        return ActivityScenario.launch(intent)
    }

    @Test
    fun enlaceDeConfirmacionMuestraElPedido() {
        abrirEnlace("pizzeriaapp://pedido/1001").use {
            composeRule.esperarTexto("Pedido #1001")
            composeRule.onNodeWithText("Juan Pérez").assertIsDisplayed()
            // El botón queda bajo la sección Seguimiento: se desplaza la pantalla hasta él
            composeRule.onNodeWithText("Compartir pedido").performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun enlaceDeUnPedidoInexistenteLoInforma() {
        abrirEnlace("pizzeriaapp://pedido/9999").use {
            composeRule.esperarTexto("No se encontró el pedido #9999")
            composeRule.onNodeWithText("Ver todos los pedidos").assertIsDisplayed()
        }
    }
}
