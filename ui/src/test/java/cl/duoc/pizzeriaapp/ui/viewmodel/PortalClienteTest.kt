package cl.duoc.pizzeriaapp.ui.viewmodel

import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.data.crearMenu
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.EventoActividad
import cl.duoc.pizzeriaapp.model.ItemPedido
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.PeriodoPromocion
import cl.duoc.pizzeriaapp.model.RETIRO_EN_LOCAL
import cl.duoc.pizzeriaapp.model.TipoEvento
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

// Portal del cliente: solo sus pedidos, separados en curso / anteriores, con historial y promociones
@OptIn(ExperimentalCoroutinesApi::class)
class PortalClienteTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val pepperoni = crearMenu().first { it.nombre == "Pepperoni" }   // $8.990
    private val ana = Cliente("Ana Soto", "+56 9 12345678", "ana@mail.cl", "Los Aromos 456", id = 2)
    private val pedro = Cliente("Pedro Rojas", "+56 9 87651234", "pedro@correo.cl", RETIRO_EN_LOCAL, id = 3)
    private val fecha = LocalDate.of(2026, 10, 20)   // sin promoción: totales sin descuento

    private fun pedido(id: Long, cliente: Cliente, estado: EstadoPedido) =
        Pedido(id, cliente, listOf(ItemPedido(pepperoni, 1)), fecha = fecha).apply {
            cambiarEstado(EstadoPedido.EN_PREPARACION)
            if (estado != EstadoPedido.EN_PREPARACION) cambiarEstado(estado)
        }

    private val pedidos = listOf(
        pedido(1, ana, EstadoPedido.ENTREGADO),
        pedido(2, pedro, EstadoPedido.EN_PREPARACION),
        pedido(3, ana, EstadoPedido.EN_PREPARACION),
        pedido(4, ana, EstadoPedido.CANCELADO),
        pedido(5, ana, EstadoPedido.LISTO)
    )
    private val eventos = listOf(
        EventoActividad(1, LocalDateTime.of(2026, 10, 20, 12, 0), TipoEvento.PEDIDO_CREADO, "Pedido #3 creado", "Sistema", 3, 2)
    )
    private val estado = EstadoPizzeria(crearMenu(), pedidos, listOf(ana, pedro), emptyList(), eventos, version = 7)

    @Test
    fun `el portal muestra solo los pedidos del cliente separados por estado`() {
        val portal = armarPortalCliente(estado, idCliente = 2, hoy = fecha)

        assertEquals("Ana Soto", portal.cliente?.nombre)
        assertEquals(listOf(3L, 5L), portal.enCurso.map { it.idPedido })
        assertEquals(listOf(4L, 1L), portal.anteriores.map { it.idPedido })
        // #1, #3 y #5 suman; el cancelado (#4) no
        assertEquals(26970L, portal.totalComprado)
        assertEquals("Pedido #3 creado", portal.historial.getValue(3L).single().descripcion)
        assertEquals(7L, portal.version)
    }

    @Test
    fun `si el cliente ya no existe el portal lo indica`() {
        assertNull(armarPortalCliente(estado, idCliente = 99, hoy = fecha).cliente)
    }

    @Test
    fun `el portal muestra la promocion vigente y las proximas`() {
        val enDiciembre = armarPortalCliente(estado, 2, LocalDate.of(2026, 12, 18))
        assertEquals(PeriodoPromocion.NAVIDAD, enDiciembre.promocionVigente)

        val enOctubre = armarPortalCliente(estado, 2, fecha)
        assertNull(enOctubre.promocionVigente)
        assertEquals(PeriodoPromocion.NOVIEMBRE, enOctubre.proximasPromociones.first())
    }

    @Test
    fun `la barra de seguimiento avanza por etapa y considera el retiro en local`() {
        assertTrue(progresoPedido(pedido(10, ana, EstadoPedido.EN_PREPARACION)) < progresoPedido(pedido(11, ana, EstadoPedido.LISTO)))
        assertEquals(1f, progresoPedido(pedido(12, ana, EstadoPedido.ENTREGADO)))
        assertEquals("Listo para retirar", etapaPedido(pedido(13, pedro, EstadoPedido.LISTO)))
        assertEquals("Listo", etapaPedido(pedido(14, ana, EstadoPedido.LISTO)))
    }

    @Test
    fun `el ViewModel publica el portal cuando la jornada cambia`() = runTest(mainDispatcherRule.dispatcher) {
        val repositorio = FakeResumenRepository(datos = estado)
        val viewModel = PortalClienteViewModel(repositorio, idCliente = 2, hoy = { fecha })
        advanceUntilIdle()
        assertEquals(2, viewModel.portal.value?.enCurso?.size)

        // El #5 se entrega: el portal se actualiza sin que el cliente haga nada
        val conEntrega = pedidos.map { if (it.idPedido == 5L) pedido(5, ana, EstadoPedido.ENTREGADO) else it }
        repositorio.cambiarDatos(estado.copy(pedidos = conEntrega, version = 8))
        advanceUntilIdle()
        assertEquals(listOf(3L), viewModel.portal.value?.enCurso?.map { it.idPedido })
    }

    @Test
    fun `si la carga falla el portal ofrece reintentar`() = runTest(mainDispatcherRule.dispatcher) {
        val repositorio = FakeResumenRepository(datos = estado, fallar = true)
        val viewModel = PortalClienteViewModel(repositorio, idCliente = 2, hoy = { fecha })
        advanceUntilIdle()
        assertEquals(PortalClienteViewModel.ERROR_CARGA, viewModel.errorCarga.value)

        repositorio.fallar = false
        viewModel.actualizar()
        advanceUntilIdle()
        assertNull(viewModel.errorCarga.value)
        assertEquals(2, viewModel.portal.value?.enCurso?.size)
    }
}
