package cl.duoc.pizzeriaapp.model

import cl.duoc.pizzeriaapp.utils.aplicarPorcentaje

// Línea del pedido: un producto, la cantidad, y para las pizzas su tamaño e ingredientes extra
data class ItemPedido(
    val producto: Producto,
    val cantidad: Int,
    val tamano: TamanoPizza = TamanoPizza.MEDIANA,
    val extras: List<IngredienteExtra> = emptyList()
) {
    init {
        require(cantidad in RANGO_CANTIDAD) {
            "La cantidad de ${producto.nombre} debe estar entre ${RANGO_CANTIDAD.first} y ${RANGO_CANTIDAD.last} (recibido: $cantidad)."
        }
        // Tamaño y extras solo tienen sentido en una pizza (combos y bebidas tienen precio fijo)
        require(producto is Pizza || (tamano == TamanoPizza.MEDIANA && extras.isEmpty())) {
            "Solo las pizzas admiten tamaño e ingredientes extra (${producto.nombre})."
        }
    }

    // Precio de una unidad: precio del menú ajustado por tamaño, más el precio de cada extra
    fun precioUnitario(): Long =
        aplicarPorcentaje(producto.precio, tamano.porcentajePrecio) + extras.sumOf { it.precio }

    fun subtotal(): Long = precioUnitario() * cantidad

    // Ingredientes de una unidad: los del producto según el tamaño, más 1 de cada extra
    fun ingredientesPorUnidad(): Map<String, Int> {
        val ingredientes = producto.ingredientes
            .mapValues { (_, cantidad) -> cantidad * tamano.multiplicadorIngredientes }
            .toMutableMap()
        extras.forEach { extra -> ingredientes[extra.ingrediente] = (ingredientes[extra.ingrediente] ?: 0) + 1 }
        return ingredientes
    }

    // Texto para listados y para compartir: "2x Pepperoni Familiar + Queso"
    fun descripcion(): String = buildString {
        append("${cantidad}x ${producto.nombre}")
        if (producto is Pizza) append(" ${tamano.descripcion}")
        if (extras.isNotEmpty()) append(" + ${extras.joinToString(", ") { it.ingrediente }}")
    }

    companion object {
        // Range de cantidades permitidas por producto
        val RANGO_CANTIDAD = 1..100
    }
}
