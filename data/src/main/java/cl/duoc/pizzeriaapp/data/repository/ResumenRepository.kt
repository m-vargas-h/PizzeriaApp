package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import kotlinx.coroutines.flow.StateFlow

// Contrato del resumen de la jornada (totales, último cliente, listas para las pantallas)
interface ResumenRepository {

    // Estado observable de la jornada: se actualiza solo después de cada operación (null hasta la primera carga)
    val estado: StateFlow<EstadoPizzeria?>

    suspend fun cargarDatosIniciales(): EstadoPizzeria

    // Recalcula el resumen con una demora simulada (muestra el indicador de progreso)
    suspend fun generarResumen(): EstadoPizzeria
}
