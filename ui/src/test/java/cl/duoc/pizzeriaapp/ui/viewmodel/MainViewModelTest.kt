package cl.duoc.pizzeriaapp.ui.viewmodel

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// MainViewModel con un repositorio falso: carga inicial, resumen y estado reactivo (StateFlow)
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `al crearse carga los datos iniciales`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = MainViewModel(FakeResumenRepository())
        advanceUntilIdle()

        assertEquals(1, viewModel.estado.value?.totalClientes)
        assertEquals("Ana Pérez", viewModel.estado.value?.ultimoCliente?.nombre)
    }

    @Test
    fun `muestra el indicador de progreso mientras espera al repositorio`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = MainViewModel(FakeResumenRepository(demoraMs = 1000L))

        runCurrent()    // la carga empezó, pero el repositorio aún no responde
        assertTrue(viewModel.cargando.value == true)
        assertEquals(MainViewModel.MENSAJE_CARGA_INICIAL, viewModel.mensajeCarga.value)

        advanceUntilIdle()
        assertFalse(viewModel.cargando.value == true)
    }

    @Test
    fun `generarResumen publica el estado actualizado del repositorio`() = runTest(mainDispatcherRule.dispatcher) {
        val repositorio = FakeResumenRepository()
        val viewModel = MainViewModel(repositorio)
        advanceUntilIdle()

        repositorio.datos = estadoDePrueba(listOf(clienteDePrueba(), clienteDePrueba("Luis Rojas", "luis@mail.cl")))
        viewModel.generarResumen()
        advanceUntilIdle()

        assertEquals(2, viewModel.estado.value?.totalClientes)
        assertEquals("Luis Rojas", viewModel.estado.value?.ultimoCliente?.nombre)
        assertEquals(MainViewModel.MENSAJE_RESUMEN, viewModel.mensajeCarga.value)
    }

    @Test
    fun `si la carga inicial falla se informa el error y se oculta el progreso`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = MainViewModel(FakeResumenRepository(fallar = true))
        advanceUntilIdle()

        assertEquals(MainViewModel.ERROR_CARGA, viewModel.mensaje.value)
        assertNull(viewModel.estado.value)
        assertFalse(viewModel.cargando.value == true)
    }

    @Test
    fun `despues de un error generarResumen vuelve a intentar y carga el estado`() = runTest(mainDispatcherRule.dispatcher) {
        val repositorio = FakeResumenRepository(fallar = true)
        val viewModel = MainViewModel(repositorio)
        advanceUntilIdle()

        repositorio.fallar = false
        viewModel.generarResumen()
        advanceUntilIdle()

        assertEquals(1, viewModel.estado.value?.totalClientes)
    }

    @Test
    fun `generarResumen durante la carga inicial se ignora`() = runTest(mainDispatcherRule.dispatcher) {
        val repositorio = FakeResumenRepository(demoraMs = 1000L)
        val viewModel = MainViewModel(repositorio)
        runCurrent()

        viewModel.generarResumen()   // la carga inicial sigue en curso
        advanceUntilIdle()

        // Si se hubiera aceptado, el último mensaje de progreso sería el del resumen
        assertEquals(MainViewModel.MENSAJE_CARGA_INICIAL, viewModel.mensajeCarga.value)
    }

    @Test
    fun `un cambio publicado por el repositorio llega sin refresco manual ni indicador de progreso`() = runTest(mainDispatcherRule.dispatcher) {
        val repositorio = FakeResumenRepository()
        val viewModel = MainViewModel(repositorio)
        advanceUntilIdle()

        // Otro ViewModel (o EntregaService) cambia la jornada: el ViewModel no llama a nada
        repositorio.cambiarDatos(estadoDePrueba(emptyList()))

        assertEquals(0, viewModel.estado.value?.totalClientes)
        assertFalse(viewModel.cargando.value)
    }

    @Test
    fun `avisarPedidoEntregado publica el aviso para el Snackbar`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = MainViewModel(FakeResumenRepository())
        advanceUntilIdle()

        viewModel.avisarPedidoEntregado()

        assertEquals(MainViewModel.MENSAJE_PEDIDO_ENTREGADO, viewModel.mensaje.value)
    }

    // --- Sincronización al conectarse a Wi-Fi (ConnectivityReceiver, semana 8) ---

    @Test
    fun `sincronizarPedidos recarga el estado y avisa en el Snackbar`() = runTest(mainDispatcherRule.dispatcher) {
        val repositorio = FakeResumenRepository()
        val viewModel = MainViewModel(repositorio)
        advanceUntilIdle()

        repositorio.datos = estadoDePrueba(clientes = listOf(clienteDePrueba(), clienteDePrueba("Luis Rojas")))
        viewModel.sincronizarPedidos()
        advanceUntilIdle()

        assertEquals(2, viewModel.estado.value?.totalClientes)
        assertEquals("Wi-Fi conectado: 0 pedidos sincronizados", viewModel.mensaje.value)
    }

    // --- Pantalla de error con reintento (manejo de errores, EFT) ---

    @Test
    fun `si la carga inicial falla se ofrece la pantalla de error`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = MainViewModel(FakeResumenRepository(fallar = true))
        advanceUntilIdle()
        assertEquals(MainViewModel.ERROR_CARGA, viewModel.errorCarga.value)
    }

    @Test
    fun `reintentar despues del error carga los datos y quita el error`() = runTest(mainDispatcherRule.dispatcher) {
        val repositorio = FakeResumenRepository(fallar = true)
        val viewModel = MainViewModel(repositorio)
        advanceUntilIdle()

        repositorio.fallar = false
        viewModel.cargarDatos()
        advanceUntilIdle()

        assertNull(viewModel.errorCarga.value)
        assertEquals(1, viewModel.estado.value?.totalClientes)
    }

    @Test
    fun `informar publica el mensaje para el Snackbar`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = MainViewModel(FakeResumenRepository())
        advanceUntilIdle()
        viewModel.informar("No hay una app disponible para compartir el pedido")
        assertEquals("No hay una app disponible para compartir el pedido", viewModel.mensaje.value)
    }
}
