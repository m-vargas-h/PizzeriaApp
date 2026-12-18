package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.data.FuenteDatosPizzeria
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.ResultadoOperacion

// Implementación sobre la jornada local; mañana podría ser una API sin cambiar los ViewModels
class ClienteRepositoryImpl(private val fuente: FuenteDatosPizzeria) : ClienteRepository {

    override suspend fun registrarCliente(
        nombre: String,
        telefono: String,
        correo: String,
        direccion: String,
        preferencias: String
    ): Cliente =
        fuente.ejecutar(DEMORA_REGISTRO_MS) {
            it.registro.registrarCliente(nombre, telefono, correo, direccion, preferencias)
        }

    override suspend fun obtenerClientes(): List<Cliente> =
        fuente.ejecutar(0L) { it.registro.obtenerClientes() }

    override suspend fun actualizarCliente(
        idCliente: Int,
        nombre: String,
        telefono: String,
        correo: String,
        direccion: String,
        preferencias: String
    ): ResultadoOperacion =
        fuente.ejecutar(DEMORA_REGISTRO_MS) {
            it.registro.actualizarCliente(idCliente, nombre, telefono, correo, direccion, preferencias)
        }

    override suspend fun eliminarCliente(idCliente: Int): ResultadoOperacion =
        fuente.ejecutar(DEMORA_REGISTRO_MS) { it.eliminarCliente(idCliente) }

    companion object {
        private const val DEMORA_REGISTRO_MS = 600L
    }
}
