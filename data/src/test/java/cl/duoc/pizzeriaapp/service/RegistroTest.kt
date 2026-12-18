package cl.duoc.pizzeriaapp.service

import cl.duoc.pizzeriaapp.model.RETIRO_EN_LOCAL
import cl.duoc.pizzeriaapp.model.ResultadoOperacion
import cl.duoc.pizzeriaapp.utils.CORREO_POR_DEFECTO
import cl.duoc.pizzeriaapp.utils.TELEFONO_POR_DEFECTO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

// Registro de clientes: normalización y validación de datos
class RegistroTest {

    @Test
    fun `normaliza nombre telefono y correo`() {
        val cliente = Registro().registrarCliente("  juan   PÉREZ ", "+56 9 8765 4321", "Juan@Mail.COM", "Av. Central 123")
        assertEquals("Juan Pérez", cliente.nombre)
        assertEquals("+56 9 87654321", cliente.telefono)
        assertEquals("juan@mail.com", cliente.correo)
    }

    @Test
    fun `datos invalidos toman valores por defecto`() {
        val cliente = Registro().registrarCliente("Sofía Díaz", "12345", "sofia@mail", "Pasaje 7 #89")
        assertEquals(TELEFONO_POR_DEFECTO, cliente.telefono)
        assertEquals(CORREO_POR_DEFECTO, cliente.correo)
    }

    @Test
    fun `sin direccion queda como retiro en local`() {
        val cliente = Registro().registrarCliente("Pedro Rojas", "87651234", "pedro@correo.cl", "  ")
        assertEquals(RETIRO_EN_LOCAL, cliente.direccion)
    }

    @Test
    fun `un cliente duplicado no se registra dos veces`() {
        val registro = Registro()
        val original = registro.registrarCliente("Ana Soto", "912345678", "ana@mail.cl", "Los Aromos 456")
        val repetido = registro.registrarCliente("ANA SOTO", "987654321", "ana@mail.cl", "Otra dirección")
        assertSame(original, repetido)
        assertEquals(1, registro.obtenerClientes().size)
    }

    @Test
    fun `obtenerClientes conserva el orden de registro`() {
        val registro = Registro()
        registro.registrarCliente("Ana Soto", "912345678", "ana@mail.cl", null)
        registro.registrarCliente("Luis Mora", "987654321", "luis@mail.cl", null)
        assertEquals(listOf("Ana Soto", "Luis Mora"), registro.obtenerClientes().map { it.nombre })
    }

    // --- Identificador único (retroalimentación semana 7) ---

    @Test
    fun `cada cliente nuevo recibe un id correlativo`() {
        val registro = Registro()
        val primero = registro.registrarCliente("Ana Soto", "912345678", "ana@mail.cl", "Los Aromos 456")
        val segundo = registro.registrarCliente("Pedro Rojas", "87651234", "pedro@correo.cl", null)
        assertEquals(1, primero.id)
        assertEquals(2, segundo.id)
    }

    @Test
    fun `un cliente duplicado conserva su id y no consume el siguiente`() {
        val registro = Registro()
        val original = registro.registrarCliente("Ana Soto", "912345678", "ana@mail.cl", "Los Aromos 456")
        val repetido = registro.registrarCliente("ANA SOTO", "987654321", "ana@mail.cl", "Otra dirección")
        val nuevo = registro.registrarCliente("Pedro Rojas", "87651234", "pedro@correo.cl", null)
        assertEquals(original.id, repetido.id)
        assertEquals(2, nuevo.id)
    }

    // --- Actualización y eliminación (EFT) ---

    @Test
    fun `actualizar un cliente modifica el mismo registro con las validaciones del registro`() {
        val registro = Registro()
        val cliente = registro.registrarCliente("Ana Soto", "912345678", "ana@mail.cl", "Los Aromos 456")

        val resultado = registro.actualizarCliente(cliente.id, "ana  maría soto", "987654321", "ana@mail.cl", "", "Sin cebolla")

        assertEquals(ResultadoOperacion.EXITOSA, resultado)
        // Mismo objeto: los pedidos que lo referencian ven los datos nuevos
        assertEquals("Ana María Soto", cliente.nombre)
        assertEquals("+56 9 87654321", cliente.telefono)
        assertEquals(RETIRO_EN_LOCAL, cliente.direccion)
        assertEquals("Sin cebolla", cliente.preferencias)
    }

    @Test
    fun `no se puede actualizar con el nombre y correo de otro cliente`() {
        val registro = Registro()
        registro.registrarCliente("Ana Soto", "912345678", "ana@mail.cl", null)
        val luis = registro.registrarCliente("Luis Mora", "987654321", "luis@mail.cl", null)

        assertEquals(ResultadoOperacion.DUPLICADO, registro.actualizarCliente(luis.id, "Ana Soto", "", "ana@mail.cl", "", ""))
        assertEquals("Luis Mora", luis.nombre)
    }

    @Test
    fun `actualizar un id inexistente informa que no se encontro`() {
        assertEquals(ResultadoOperacion.NO_ENCONTRADO, Registro().actualizarCliente(99, "X", "", "", "", ""))
    }

    @Test
    fun `eliminar quita al cliente y no reutiliza su id`() {
        val registro = Registro()
        val ana = registro.registrarCliente("Ana Soto", "912345678", "ana@mail.cl", null)

        assertTrue(registro.eliminarCliente(ana.id))
        assertTrue(registro.obtenerClientes().isEmpty())
        assertEquals(2, registro.registrarCliente("Luis Mora", "987654321", "luis@mail.cl", null).id)
    }
}
