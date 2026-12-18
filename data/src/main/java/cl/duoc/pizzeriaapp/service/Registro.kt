package cl.duoc.pizzeriaapp.service

import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.Pizza
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.model.RETIRO_EN_LOCAL
import cl.duoc.pizzeriaapp.model.ResultadoOperacion
import cl.duoc.pizzeriaapp.utils.formatearPesos
import cl.duoc.pizzeriaapp.utils.validarCorreo
import cl.duoc.pizzeriaapp.utils.validarTelefono

// Registro de clientes y catálogo de productos de una jornada, las demostraciones no afectan la gestión de pedidos
class Registro {

    // Lista en orden de registro: un cliente repetido (mismo nombre y correo) no se agrega dos veces
    // No se usa un Set porque los datos del cliente se pueden editar, y en un HashSet
    // un elemento que cambia su hashCode después de agregarse ya no se encuentra
    private val clientes = mutableListOf<Cliente>()

    // Correlativo del próximo cliente: solo avanza cuando se registra un cliente nuevo
    private var siguienteIdCliente = 1

    // LinkedHashSet: mantiene el orden del menú y no admite productos duplicados
    private val catalogo = linkedSetOf<Producto>()

    // Registra un cliente validando sus datos; los campos vacíos o nulos toman valores por defecto
    // Si ya existe un cliente igual (mismo nombre y correo) se retorna el registro existente
    fun registrarCliente(
        nombre: String?,
        telefono: String?,
        correo: String?,
        direccion: String?,
        preferencias: String? = null
    ): Cliente {
        val cliente = Cliente(
            normalizarNombre(nombre), validarTelefono(telefono), validarCorreo(correo),
            normalizarDireccion(direccion), siguienteIdCliente, preferencias.orEmpty().trim()
        )

        // Cliente igual ya registrado (equals: mismo nombre y correo): se retorna el existente (con su id original)
        clientes.find { it == cliente }?.let { existente ->
            println("  Cliente duplicado: ${cliente.nombre} (${cliente.correo}) ya está registrado. Se usa el registro existente.")
            return existente
        }
        clientes.add(cliente)
        siguienteIdCliente++
        return cliente
    }

    // Actualiza los datos de un cliente con las mismas validaciones del registro
    // DUPLICADO: el nombre y correo nuevos ya pertenecen a otro cliente
    fun actualizarCliente(
        idCliente: Int,
        nombre: String?,
        telefono: String?,
        correo: String?,
        direccion: String?,
        preferencias: String?
    ): ResultadoOperacion {
        val cliente = buscarCliente(idCliente) ?: return ResultadoOperacion.NO_ENCONTRADO
        val nombreFinal = normalizarNombre(nombre)
        val correoFinal = validarCorreo(correo)
        val duplicado = clientes.any {
            it.id != idCliente && it.nombre.equals(nombreFinal, ignoreCase = true) && it.correo == correoFinal
        }
        if (duplicado) return ResultadoOperacion.DUPLICADO

        cliente.actualizarDatos(
            nombreFinal, validarTelefono(telefono), correoFinal,
            normalizarDireccion(direccion), preferencias.orEmpty().trim()
        )
        return ResultadoOperacion.EXITOSA
    }

    // Quita el cliente del registro (las reglas sobre sus pedidos las revisa Jornada antes de llamar)
    fun eliminarCliente(idCliente: Int): Boolean = clientes.removeAll { it.id == idCliente }

    fun buscarCliente(idCliente: Int): Cliente? = clientes.find { it.id == idCliente }

    // Normaliza el nombre: quita espacios extra y capitaliza cada palabra
    private fun normalizarNombre(nombre: String?): String =
        nombre?.takeIf { it.isNotBlank() }
            ?.trim()
            ?.split(" ")
            ?.filter { it.isNotBlank() }
            ?.joinToString(" ") { palabra -> palabra.lowercase().replaceFirstChar { it.uppercase() } }
            ?: "Cliente sin nombre"

    private fun normalizarDireccion(direccion: String?): String =
        direccion?.takeIf { it.isNotBlank() }?.trim() ?: RETIRO_EN_LOCAL

    // Agrega un producto al catálogo; retorna false si ya existe (mismo nombre y categoría)
    fun agregarAlCatalogo(producto: Producto): Boolean {
        val agregado = catalogo.add(producto)
        if (!agregado) {
            println("  Producto duplicado: ${producto.nombre} (${producto.categoria.descripcion}) ya existe en el catálogo.")
        }
        return agregado
    }

    fun obtenerCatalogo(): List<Producto> = catalogo.toList()

    // Conserva el orden de registro (el último es el más reciente)
    fun obtenerClientes(): List<Cliente> = clientes.toList()

    // Registra una pizza nueva a partir del precio ingresado como texto
    // Un solo catch: NumberFormatException (precio no numérico) es subclase de IllegalArgumentException (precio <= 0)
    fun registrarProducto(nombre: String, precioTexto: String, ingredientes: Map<String, Int>): Producto? =
        try {
            val pizza = Pizza(nombre, precioTexto.trim().toLong(), ingredientes)
            if (agregarAlCatalogo(pizza)) {
                println("  Producto registrado: ${pizza.nombre} (${formatearPesos(pizza.precio)})")
                pizza
            } else {
                null
            }
        } catch (e: IllegalArgumentException) {
            if (e is NumberFormatException) println("  Error: el precio \"$precioTexto\" de $nombre no es un número válido. Corrija el dato.")
            else println("  Error: ${e.message}")
            null
        }
}

// Reabastece un ingrediente
fun registrarReabastecimiento(inventario: Inventario, ingrediente: String, cantidadTexto: String) {
    try {
        val cantidad = cantidadTexto.trim().toInt()
        inventario.reabastecer(ingrediente, cantidad)
        println("  Se agregaron $cantidad de $ingrediente.")
    } catch (e: IllegalArgumentException) {
        // NumberFormatException es subclase de IllegalArgumentException: se distingue con is
        if (e is NumberFormatException) println("  Error: la cantidad \"$cantidadTexto\" no es un número. Ingrese un entero positivo.")
        else println("  Error: ${e.message}")
    } finally {
        // finally se ejecuta siempre, haya o no error
        println("  Stock actual de $ingrediente: ${inventario.cantidadDisponible(ingrediente)}")
    }
}