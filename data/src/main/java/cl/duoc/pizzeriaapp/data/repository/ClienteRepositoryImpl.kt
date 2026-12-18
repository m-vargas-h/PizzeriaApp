package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.data.FuenteDatosPizzeria
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.ResultadoOperacion
import cl.duoc.pizzeriaapp.model.TipoEvento

// Implementación sobre la jornada local; mañana podría ser una API sin cambiar los ViewModels
// Registrar, actualizar y eliminar quedan en el historial de la jornada
class ClienteRepositoryImpl(private val fuente: FuenteDatosPizzeria) : ClienteRepository {

    override suspend fun registrarCliente(
        nombre: String,
        telefono: String,
        correo: String,
        direccion: String,
        preferencias: String
    ): Cliente =
        fuente.ejecutar(DEMORA_REGISTRO_MS) { jornada ->
            val antes = jornada.registro.obtenerClientes().size
            jornada.registro.registrarCliente(nombre, telefono, correo, direccion, preferencias).also { cliente ->
                // Un cliente duplicado retorna el registro existente: no es una actividad nueva
                if (jornada.registro.obtenerClientes().size > antes) {
                    jornada.actividades.registrarCliente(TipoEvento.CLIENTE_REGISTRADO, cliente, fuente.responsable())
                }
            }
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
        fuente.ejecutar(DEMORA_REGISTRO_MS) { jornada ->
            jornada.registro.actualizarCliente(idCliente, nombre, telefono, correo, direccion, preferencias).also { resultado ->
                val cliente = jornada.registro.buscarCliente(idCliente)
                if (resultado == ResultadoOperacion.EXITOSA && cliente != null) {
                    jornada.actividades.registrarCliente(TipoEvento.CLIENTE_ACTUALIZADO, cliente, fuente.responsable())
                }
            }
        }

    override suspend fun eliminarCliente(idCliente: Int): ResultadoOperacion =
        fuente.ejecutar(DEMORA_REGISTRO_MS) { jornada ->
            val cliente = jornada.registro.buscarCliente(idCliente)
            jornada.eliminarCliente(idCliente).also { resultado ->
                if (resultado == ResultadoOperacion.EXITOSA && cliente != null) {
                    jornada.actividades.registrarCliente(TipoEvento.CLIENTE_ELIMINADO, cliente, fuente.responsable())
                }
            }
        }

    companion object {
        private const val DEMORA_REGISTRO_MS = 600L
    }
}
