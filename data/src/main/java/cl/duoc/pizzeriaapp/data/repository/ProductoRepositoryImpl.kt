package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.data.FuenteDatosPizzeria
import cl.duoc.pizzeriaapp.model.Producto

class ProductoRepositoryImpl(private val fuente: FuenteDatosPizzeria) : ProductoRepository {

    override suspend fun obtenerCatalogo(): List<Producto> =
        fuente.ejecutar(DEMORA_CATALOGO_MS) { it.registro.obtenerCatalogo() }

    companion object {
        private const val DEMORA_CATALOGO_MS = 500L
    }
}
