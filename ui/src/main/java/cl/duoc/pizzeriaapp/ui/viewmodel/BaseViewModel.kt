package cl.duoc.pizzeriaapp.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// Base común de los ViewModels (DRY, se escribe una sola vez):
// notificación de progreso, mensajes para el Snackbar, control de operaciones simultáneas y manejo de errores
abstract class BaseViewModel : ViewModel() {

    // Notificación de progreso: true mientras se espera una respuesta del módulo :data
    private val _cargando = MutableLiveData(false)
    val cargando: LiveData<Boolean> = _cargando

    // Texto que acompaña al indicador de progreso ("Cargando datos...", "Generando resumen...")
    private val _mensajeCarga = MutableLiveData<String?>()
    val mensajeCarga: LiveData<String?> = _mensajeCarga

    // Mensaje de confirmación o error de la última operación (se muestra en un Snackbar)
    private val _mensaje = MutableLiveData<String?>()
    val mensaje: LiveData<String?> = _mensaje

    // Operación en curso: mientras esté activa no se acepta otra (evita registros o pedidos duplicados)
    private var operacionEnCurso: Job? = null

    // Lanza una operación del ViewModel con progreso, control de simultaneidad y manejo de errores
    // - Si ya hay una operación activa, la nueva se ignora
    // - Toda la operación (incluida la publicación del resultado) ocurre con el indicador visible
    // - CancellationException se relanza: es la forma normal en que se cancela una corrutina (viewModelScope)
    // - Cualquier otro error inesperado se convierte en un mensaje para el usuario, sin cerrar la app
    protected fun ejecutar(mensajeCarga: String, mensajeError: String, operacion: suspend () -> Unit) {
        if (operacionEnCurso?.isActive == true) return
        operacionEnCurso = viewModelScope.launch {
            try {
                conProgreso(mensajeCarga) { operacion() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _mensaje.value = mensajeError
            }
        }
    }

    protected fun publicarMensaje(texto: String?) {
        _mensaje.value = texto
    }

    // La UI avisa que ya mostró el mensaje, para no repetirlo al recomponer
    fun mensajeMostrado() {
        _mensaje.value = null
    }

    // Muestra el indicador con su mensaje mientras dura la operación y lo oculta al terminar
    // finally: el indicador se oculta aunque la operación lance una excepción
    private suspend fun <T> conProgreso(mensajeCarga: String, operacion: suspend () -> T): T {
        _mensajeCarga.value = mensajeCarga
        _cargando.value = true
        try {
            return operacion()
        } finally {
            // El mensaje no se borra: así el texto sigue visible durante la animación de salida del indicador
            _cargando.value = false
        }
    }
}
