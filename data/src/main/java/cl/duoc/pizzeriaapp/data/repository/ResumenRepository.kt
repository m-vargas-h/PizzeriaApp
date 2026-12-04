package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.data.EstadoPizzeria

// Contrato del resumen de la jornada (totales, último cliente, listas para las pantallas)
interface ResumenRepository {

    suspend fun cargarDatosIniciales(): EstadoPizzeria

    // Recalcula el resumen con una demora simulada (muestra el indicador de progreso)
    suspend fun generarResumen(): EstadoPizzeria

    // Estado actual sin demora, para refrescar la UI justo después de registrar o crear algo
    fun estadoActual(): EstadoPizzeria
}
