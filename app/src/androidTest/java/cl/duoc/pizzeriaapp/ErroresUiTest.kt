package cl.duoc.pizzeriaapp

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.duoc.pizzeriaapp.componentes.intents.CompartirPedido
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Manejo de errores visible para el usuario: enlaces inválidos y guía en formularios
@RunWith(AndroidJUnit4::class)
class ErroresUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun unEnlaceConIdInvalidoNoCorrespondeAUnPedido() {
        assertNull(CompartirPedido.idDesdeEnlace(Uri.parse("pizzeriaapp://pedido/abc")))
        assertNull(CompartirPedido.idDesdeEnlace(Uri.parse("pizzeriaapp://pedido/-5")))
        assertNull(CompartirPedido.idDesdeEnlace(Uri.parse("https://pizzeria.cl/pedido/1001")))
        assertEquals(1001L, CompartirPedido.idDesdeEnlace(Uri.parse("pizzeriaapp://pedido/1001")))
    }

    @Test
    fun abrirUnEnlaceInvalidoMuestraElMensajeYNoSeCierra() {
        val contexto = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("pizzeriaapp://pedido/abc"))
            .setClass(contexto, ConfirmacionPedidoActivity::class.java)
        ActivityScenario.launch<ConfirmacionPedidoActivity>(intent).use {
            composeRule.esperarTexto("El enlace no corresponde a un pedido")
            composeRule.onNodeWithText("Ver todos los pedidos").assertIsDisplayed()
        }
    }

    @Test
    fun elFormularioDeClienteExplicaPorQueNoSePuedeRegistrar() {
        ActivityScenario.launch(ClientesActivity::class.java).use {
            composeRule.esperarHabilitado("Registrar cliente")
            composeRule.onNodeWithText("Registrar cliente").performClick()
            composeRule.esperarTexto("Nombre *")

            // Sin nombre y con un correo mal escrito: se indican ambos errores y el botón queda deshabilitado
            composeRule.onNodeWithText("Correo").performTextInput("camila@")
            composeRule.onNodeWithText("Obligatorio").assertIsDisplayed()
            composeRule.onNodeWithText("Formato: nombre@dominio.cl").assertIsDisplayed()
            composeRule.onNodeWithText("Registrar").assertIsNotEnabled()
        }
    }
}
