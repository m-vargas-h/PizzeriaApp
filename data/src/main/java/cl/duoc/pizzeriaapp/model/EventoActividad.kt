package cl.duoc.pizzeriaapp.model

import java.time.LocalDateTime

// Tipos de actividad que quedan en el historial de la jornada
enum class TipoEvento(val descripcion: String) {
    PEDIDO_CREADO("Pedido creado"),
    CAMBIO_ESTADO("Cambio de estado"),
    REPARTIDOR_ASIGNADO("Repartidor asignado"),
    ENTREGA_EDITADA("Entrega editada"),
    PEDIDO_ELIMINADO("Pedido eliminado"),
    CLIENTE_REGISTRADO("Cliente registrado"),
    CLIENTE_ACTUALIZADO("Cliente actualizado"),
    CLIENTE_ELIMINADO("Cliente eliminado")
}

// Registro detallado de una interacción: qué pasó, cuándo y quién lo hizo
// idPedido / idCliente: a qué registro pertenece (los eventos de un pedido también son del historial de su cliente)
// estado: estado del pedido después del evento (para colorear la línea de tiempo)
data class EventoActividad(
    val id: Long,
    val fechaHora: LocalDateTime,
    val tipo: TipoEvento,
    val descripcion: String,
    val responsable: String,
    val idPedido: Long? = null,
    val idCliente: Int? = null,
    val estado: EstadoPedido? = null
) {
    companion object {
        // Responsables que no son una persona con sesión iniciada
        const val RESPONSABLE_SISTEMA = "Sistema"
        const val RESPONSABLE_SERVICIO = "Servicio de entrega"
        const val RESPONSABLE_DATOS_INICIALES = "Datos iniciales"
    }
}
