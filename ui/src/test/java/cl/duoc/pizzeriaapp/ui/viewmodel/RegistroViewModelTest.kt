package cl.duoc.pizzeriaapp.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import cl.duoc.pizzeriaapp.data.crearMenu
import cl.duoc.pizzeriaapp.model.EstadoPedido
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

// RegistroViewModel con repositorios falsos: validación de formularios y mensajes de cada escenario
@OptIn(ExperimentalCoroutinesApi::class)
class RegistroViewModelTest {

    @get:Rule
    val instantTaskRule = InstantTaskExecutorRule()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clienteRepository = FakeClienteRepository()
    private val pedidoRepository = FakePedidoRepository()
    private val viewModel = RegistroViewModel(clienteRepository, pedidoRepository)
    private val pepperoni = crearMenu().first { it.nombre == "Pepperoni" }

    // --- Validación del formulario de cliente ---

    @Test
    fun `cliente con solo nombre es valido porque telefono y correo son opcionales`() {
        assertTrue(viewModel.validarCliente("Ana Pérez", "", "").esValido)
    }

    @Test
    fun `cliente sin nombre no es valido`() {
        val validacion = viewModel.validarCliente("  ", "", "")
        assertFalse(validacion.esValido)
        assertNotNull(validacion.errorNombre)
    }

    @Test
    fun `telefono y correo con formato incorrecto muestran error`() {
        val validacion = viewModel.validarCliente("Ana Pérez", "123", "ana@")
        assertFalse(validacion.esValido)
        assertNotNull(validacion.errorTelefono)
        assertNotNull(validacion.errorCorreo)
    }

    @Test
    fun `telefono y correo con formato correcto no muestran error`() {
        val validacion = viewModel.validarCliente("Ana Pérez", "+56 9 12345678", "ana@mail.cl")
        assertNull(validacion.errorTelefono)
        assertNull(validacion.errorCorreo)
    }

    // --- Validación del formulario de pedido ---

    @Test
    fun `pedido sin cliente o sin producto no es valido`() {
        assertFalse(viewModel.validarPedido(null, pepperoni, "1").esValido)
        assertFalse(viewModel.validarPedido(clienteDePrueba(), null, "1").esValido)
    }

    @Test
    fun `cantidad fuera de rango o no numerica muestra error`() {
        assertNotNull(viewModel.validarPedido(clienteDePrueba(), pepperoni, "0").errorCantidad)
        assertNotNull(viewModel.validarPedido(clienteDePrueba(), pepperoni, "101").errorCantidad)
        assertNotNull(viewModel.validarPedido(clienteDePrueba(), pepperoni, "dos").errorCantidad)
    }

    @Test
    fun `pedido completo es valido y entrega la cantidad`() {
        val validacion = viewModel.validarPedido(clienteDePrueba(), pepperoni, "2")
        assertTrue(validacion.esValido)
        assertEquals(2, validacion.cantidad)
    }

    // --- Registro de clientes ---

    @Test
    fun `registrar un cliente nuevo publica mensaje de confirmacion`() = runTest(mainDispatcherRule.dispatcher) {
        viewModel.registrarCliente("Camila Torres", "912345678", "camila@mail.cl", "")
        advanceUntilIdle()
        assertEquals("Cliente registrado: Camila Torres", viewModel.mensaje.value)
    }

    @Test
    fun `registrar sin telefono valido avisa en el mensaje`() = runTest(mainDispatcherRule.dispatcher) {
        viewModel.registrarCliente("Camila Torres", "", "camila@mail.cl", "")
        advanceUntilIdle()
        assertEquals("Cliente registrado: Camila Torres (sin teléfono válido)", viewModel.mensaje.value)
    }

    @Test
    fun `registrar un cliente repetido avisa que ya existe`() = runTest(mainDispatcherRule.dispatcher) {
        viewModel.registrarCliente("Camila Torres", "912345678", "camila@mail.cl", "")
        advanceUntilIdle()
        viewModel.registrarCliente("Camila Torres", "912345678", "camila@mail.cl", "")
        advanceUntilIdle()
        assertEquals("Camila Torres ya estaba registrado", viewModel.mensaje.value)
    }

    // --- Creación de pedidos ---

    @Test
    fun `crear un pedido aceptado informa numero y estado`() = runTest(mainDispatcherRule.dispatcher) {
        viewModel.crearPedido(clienteDePrueba(), pepperoni, 1, "")
        advanceUntilIdle()
        assertTrue(viewModel.mensaje.value!!.startsWith("Pedido #1001 de Ana Pérez: En preparación"))
    }

    @Test
    fun `crear un pedido rechazado informa la falta de ingredientes`() = runTest(mainDispatcherRule.dispatcher) {
        pedidoRepository.rechazar = true
        viewModel.crearPedido(clienteDePrueba(), pepperoni, 1, "")
        advanceUntilIdle()
        assertEquals("Pedido #1001 rechazado por falta de ingredientes", viewModel.mensaje.value)
    }

    @Test
    fun `cantidad invalida en el modelo se muestra como mensaje y oculta el progreso`() = runTest(mainDispatcherRule.dispatcher) {
        viewModel.crearPedido(clienteDePrueba(), pepperoni, 0, "")
        advanceUntilIdle()
        assertTrue(viewModel.mensaje.value!!.contains("debe estar entre 1 y 100"))
        assertFalse(viewModel.cargando.value == true)
    }

    // --- Manejo de errores y operaciones simultáneas (retroalimentación semana 6) ---

    @Test
    fun `un error inesperado al registrar se informa sin cerrar la app`() = runTest(mainDispatcherRule.dispatcher) {
        clienteRepository.fallar = true
        viewModel.registrarCliente("Camila Torres", "912345678", "camila@mail.cl", "")
        advanceUntilIdle()
        assertEquals(RegistroViewModel.ERROR_REGISTRO, viewModel.mensaje.value)
        assertFalse(viewModel.cargando.value == true)
    }

    @Test
    fun `un error inesperado al crear un pedido se informa sin cerrar la app`() = runTest(mainDispatcherRule.dispatcher) {
        pedidoRepository.fallar = true
        viewModel.crearPedido(clienteDePrueba(), pepperoni, 1, "")
        advanceUntilIdle()
        assertEquals(RegistroViewModel.ERROR_PEDIDO, viewModel.mensaje.value)
        assertFalse(viewModel.cargando.value == true)
    }

    @Test
    fun `un segundo registro mientras el primero esta en curso se ignora`() = runTest(mainDispatcherRule.dispatcher) {
        viewModel.registrarCliente("Camila Torres", "912345678", "camila@mail.cl", "")
        viewModel.registrarCliente("Luis Rojas", "987654321", "luis@mail.cl", "")
        advanceUntilIdle()
        assertEquals(1, clienteRepository.obtenerClientes().size)
        assertEquals("Cliente registrado: Camila Torres", viewModel.mensaje.value)
    }

    @Test
    fun `terminada una operacion se acepta la siguiente`() = runTest(mainDispatcherRule.dispatcher) {
        viewModel.registrarCliente("Camila Torres", "912345678", "camila@mail.cl", "")
        advanceUntilIdle()
        viewModel.registrarCliente("Luis Rojas", "987654321", "luis@mail.cl", "")
        advanceUntilIdle()
        assertEquals(2, clienteRepository.obtenerClientes().size)
    }

    @Test
    fun `mensajeMostrado limpia el mensaje para no repetir el Snackbar`() = runTest(mainDispatcherRule.dispatcher) {
        viewModel.registrarCliente("Camila Torres", "", "", "")
        advanceUntilIdle()
        viewModel.mensajeMostrado()
        assertNull(viewModel.mensaje.value)
    }

    // --- Acciones del listado de pedidos (semana 8) ---

    @Test
    fun `actualizar un pedido en preparacion lo marca listo sin iniciar el servicio`() = runTest(mainDispatcherRule.dispatcher) {
        val pedido = pedidoRepository.crearPedido(clienteDePrueba(), pepperoni, 1, "")
        viewModel.actualizarPedido(pedido)
        advanceUntilIdle()
        assertEquals("Pedido #1001: Listo", viewModel.mensaje.value)
        assertNull(viewModel.pedidoEnCamino.value)
    }

    @Test
    fun `despachar un pedido listo publica su id para iniciar EntregaService`() = runTest(mainDispatcherRule.dispatcher) {
        val pedido = pedidoRepository.crearPedido(clienteDePrueba(), pepperoni, 1, "")
        viewModel.actualizarPedido(pedido)
        advanceUntilIdle()
        viewModel.actualizarPedido(pedido)
        advanceUntilIdle()

        assertEquals("Pedido #1001: En camino", viewModel.mensaje.value)
        assertEquals(1001L, viewModel.pedidoEnCamino.value)

        // La Activity avisa que ya inició el servicio: no se vuelve a iniciar al recomponer
        viewModel.pedidoEnCaminoAtendido()
        assertNull(viewModel.pedidoEnCamino.value)
    }

    @Test
    fun `sin repartidores disponibles se informa que el pedido sigue listo`() = runTest(mainDispatcherRule.dispatcher) {
        pedidoRepository.sinRepartidores = true
        val pedido = pedidoRepository.crearPedido(clienteDePrueba(), pepperoni, 1, "")
        pedido.cambiarEstado(EstadoPedido.LISTO)

        viewModel.actualizarPedido(pedido)
        advanceUntilIdle()

        assertEquals("El pedido #1001 sigue Listo: no hay repartidores disponibles", viewModel.mensaje.value)
        assertNull(viewModel.pedidoEnCamino.value)
    }

    @Test
    fun `cancelar un pedido en preparacion informa la cancelacion`() = runTest(mainDispatcherRule.dispatcher) {
        val pedido = pedidoRepository.crearPedido(clienteDePrueba(), pepperoni, 1, "")
        viewModel.cancelarPedido(pedido)
        advanceUntilIdle()
        assertEquals("Pedido #1001 cancelado", viewModel.mensaje.value)
    }

    @Test
    fun `un pedido en camino ya no se puede cancelar`() = runTest(mainDispatcherRule.dispatcher) {
        val pedido = pedidoRepository.crearPedido(clienteDePrueba(), pepperoni, 1, "")
        pedido.cambiarEstado(EstadoPedido.EN_CAMINO)

        viewModel.cancelarPedido(pedido)
        advanceUntilIdle()
        assertEquals("El pedido #1001 ya no se puede cancelar", viewModel.mensaje.value)
    }

    @Test
    fun `un error inesperado al actualizar se informa sin cerrar la app`() = runTest(mainDispatcherRule.dispatcher) {
        val pedido = pedidoRepository.crearPedido(clienteDePrueba(), pepperoni, 1, "")
        pedidoRepository.fallar = true

        viewModel.actualizarPedido(pedido)
        advanceUntilIdle()
        assertEquals(RegistroViewModel.ERROR_ACTUALIZACION, viewModel.mensaje.value)
        assertFalse(viewModel.cargando.value == true)
    }
}
