package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.data.FuenteDatosPizzeria
import cl.duoc.pizzeriaapp.model.Cliente

// Implementación sobre la jornada local; mañana podría ser una API sin cambiar los ViewModels
class ClienteRepositoryImpl(private val fuente: FuenteDatosPizzeria) : ClienteRepository {

    override suspend fun registrarCliente(nombre: String, telefono: String, correo: String, direccion: String): Cliente =
        fuente.ejecutar(DEMORA_REGISTRO_MS) { it.registro.registrarCliente(nombre, telefono, correo, direccion) }

    override suspend fun obtenerClientes(): List<Cliente> =
        fuente.ejecutar(0L) { it.registro.obtenerClientes() }

    companion object {
        private const val DEMORA_REGISTRO_MS = 600L
    }
}
