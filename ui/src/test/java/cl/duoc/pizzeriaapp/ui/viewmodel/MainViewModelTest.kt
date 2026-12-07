package cl.duoc.pizzeriaapp.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// MainViewModel con un repositorio falso: carga inicial, resumen y refresco del estado
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    // LiveData.setValue sin el hilo principal de Android
    @get:Rule
    val instantTaskRule = InstantTaskExecutorRule()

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

        repositorio.estado = estadoDePrueba(listOf(clienteDePrueba(), clienteDePrueba("Luis Rojas", "luis@mail.cl")))
        viewModel.generarResumen()
        advanceUntilIdle()

        assertEquals(2, viewModel.estado.value?.totalClientes)
        assertEquals("Luis Rojas", viewModel.estado.value?.ultimoCliente?.nombre)
        assertEquals(MainViewModel.MENSAJE_RESUMEN, viewModel.mensajeCarga.value)
    }

    @Test
    fun `actualizarEstado refresca al instante sin indicador de progreso`() = runTest(mainDispatcherRule.dispatcher) {
        val repositorio = FakeResumenRepository()
        val viewModel = MainViewModel(repositorio)
        advanceUntilIdle()

        repositorio.estado = estadoDePrueba(emptyList())
        viewModel.actualizarEstado()

        assertEquals(0, viewModel.estado.value?.totalClientes)
        assertFalse(viewModel.cargando.value == true)
    }
}
