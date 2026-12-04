package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.Producto

// Contrato de creación y consulta de pedidos
interface PedidoRepository {

    // El pedido nuevo toma el siguiente correlativo; Inventario lo acepta (En preparación) o lo rechaza
    // Lanza IllegalArgumentException si la cantidad está fuera de rango
    suspend fun crearPedido(cliente: Cliente, producto: Producto, cantidad: Int, notas: String): Pedido

    suspend fun obtenerPedidos(): List<Pedido>
}
