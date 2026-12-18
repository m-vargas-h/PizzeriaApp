package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.data.FuenteDatosPizzeria
import kotlinx.coroutines.flow.StateFlow

class ResumenRepositoryImpl(private val fuente: FuenteDatosPizzeria) : ResumenRepository {

    // El mismo StateFlow de la fuente: lo que cambie otro repositorio se ve aquí
    override val estado: StateFlow<EstadoPizzeria?> = fuente.estado

    override suspend fun cargarDatosIniciales(): EstadoPizzeria = refrescar(DEMORA_CARGA_INICIAL_MS)

    override suspend fun generarResumen(): EstadoPizzeria = refrescar(DEMORA_RESUMEN_MS)

    // La fuente publica el estado al terminar la operación; se devuelve esa fotografía
    private suspend fun refrescar(demoraMs: Long): EstadoPizzeria {
        fuente.ejecutar(demoraMs) { }
        return checkNotNull(fuente.estado.value)
    }

    companion object {
        private const val DEMORA_CARGA_INICIAL_MS = 1500L
        private const val DEMORA_RESUMEN_MS = 800L
    }
}
