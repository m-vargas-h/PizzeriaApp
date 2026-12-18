package cl.duoc.pizzeriaapp.model

import cl.duoc.pizzeriaapp.data.crearMenu
import org.junit.Assert.assertEquals
import org.junit.Test

// Detalle de cada línea del pedido: tamaño, ingredientes extra, precio e ingredientes que se descuentan
class ItemPedidoTest {

    private val menu = crearMenu()
    private val pepperoni = menu.first { it.nombre == "Pepperoni" }          // $8.990
    private val combo = menu.first { it.nombre == "Combo Pareja" }
    private val extraQueso = menu.filterIsInstance<IngredienteExtra>().first { it.ingrediente == Ingredientes.QUESO }

    @Test
    fun `la pizza mediana mantiene el precio del menu`() {
        assertEquals(8990L, ItemPedido(pepperoni, 1).precioUnitario())
    }

    @Test
    fun `el tamano ajusta el precio redondeando a pesos`() {
        assertEquals(13485L, ItemPedido(pepperoni, 1, TamanoPizza.FAMILIAR).precioUnitario())
        assertEquals(6743L, ItemPedido(pepperoni, 1, TamanoPizza.PERSONAL).precioUnitario())
    }

    @Test
    fun `los extras suman su precio a cada unidad`() {
        val item = ItemPedido(pepperoni, 2, TamanoPizza.FAMILIAR, listOf(extraQueso))
        assertEquals(14685L, item.precioUnitario())
        assertEquals(29370L, item.subtotal())
    }

    @Test
    fun `la familiar usa el doble de ingredientes y cada extra suma uno`() {
        val ingredientes = ItemPedido(pepperoni, 1, TamanoPizza.FAMILIAR, listOf(extraQueso)).ingredientesPorUnidad()
        assertEquals(2, ingredientes[Ingredientes.MASA])
        assertEquals(5, ingredientes[Ingredientes.QUESO])        // 2 x 2 + 1 extra
        assertEquals(6, ingredientes[Ingredientes.PEPPERONI])
    }

    @Test(expected = IllegalArgumentException::class)
    fun `un combo no admite tamano`() {
        ItemPedido(combo, 1, TamanoPizza.FAMILIAR)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `un combo no admite extras`() {
        ItemPedido(combo, 1, extras = listOf(extraQueso))
    }

    @Test
    fun `la descripcion detalla tipo de pizza, tamano y extras`() {
        val item = ItemPedido(pepperoni, 2, TamanoPizza.FAMILIAR, listOf(extraQueso))
        assertEquals("2x Pepperoni Familiar + Queso", item.descripcion())
        assertEquals("1x Combo Pareja", ItemPedido(combo, 1).descripcion())
    }
}
