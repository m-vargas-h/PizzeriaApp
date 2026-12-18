package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.ResultadoOperacion

// Contrato de acceso a clientes: el ViewModel depende de esta interfaz, no de la implementación (DIP)
interface ClienteRepository {

    // Registro valida teléfono y correo (asigna valores por defecto si no son válidos)
    // Si el cliente ya existe (mismo nombre y correo) retorna el registro existente
    suspend fun registrarCliente(
        nombre: String,
        telefono: String,
        correo: String,
        direccion: String,
        preferencias: String = ""
    ): Cliente

    suspend fun obtenerClientes(): List<Cliente>

    // Mismas validaciones del registro; DUPLICADO si el nombre y correo ya son de otro cliente
    suspend fun actualizarCliente(
        idCliente: Int,
        nombre: String,
        telefono: String,
        correo: String,
        direccion: String,
        preferencias: String
    ): ResultadoOperacion

    // CON_PEDIDOS_ACTIVOS si el cliente tiene pedidos sin finalizar
    suspend fun eliminarCliente(idCliente: Int): ResultadoOperacion
}
