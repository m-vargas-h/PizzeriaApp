package cl.duoc.pizzeriaapp.ui.viewmodel

import cl.duoc.pizzeriaapp.data.crearMenu
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.IngredienteExtra
import cl.duoc.pizzeriaapp.model.RETIRO_EN_LOCAL
import cl.duoc.pizzeriaapp.model.TamanoPizza
import cl.duoc.pizzeriaapp.model.TipoEntrega
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalTime

// RegistroViewModel (EFT): detalle del pedido (tamaño, extras, entrega) y CRUD de clientes y pedidos
@OptIn(ExperimentalCoroutinesApi::class)
class RegistroCrudViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clienteRepository = FakeClienteRepository()
    private val pedidoRepository = FakePedidoRepository()
    private val viewModel = RegistroViewModel(clienteRepository, pedidoRepository)

    private val menu = crearMenu()
    private val pepperoni = menu.first { it.nombre == "Pepperoni" }
    private val bebida = menu.first { it.nombre == "Bebida 1.5L" }
    private val extraQueso = menu.filterIsInstance<IngredienteExtra>().first { it.ingrediente == "Queso" }
    private val sinDireccion = Cliente("Pedro Rojas", "+56 9 87651234", "pedro@correo.cl", RETIRO_EN_LOCAL, id = 9)

    // --- Validación del pedido con su detalle ---

    @Test
    fun `pedido familiar con extras arma la solicitud y calcula el subtotal`() {
        val validacion = viewModel.validarPedido(
            EntradaPedido(clienteDePrueba(), pepperoni, "2", TamanoPizza.FAMILIAR, listOf(extraQueso), horaTexto = "20:30")
        )
        assertTrue(validacion.esValido)
        assertEquals(29370L, validacion.subtotal)
        assertEquals(LocalTime.of(20, 30), validacion.solicitud?.horaEntrega)
        assertEquals(TipoEntrega.DESPACHO, validacion.solicitud?.tipoEntrega)
    }

    @Test
    fun `tamano y extras se ignoran si el producto no es pizza`() {
        val validacion = viewModel.validarPedido(
            EntradaPedido(clienteDePrueba(), bebida, "1", TamanoPizza.FAMILIAR, listOf(extraQueso))
        )
        assertEquals(TamanoPizza.MEDIANA, validacion.solicitud?.tamano)
        assertTrue(validacion.solicitud!!.extras.isEmpty())
        assertEquals(bebida.precio, validacion.subtotal)
    }

    @Test
    fun `una hora mal escrita invalida el pedido`() {
        val validacion = viewModel.validarPedido(EntradaPedido(clienteDePrueba(), pepperoni, "1", horaTexto = "8 pm"))
        assertFalse(validacion.esValido)
        assertNotNull(validacion.entrega.errorHora)
        assertNull(validacion.solicitud)
    }

    @Test
    fun `despacho para un cliente sin direccion invalida el pedido`() {
        val validacion = viewModel.validarPedido(
            EntradaPedido(sinDireccion, pepperoni, "1", tipoEntrega = TipoEntrega.DESPACHO)
        )
        assertFalse(validacion.esValido)
        assertNotNull(validacion.entrega.errorEntrega)
    }

    @Test
    fun `sin tipo elegido se usa la entrega que corresponde al cliente`() {
        val validacion = viewModel.validarPedido(EntradaPedido(sinDireccion, pepperoni, "1"))
        assertEquals(TipoEntrega.RETIRO, validacion.solicitud?.tipoEntrega)
    }

    // --- Clientes ---

    @Test
    fun `guardarCliente con id actualiza los datos`() = runTest(mainDispatcherRule.dispatcher) {
        viewModel.guardarCliente(null, DatosCliente("Camila Torres", "912345678", "camila@mail.cl", "Los Pinos 12"))
        advanceUntilIdle()

        viewModel.guardarCliente(1, DatosCliente("Camila Torres", "912345678", "camila@mail.cl", "Los Pinos 12", "Sin cebolla"))
        advanceUntilIdle()

        assertEquals("Cliente actualizado: Camila Torres", viewModel.mensaje.value)
        assertEquals("Sin cebolla", clienteRepository.obtenerClientes().first().preferencias)
    }

    @Test
    fun `actualizar con los datos de otro cliente informa el duplicado`() = runTest(mainDispatcherRule.dispatcher) {
        viewModel.registrarCliente("Camila Torres", "912345678", "camila@mail.cl", "")
        advanceUntilIdle()
        viewModel.registrarCliente("Luis Rojas", "987654321", "luis@mail.cl", "")
        advanceUntilIdle()

        viewModel.actualizarCliente(2, DatosCliente("Camila Torres", "", "camila@mail.cl", ""))
        advanceUntilIdle()

        assertEquals("Ya existe otro cliente con ese nombre y correo", viewModel.mensaje.value)
    }

    @Test
    fun `un cliente con pedidos en curso no se elimina`() = runTest(mainDispatcherRule.dispatcher) {
        viewModel.registrarCliente("Camila Torres", "912345678", "camila@mail.cl", "")
        advanceUntilIdle()
        val camila = clienteRepository.obtenerClientes().first()
        clienteRepository.clientesConPedidosActivos.add(camila.id)

        viewModel.eliminarCliente(camila)
        advanceUntilIdle()

        assertTrue(viewModel.mensaje.value!!.contains("tiene pedidos en curso"))
        assertEquals(1, clienteRepository.obtenerClientes().size)
    }

    @Test
    fun `eliminar un cliente sin pedidos en curso lo quita`() = runTest(mainDispatcherRule.dispatcher) {
        viewModel.registrarCliente("Camila Torres", "912345678", "camila@mail.cl", "")
        advanceUntilIdle()

        viewModel.eliminarCliente(clienteRepository.obtenerClientes().first())
        advanceUntilIdle()

        assertEquals("Cliente eliminado: Camila Torres", viewModel.mensaje.value)
        assertTrue(clienteRepository.obtenerClientes().isEmpty())
    }

    // --- Pedidos: editar entrega y eliminar ---

    @Test
    fun `la entrega de un pedido en preparacion se actualiza`() = runTest(mainDispatcherRule.dispatcher) {
        viewModel.crearPedido(clienteDePrueba(), pepperoni, 1, "")
        advanceUntilIdle()
        val pedido = pedidoRepository.obtenerPedidos().first()

        viewModel.actualizarEntrega(pedido, TipoEntrega.RETIRO, LocalTime.of(21, 0), "Pasa a buscarlo")
        advanceUntilIdle()

        assertEquals("Pedido #1001: entrega actualizada (Retiro en local)", viewModel.mensaje.value)
        assertEquals(LocalTime.of(21, 0), pedido.horaEntrega)
    }

    @Test
    fun `un pedido en curso no se elimina y uno cancelado si`() = runTest(mainDispatcherRule.dispatcher) {
        viewModel.crearPedido(clienteDePrueba(), pepperoni, 1, "")
        advanceUntilIdle()
        val pedido = pedidoRepository.obtenerPedidos().first()

        viewModel.eliminarPedido(pedido)
        advanceUntilIdle()
        assertEquals("Solo se pueden eliminar pedidos cancelados o rechazados", viewModel.mensaje.value)

        viewModel.cancelarPedido(pedido)
        advanceUntilIdle()
        assertEquals(EstadoPedido.CANCELADO, pedido.estado)

        viewModel.eliminarPedido(pedido)
        advanceUntilIdle()
        assertEquals("Pedido #1001 eliminado", viewModel.mensaje.value)
        assertTrue(pedidoRepository.obtenerPedidos().isEmpty())
    }
}
