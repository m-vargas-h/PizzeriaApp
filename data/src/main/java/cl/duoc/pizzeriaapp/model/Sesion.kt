package cl.duoc.pizzeriaapp.model

// Datos del usuario autenticado que se guardan entre aperturas de la app (nunca la contraseña)
data class Sesion(
    val idUsuario: Long,
    val nombre: String,
    val correo: String,
    val rol: Rol,
    // Solo cuentas de cliente (avance 3): enlaza la cuenta con su registro en Registro
    val idCliente: Int? = null
)
