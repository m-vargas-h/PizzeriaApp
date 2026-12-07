package cl.duoc.pizzeriaapp.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import cl.duoc.pizzeriaapp.data.FuenteDatosPizzeria
import cl.duoc.pizzeriaapp.data.repository.ClienteRepositoryImpl
import cl.duoc.pizzeriaapp.data.repository.PedidoRepositoryImpl
import cl.duoc.pizzeriaapp.data.repository.ProductoRepositoryImpl
import cl.duoc.pizzeriaapp.data.repository.ResumenRepositoryImpl
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

// Integración Model <-> ViewModel: los tres ViewModels con los repositorios reales sobre una misma fuente,
// armados igual que en AppContainer. Verifica que lo que registra un ViewModel lo ve otro.
@OptIn(ExperimentalCoroutinesApi::class)
class IntegracionMvvmTest {

    @get:Rule
    val instantTaskRule = InstantTaskExecutorRule()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var mainViewModel: MainViewModel
    private lateinit var registroViewModel: RegistroViewModel
    private lateinit var consultaViewModel: ConsultaViewModel

    // @Before corre después de las reglas: MainViewModel lanza la carga en su init y necesita el Main de prueba
    @Before
    fun armarViewModels() {
        // La fuente usa el dispatcher de prueba: las demoras simuladas pasan en tiempo virtual
        val fuente = FuenteDatosPizzeria(dispatcher = mainDispatcherRule.dispatcher)
        mainViewModel = MainViewModel(ResumenRepositoryImpl(fuente))
        registroViewModel = RegistroViewModel(ClienteRepositoryImpl(fuente), PedidoRepositoryImpl(fuente))
        consultaViewModel = ConsultaViewModel(ProductoRepositoryImpl(fuente))
    }

    @Test
    fun `la carga inicial llega a MainViewModel con los escenarios precargados`() = runTest(mainDispatcherRule.dispatcher) {
        advanceUntilIdle()
        val estado = mainViewModel.estado.value!!
        assertEquals(4, estado.totalClientes)
        assertEquals(4, estado.totalPedidos)
        assertEquals(1, estado.pedidosRechazados)
    }

    @Test
    fun `un cliente registrado en RegistroViewModel aparece en el resumen de MainViewModel`() = runTest(mainDispatcherRule.dispatcher) {
        advanceUntilIdle()

        registroViewModel.registrarCliente("Camila Torres", "912345678", "camila@mail.cl", "")
        advanceUntilIdle()
        // Lo mismo que hace PizzeriaRoute al recibir el mensaje del registro
        mainViewModel.actualizarEstado()

        assertEquals("Cliente registrado: Camila Torres", registroViewModel.mensaje.value)
        assertEquals(5, mainViewModel.estado.value?.totalClientes)
        assertEquals("Camila Torres", mainViewModel.estado.value?.ultimoCliente?.nombre)
    }

    @Test
    fun `un pedido sin ingredientes queda rechazado y se refleja en los totales`() = runTest(mainDispatcherRule.dispatcher) {
        advanceUntilIdle()
        val estadoInicial = mainViewModel.estado.value!!
        val vegetariana = estadoInicial.catalogo.first { it.nombre == "Vegetariana" }

        // Quedan 3 champiñones después de los pedidos precargados; 2 vegetarianas necesitan 4
        registroViewModel.crearPedido(estadoInicial.clientes.first(), vegetariana, 2, "")
        advanceUntilIdle()
        mainViewModel.actualizarEstado()

        assertEquals("Pedido #1005 rechazado por falta de ingredientes", registroViewModel.mensaje.value)
        assertEquals(5, mainViewModel.estado.value?.totalPedidos)
        assertEquals(2, mainViewModel.estado.value?.pedidosRechazados)
    }

    @Test
    fun `un pedido aceptado suma al total vendido`() = runTest(mainDispatcherRule.dispatcher) {
        advanceUntilIdle()
        val estadoInicial = mainViewModel.estado.value!!
        val pepperoni = estadoInicial.catalogo.first { it.nombre == "Pepperoni" }

        registroViewModel.crearPedido(estadoInicial.clientes.first(), pepperoni, 1, "")
        advanceUntilIdle()
        mainViewModel.actualizarEstado()

        assertTrue(mainViewModel.estado.value!!.totalVendido > estadoInicial.totalVendido)
    }

    @Test
    fun `ConsultaViewModel entrega el mismo catalogo que usa la jornada`() = runTest(mainDispatcherRule.dispatcher) {
        advanceUntilIdle()
        consultaViewModel.cargarCatalogo()
        advanceUntilIdle()

        val nombresConsulta = consultaViewModel.productos.value!!.map { it.producto.nombre }
        val nombresJornada = mainViewModel.estado.value!!.catalogo.map { it.nombre }
        assertEquals(nombresJornada, nombresConsulta)
    }
}
