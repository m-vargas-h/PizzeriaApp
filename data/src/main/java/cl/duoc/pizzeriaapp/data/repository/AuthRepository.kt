package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.model.Sesion

// Contrato de autenticación: el ViewModel depende de esta interfaz, no de Room (DIP)
interface AuthRepository {

    suspend fun iniciarSesion(correo: String, contrasena: String): ResultadoLogin

    // Por seguridad no informa si el correo existe: la UI siempre muestra el mismo mensaje
    suspend fun solicitarRecuperacion(correo: String)

    suspend fun restablecerContrasena(correo: String, codigo: String, nuevaContrasena: String): ResultadoRestablecer

    // Sesión guardada de una apertura anterior (null si no hay)
    fun sesionActual(): Sesion?

    fun cerrarSesion()
}

sealed interface ResultadoLogin {
    data class Exitoso(val sesion: Sesion) : ResultadoLogin
    // intentosRestantes = null: el correo no está registrado
    data class CredencialesInvalidas(val intentosRestantes: Int?) : ResultadoLogin
    data class Bloqueado(val segundosRestantes: Long) : ResultadoLogin
}

enum class ResultadoRestablecer { EXITOSO, CODIGO_INVALIDO, CODIGO_VENCIDO, CONTRASENA_DEBIL }
