package cl.duoc.pizzeriaapp.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

// Base común de los ViewModels: notificación de progreso (DRY, se escribe una sola vez)
// Cada ViewModel hereda su propio estado de carga y solo se ocupa de su pantalla
abstract class BaseViewModel : ViewModel() {

    // Notificación de progreso: true mientras se espera una respuesta del módulo :data
    private val _cargando = MutableLiveData(false)
    val cargando: LiveData<Boolean> = _cargando

    // Texto que acompaña al indicador de progreso ("Cargando datos...", "Generando resumen...")
    private val _mensajeCarga = MutableLiveData<String?>()
    val mensajeCarga: LiveData<String?> = _mensajeCarga

    // Muestra el indicador con su mensaje mientras dura la operación y lo oculta al terminar
    // finally: el indicador se oculta aunque la operación lance una excepción (por ejemplo, cantidad inválida)
    protected suspend fun <T> conProgreso(mensajeCarga: String, operacion: suspend () -> T): T {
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
