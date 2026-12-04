package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.model.Cliente

// Contrato de acceso a clientes: el ViewModel depende de esta interfaz, no de la implementación (DIP)
interface ClienteRepository {

    // Registro valida teléfono y correo (asigna valores por defecto si no son válidos)
    // Si el cliente ya existe (mismo nombre y correo) retorna el registro existente
    suspend fun registrarCliente(nombre: String, telefono: String, correo: String, direccion: String): Cliente

    suspend fun obtenerClientes(): List<Cliente>
}
