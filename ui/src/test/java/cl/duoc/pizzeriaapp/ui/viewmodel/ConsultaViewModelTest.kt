package cl.duoc.pizzeriaapp.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import cl.duoc.pizzeriaapp.data.crearMenu
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// ConsultaViewModel con un repositorio falso: catálogo listo para mostrar con su marca de promoción
@OptIn(ExperimentalCoroutinesApi::class)
class ConsultaViewModelTest {

    @get:Rule
    val instantTaskRule = InstantTaskExecutorRule()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `antes de consultar el catalogo la lista esta vacia`() {
        val viewModel = ConsultaViewModel(FakeProductoRepository())
        assertTrue(viewModel.productos.value!!.isEmpty())
    }

    @Test
    fun `cargarCatalogo publica todos los productos`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = ConsultaViewModel(FakeProductoRepository())
        viewModel.cargarCatalogo()
        advanceUntilIdle()
        assertEquals(crearMenu().size, viewModel.productos.value!!.size)
    }

    @Test
    fun `si el catalogo no se puede cargar se informa el error`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = ConsultaViewModel(FakeProductoRepository(fallar = true))
        viewModel.cargarCatalogo()
        advanceUntilIdle()

        assertEquals(ConsultaViewModel.ERROR_CATALOGO, viewModel.mensaje.value)
        assertTrue(viewModel.productos.value!!.isEmpty())
        assertFalse(viewModel.cargando.value == true)
    }

    @Test
    fun `pizzas y combos aplican promocion y las bebidas no`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = ConsultaViewModel(FakeProductoRepository())
        viewModel.cargarCatalogo()
        advanceUntilIdle()

        val productos = viewModel.productos.value!!.associateBy { it.producto.nombre }
        assertTrue(productos.getValue("Pepperoni").aplicaPromocion)
        assertTrue(productos.getValue("Combo Pareja").aplicaPromocion)
        assertFalse(productos.getValue("Bebida 1.5L").aplicaPromocion)
    }
}
