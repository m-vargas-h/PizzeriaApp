package cl.duoc.pizzeriaapp.model

// Resultado de una actualización o eliminación: el ViewModel lo traduce a un mensaje para el usuario
enum class ResultadoOperacion {
    EXITOSA,
    NO_ENCONTRADO,
    // Actualizar un cliente con el nombre y correo de otro ya registrado
    DUPLICADO,
    // Eliminar un cliente que tiene pedidos sin finalizar
    CON_PEDIDOS_ACTIVOS,
    // Editar la entrega de un pedido que ya salió a reparto o finalizó
    NO_EDITABLE,
    // Eliminar un pedido que no está cancelado ni rechazado
    NO_ELIMINABLE,
    // Despacho a domicilio para un cliente sin dirección
    SIN_DIRECCION
}
