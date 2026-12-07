package cl.duoc.pizzeriaapp.ui.viewmodel

// Resultado de validar un formulario: la vista solo muestra los errores y habilita el botón
// null en un error = campo válido

data class ValidacionCliente(
    val errorNombre: String?,
    val errorTelefono: String?,
    val errorCorreo: String?
) {
    val esValido: Boolean get() = errorNombre == null && errorTelefono == null && errorCorreo == null
}

data class ValidacionPedido(
    val cantidad: Int?,
    val errorCantidad: String?,
    val faltaSeleccion: Boolean
) {
    val esValido: Boolean get() = cantidad != null && errorCantidad == null && !faltaSeleccion
}
