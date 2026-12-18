package cl.duoc.pizzeriaapp.ui.viewmodel

import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.IngredienteExtra
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.model.SolicitudPedido
import cl.duoc.pizzeriaapp.model.TamanoPizza
import cl.duoc.pizzeriaapp.model.TipoEntrega
import java.time.LocalTime

// Resultado de validar un formulario: la vista solo muestra los errores y habilita el botón
// null en un error = campo válido

data class ValidacionCliente(
    val errorNombre: String?,
    val errorTelefono: String?,
    val errorCorreo: String?
) {
    val esValido: Boolean get() = errorNombre == null && errorTelefono == null && errorCorreo == null
}

// Datos que entrega el formulario de cliente (registro o edición)
data class DatosCliente(
    val nombre: String,
    val telefono: String,
    val correo: String,
    val direccion: String,
    val preferencias: String = ""
)

// Lo que el usuario eligió y escribió en el formulario de pedido, sin validar
// tipoEntrega null: la que corresponde al cliente (despacho si tiene dirección, retiro si no)
data class EntradaPedido(
    val cliente: Cliente?,
    val producto: Producto?,
    val cantidadTexto: String,
    val tamano: TamanoPizza = TamanoPizza.MEDIANA,
    val extras: List<IngredienteExtra> = emptyList(),
    val tipoEntrega: TipoEntrega? = null,
    val horaTexto: String = "",
    val notas: String = ""
)

// Preferencia de entrega: la usan el formulario de pedido nuevo y el de edición de entrega
data class ValidacionEntrega(
    val hora: LocalTime?,
    val errorHora: String?,
    val errorEntrega: String?
) {
    val esValido: Boolean get() = errorHora == null && errorEntrega == null
}

// solicitud: el pedido listo para crear (solo si todo es válido) · subtotal: vista previa del precio
data class ValidacionPedido(
    val cantidad: Int?,
    val errorCantidad: String?,
    val faltaSeleccion: Boolean,
    val entrega: ValidacionEntrega = ValidacionEntrega(hora = null, errorHora = null, errorEntrega = null),
    val solicitud: SolicitudPedido? = null,
    val subtotal: Long? = null
) {
    val esValido: Boolean
        get() = cantidad != null && errorCantidad == null && !faltaSeleccion && entrega.esValido
}
