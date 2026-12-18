package cl.duoc.pizzeriaapp

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.duoc.pizzeriaapp.model.Rol
import cl.duoc.pizzeriaapp.model.Sesion
import cl.duoc.pizzeriaapp.ui.screens.tagPedidoCliente
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Portal del cliente con la sesión de Ana Soto (cliente #2, dueña del pedido precargado #1002)
@RunWith(AndroidJUnit4::class)
class PortalClienteUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val container
        get() = ApplicationProvider.getApplicationContext<PizzeriaApplication>().container

    @Before
    fun sesionDeCliente() = container.almacenSesion.guardar(
        Sesion(idUsuario = 4L, nombre = "Ana Soto", correo = "ana.soto@mail.cl", rol = Rol.CLIENTE, idCliente = 2)
    )

    // Las demás pruebas necesitan la sesión del personal
    @After
    fun restaurarSesion() = container.almacenSesion.guardar(SESION_PRUEBA)

    @Test
    fun elClienteVeSusPedidos() {
        ActivityScenario.launch(ClienteActivity::class.java).use {
            composeRule.esperarTexto("Hola, Ana Soto")
            composeRule.esperarNodo(hasTestTag(tagPedidoCliente(1002L)))
            // El pedido #1001 es de Juan: no aparece en el portal de Ana
            composeRule.onNode(hasTestTag(tagPedidoCliente(1001L))).assertDoesNotExist()
        }
    }

    @Test
    fun unClienteNoEntraALasPantallasDelPersonal() {
        // Al intentar abrir Pedidos se redirige al portal
        ActivityScenario.launch(PedidosActivity::class.java).use {
            composeRule.esperarTexto("Hola, Ana Soto")
        }
    }
}
