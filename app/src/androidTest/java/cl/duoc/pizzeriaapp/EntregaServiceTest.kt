package cl.duoc.pizzeriaapp

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.duoc.pizzeriaapp.componentes.services.EntregaService
import cl.duoc.pizzeriaapp.model.EstadoPedido
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.RunWith

// Integración Service -> Repositorio: EntregaService entrega el pedido en camino y el cambio se ve en AppContainer
// Tarda unos 15 s (tiempo simulado del reparto)
@RunWith(AndroidJUnit4::class)
class EntregaServiceTest {

    @get:Rule(order = 0)
    val permisos: TestRule = permisoNotificaciones()

    // La app debe estar en primer plano para iniciar un servicio en primer plano (Android 12+)
    @get:Rule(order = 1)
    val actividad = ActivityScenarioRule(MainActivity::class.java)

    @Test
    fun entregaServiceEntregaElPedidoEnCamino() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<PizzeriaApplication>()
        val pedidos = app.container.pedidoRepository
        // #1002 (Ana Soto) parte En camino con María
        assertEquals(EstadoPedido.EN_CAMINO, pedidos.obtenerPedido(1002L)?.estado)

        EntregaService.iniciar(app, 1002L)

        withTimeout(25_000L) {
            while (pedidos.obtenerPedido(1002L)?.estado != EstadoPedido.ENTREGADO) delay(500L)
        }
    }
}
