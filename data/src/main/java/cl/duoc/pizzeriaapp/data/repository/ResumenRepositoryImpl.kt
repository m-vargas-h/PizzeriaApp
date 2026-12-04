package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.app.Jornada
import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.data.FuenteDatosPizzeria

class ResumenRepositoryImpl(private val fuente: FuenteDatosPizzeria) : ResumenRepository {

    override suspend fun cargarDatosIniciales(): EstadoPizzeria =
        fuente.ejecutar(DEMORA_CARGA_INICIAL_MS) { it.aEstado() }

    override suspend fun generarResumen(): EstadoPizzeria =
        fuente.ejecutar(DEMORA_RESUMEN_MS) { it.aEstado() }

    override fun estadoActual(): EstadoPizzeria = fuente.leer { it.aEstado() }

    // Fotografía de la jornada en listas de solo lectura
    private fun Jornada.aEstado() = EstadoPizzeria(
        catalogo = registro.obtenerCatalogo(),
        pedidos = pedidosDelDia().toList(),
        clientes = registro.obtenerClientes(),
        repartidores = repartidores
    )

    companion object {
        private const val DEMORA_CARGA_INICIAL_MS = 1500L
        private const val DEMORA_RESUMEN_MS = 800L
    }
}
