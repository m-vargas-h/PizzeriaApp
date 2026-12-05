package cl.duoc.pizzeriaapp.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.data.repository.ResumenRepository
import kotlinx.coroutines.launch

// ViewModel de la pantalla de inicio: carga inicial y resumen de la jornada (totales, último cliente)
// El mismo estado alimenta las listas de Clientes y Pedidos
// Depende de la interfaz ResumenRepository, no de su implementación (DIP)
class MainViewModel(
    private val resumenRepository: ResumenRepository
) : BaseViewModel() {

    // MutableLiveData privado: solo el ViewModel publica cambios; la UI observa el LiveData de solo lectura
    private val _estado = MutableLiveData<EstadoPizzeria>()
    val estado: LiveData<EstadoPizzeria> = _estado

    init {
        // viewModelScope: la corrutina se cancela sola si el ViewModel se destruye
        viewModelScope.launch {
            _estado.value = conProgreso(MENSAJE_CARGA_INICIAL) { resumenRepository.cargarDatosIniciales() }
        }
    }

    // Se llama al entrar a Inicio o Pedidos: recalcula el resumen con el estado actual de la jornada
    fun generarResumen() {
        // Si ya hay una operación en curso, su resultado trae el estado actualizado
        if (cargando.value == true) return
        viewModelScope.launch {
            _estado.value = conProgreso(MENSAJE_RESUMEN) { resumenRepository.generarResumen() }
        }
    }

    // Refresco inmediato (sin demora) después de que RegistroViewModel registra un cliente o un pedido
    fun actualizarEstado() {
        _estado.value = resumenRepository.estadoActual()
    }

    companion object {
        const val MENSAJE_CARGA_INICIAL = "Cargando datos..."
        const val MENSAJE_RESUMEN = "Generando resumen..."
    }
}
