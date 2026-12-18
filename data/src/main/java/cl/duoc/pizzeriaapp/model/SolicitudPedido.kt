package cl.duoc.pizzeriaapp.model

import java.time.LocalTime

// Datos de un pedido nuevo tal como los entrega el formulario (una línea de producto)
// horaEntrega null: lo antes posible
data class SolicitudPedido(
    val cliente: Cliente,
    val producto: Producto,
    val cantidad: Int,
    val tamano: TamanoPizza = TamanoPizza.MEDIANA,
    val extras: List<IngredienteExtra> = emptyList(),
    val tipoEntrega: TipoEntrega = TipoEntrega.porDefecto(cliente),
    val horaEntrega: LocalTime? = null,
    val notas: String = ""
) {
    fun aItem(): ItemPedido = ItemPedido(producto, cantidad, tamano, extras)
}
