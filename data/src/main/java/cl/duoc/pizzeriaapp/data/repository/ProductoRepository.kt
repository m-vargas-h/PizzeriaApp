package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.model.Producto

// Contrato de consulta del catálogo de productos
interface ProductoRepository {

    suspend fun obtenerCatalogo(): List<Producto>
}
