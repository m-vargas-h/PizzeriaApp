package cl.duoc.pizzeriaapp.model

import cl.duoc.pizzeriaapp.utils.CORREO_POR_DEFECTO

// Dirección que se asigna cuando el cliente no indica una (pedido para retiro)
const val RETIRO_EN_LOCAL = "Retiro en local"

// Id de un cliente que no pasó por Registro
const val SIN_ID = 0

// Cliente hereda nombre y contacto de Usuario
// id: identificador único que asigna Registro (correlativo); la UI lo usa para conservar la selección
// SIN_ID: cliente creado fuera de Registro (pruebas)
class Cliente(
    nombre: String,
    telefono: String,
    correo: String,
    val direccion: String,
    val id: Int = SIN_ID
) : Usuario(nombre, telefono, correo) {

    override fun describir(): String = "Cliente: $nombre - $direccion"

    // null si el correo no es válido; se usa con ?.let para notificar
    fun correoParaNotificar(): String? = correo.takeIf { it != CORREO_POR_DEFECTO }

    fun esRetiroEnLocal(): Boolean = direccion == RETIRO_EN_LOCAL

    // Desestructuración: val (nombre, correo, telefono) = cliente
    // Se define manualmente porque Cliente hereda de Usuario y no puede ser data class
    operator fun component1(): String = nombre
    operator fun component2(): String = correo
    operator fun component3(): String = telefono

    // Igualdad: mismo nombre (sin importar mayúsculas) y mismo correo (regla de cliente duplicado)
    // El id no participa: identifica al cliente ya registrado, no define si dos registros son el mismo cliente
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Cliente) return false
        return nombre.equals(other.nombre, ignoreCase = true) && correo == other.correo
    }

    // hashCode usa los mismos atributos que equals
    override fun hashCode(): Int = 31 * nombre.lowercase().hashCode() + correo.hashCode()
}