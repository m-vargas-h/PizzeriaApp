package cl.duoc.pizzeriaapp

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.core.content.IntentCompat
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.duoc.pizzeriaapp.componentes.providers.PedidosContract
import cl.duoc.pizzeriaapp.ui.screens.TAG_LISTA_PEDIDOS
import cl.duoc.pizzeriaapp.ui.screens.tagPedido
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// PedidosActivity: formulario, acciones del listado (actualizar, cancelar) e intents implícitos (compartir, exportar)
// Pedidos precargados: #1001 Entregado, #1002 En camino, #1003 Listo (retiro en local), #1004 Rechazado
@RunWith(AndroidJUnit4::class)
class PedidosUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<PedidosActivity>()

    // El selector de apps (ACTION_CHOOSER) no se abre: Espresso-Intents lo registra y responde por él
    @Before
    fun iniciarIntents() {
        Intents.init()
        intending(hasAction(Intent.ACTION_CHOOSER)).respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, null))
    }

    @After
    fun liberarIntents() = Intents.release()

    // --- Formulario de pedido ---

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

        composeRule.esperarTexto("Sofía Díaz")
        composeRule.onNodeWithText("Sofía Díaz").assertIsDisplayed()
        composeRule.onAllNodesWithText("Pepperoni -", substring = true).onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("Crear pedido").assertIsEnabled()
    }

    // --- Acciones del listado ---

    @Test
    fun pedidoNuevoSeMarcaListoYSeCancelaConConfirmacion() {
        abrirFormularioPedidoConSeleccion()
        composeRule.onNodeWithText("Crear pedido").performClick()
        val id = idDelPedidoCreado()
        val tarjeta = hasAnyAncestor(hasTestTag(tagPedido(id)))
        irATarjeta(id)

        // En preparación -> Listo
        composeRule.esperarNodo(hasText("Marcar listo") and tarjeta and isEnabled())
        composeRule.onNode(hasText("Marcar listo") and tarjeta).performClick()
        composeRule.esperarNodo(hasText("Despachar") and tarjeta)

        // Cancelar pide confirmación en un diálogo
        composeRule.esperarNodo(hasText("Cancelar") and tarjeta and isEnabled())
        composeRule.onNode(hasText("Cancelar") and tarjeta).performClick()
        composeRule.onNodeWithText("¿Cancelar el pedido #$id?").assertIsDisplayed()
        composeRule.onNodeWithText("Cancelar pedido").performClick()

        // Estado final: Cancelado y sin botones de acción
        composeRule.esperarNodo(hasText("Cancelado") and tarjeta)
        composeRule.onNode(hasText("Cancelar") and tarjeta).assertDoesNotExist()
    }

    @Test
    fun despacharPedidoDeRetiroEnLocalLoDejaEntregado() {
        val tarjeta = hasAnyAncestor(hasTestTag(tagPedido(1003L)))
        irATarjeta(1003L)

        composeRule.esperarNodo(hasText("Despachar") and tarjeta and isEnabled())
        composeRule.onNode(hasText("Despachar") and tarjeta).performClick()

        composeRule.esperarNodo(hasText("Entregado") and tarjeta)
    }

    // --- Intents implícitos ---

    @Test
    fun compartirPedidoEnviaSusDatosYElEnlaceDeConfirmacion() {
        irATarjeta(1001L)
        composeRule.onNodeWithContentDescription("Compartir pedido #1001").performClick()

        val envio = intentEnviadoAlSelector()
        assertEquals(Intent.ACTION_SEND, envio.action)
        assertEquals("text/plain", envio.type)
        assertTrue(envio.getStringExtra(Intent.EXTRA_TEXT)!!.contains("pizzeriaapp://pedido/1001"))
        // El correo del cliente queda precargado como destinatario
        assertArrayEquals(arrayOf("juan@mail.com"), envio.getStringArrayExtra(Intent.EXTRA_EMAIL))
    }

    @Test
    fun exportarLeeElContentProviderYComparteElCsv() {
        composeRule.esperarNodo(hasTestTag(TAG_LISTA_PEDIDOS))
        composeRule.onNodeWithText("Exportar").performClick()

        val csv = intentEnviadoAlSelector().getStringExtra(Intent.EXTRA_TEXT)!!
        assertTrue(csv.startsWith(PedidosContract.COLUMNAS.joinToString(";")))
        assertTrue(csv.contains("1001;Juan Pérez"))
    }

    // --- Apoyo ---

    // Abre "Nuevo pedido" y elige cliente (Sofía Díaz) y producto (Pepperoni)
    private fun abrirFormularioPedidoConSeleccion() {
        composeRule.esperarHabilitado("Nuevo pedido")
        composeRule.onNodeWithText("Nuevo pedido").performClick()
        composeRule.esperarTexto("Seleccionar")

        composeRule.onAllNodesWithText("Seleccionar").onFirst().performClick()
        composeRule.onNodeWithText("Sofía Díaz").performClick()
        composeRule.onNodeWithText("Seleccionar").performClick()
        composeRule.onAllNodesWithText("Pepperoni -", substring = true).onFirst().performClick()
    }

    // El número del pedido nuevo se lee del Snackbar ("Pedido #1005 de Sofía Díaz: En preparación ...")
    private fun idDelPedidoCreado(): Long {
        val mensaje = hasText("de Sofía Díaz: En preparación", substring = true)
        composeRule.esperarNodo(mensaje)
        val texto = composeRule.onNode(mensaje).fetchSemanticsNode().config[SemanticsProperties.Text].joinToString()
        return Regex("#(\\d+)").find(texto)!!.groupValues[1].toLong()
    }

    // La LazyColumn solo dibuja las tarjetas visibles: se desplaza hasta la del pedido
    private fun irATarjeta(idPedido: Long) {
        composeRule.esperarNodo(hasTestTag(TAG_LISTA_PEDIDOS))
        composeRule.onNodeWithTag(TAG_LISTA_PEDIDOS).performScrollToNode(hasTestTag(tagPedido(idPedido)))
    }

    // Intent ACTION_SEND que la Activity entregó al selector de apps (Intent.createChooser)
    private fun intentEnviadoAlSelector(): Intent {
        composeRule.waitUntil(ESPERA_MS) { Intents.getIntents().any { it.action == Intent.ACTION_CHOOSER } }
        val selector = Intents.getIntents().last { it.action == Intent.ACTION_CHOOSER }
        return IntentCompat.getParcelableExtra(selector, Intent.EXTRA_INTENT, Intent::class.java)!!
    }
}
