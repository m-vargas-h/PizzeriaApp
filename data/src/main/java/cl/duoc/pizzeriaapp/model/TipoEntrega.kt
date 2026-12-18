package cl.duoc.pizzeriaapp.model

// Preferencia de entrega del pedido
enum class TipoEntrega(val descripcion: String) {
    DESPACHO("Despacho a domicilio"),
    RETIRO("Retiro en local");

    companion object {
        // Un cliente sin dirección solo puede retirar en el local
        fun porDefecto(cliente: Cliente): TipoEntrega = if (cliente.esRetiroEnLocal()) RETIRO else DESPACHO
    }
}
