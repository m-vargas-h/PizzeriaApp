package cl.duoc.pizzeriaapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.pizzeriaapp.data.repository.AuthRepository
import cl.duoc.pizzeriaapp.data.repository.ResultadoLogin
import cl.duoc.pizzeriaapp.data.repository.ResultadoRestablecer
import cl.duoc.pizzeriaapp.model.Sesion
import cl.duoc.pizzeriaapp.seguridad.SeguridadContrasena
import cl.duoc.pizzeriaapp.utils.esCorreoValido
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Pasos del acceso: iniciar sesión -> pedir código -> restablecer contraseña
enum class PasoAuth { LOGIN, SOLICITAR_CODIGO, RESTABLECER }

// Estado inmutable de la pantalla de acceso: la UI solo lo lee; cada cambio publica una copia nueva
data class EstadoAuth(
    val paso: PasoAuth = PasoAuth.LOGIN,
    val cargando: Boolean = false,
    val error: String? = null,
    val aviso: String? = null,
    val correoRecuperacion: String = "",
    val sesion: Sesion? = null
)

// StateFlow (retroalimentación semana 8): un único estado observable en lugar de varios LiveData
class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoAuth())
    val estado: StateFlow<EstadoAuth> = _estado.asStateFlow()

    fun iniciarSesion(correo: String, contrasena: String) {
        when {
            correo.isBlank() || contrasena.isBlank() -> mostrarError("Ingresa tu correo y contraseña.")
            !esCorreoValido(correo) -> mostrarError("El correo no tiene un formato válido (ej: nombre@pizzeria.cl).")
            else -> ejecutar {
                when (val resultado = authRepository.iniciarSesion(correo, contrasena)) {
                    is ResultadoLogin.Exitoso -> _estado.update { it.copy(sesion = resultado.sesion) }
                    is ResultadoLogin.CredencialesInvalidas -> mostrarError(mensajeCredenciales(resultado.intentosRestantes))
                    is ResultadoLogin.Bloqueado -> mostrarError(
                        "Cuenta bloqueada por demasiados intentos. Intenta de nuevo en ${resultado.segundosRestantes} s."
                    )
                }
            }
        }
    }

    fun irARecuperar() {
        _estado.value = EstadoAuth(paso = PasoAuth.SOLICITAR_CODIGO)
    }

    fun volverALogin() {
        _estado.value = EstadoAuth()
    }

    fun solicitarCodigo(correo: String) {
        if (!esCorreoValido(correo)) {
            mostrarError("Ingresa un correo válido para enviarte el código.")
            return
        }
        ejecutar {
            authRepository.solicitarRecuperacion(correo)
            _estado.update {
                it.copy(
                    paso = PasoAuth.RESTABLECER,
                    correoRecuperacion = correo.trim(),
                    aviso = "Si el correo está registrado, te enviamos un código. Revisa tus notificaciones."
                )
            }
        }
    }

    fun restablecer(codigo: String, nuevaContrasena: String, confirmacion: String) {
        when {
            !SeguridadContrasena.esCodigoValido(codigo) -> mostrarError("El código debe tener 6 dígitos.")
            !SeguridadContrasena.esSegura(nuevaContrasena) -> mostrarError(MENSAJE_POLITICA)
            nuevaContrasena != confirmacion -> mostrarError("Las contraseñas no coinciden.")
            else -> ejecutar {
                val correo = _estado.value.correoRecuperacion
                when (authRepository.restablecerContrasena(correo, codigo, nuevaContrasena)) {
                    ResultadoRestablecer.EXITOSO ->
                        _estado.value = EstadoAuth(aviso = "Contraseña actualizada. Ya puedes iniciar sesión.")
                    ResultadoRestablecer.CODIGO_INVALIDO -> mostrarError("El código ingresado no es correcto.")
                    ResultadoRestablecer.CODIGO_VENCIDO -> mostrarError("El código venció. Vuelve atrás y solicita uno nuevo.")
                    ResultadoRestablecer.CONTRASENA_DEBIL -> mostrarError(MENSAJE_POLITICA)
                }
            }
        }
    }

    private fun mostrarError(texto: String) = _estado.update { it.copy(error = texto) }

    private fun mensajeCredenciales(restantes: Int?): String = when (restantes) {
        null -> "Correo o contraseña incorrectos."
        1 -> "Correo o contraseña incorrectos. Te queda 1 intento."
        else -> "Correo o contraseña incorrectos. Te quedan $restantes intentos."
    }

    // Misma regla que BaseViewModel.ejecutar: una operación a la vez, cancelación relanzada
    // y cualquier otro error se convierte en mensaje sin cerrar la app
    private fun ejecutar(operacion: suspend () -> Unit) {
        if (_estado.value.cargando) return
        _estado.update { it.copy(cargando = true, error = null, aviso = null) }
        viewModelScope.launch {
            try {
                operacion()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mostrarError(MENSAJE_ERROR)
            } finally {
                _estado.update { it.copy(cargando = false) }
            }
        }
    }

    companion object {
        const val MENSAJE_ERROR = "No se pudo completar la operación. Intenta nuevamente."
        const val MENSAJE_POLITICA = "La contraseña debe tener al menos 8 caracteres, con letras y números."
    }
}
