package cl.duoc.pizzeriaapp.service

import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.Pizza
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.model.RETIRO_EN_LOCAL
import cl.duoc.pizzeriaapp.utils.formatearPesos
import cl.duoc.pizzeriaapp.utils.validarCorreo
import cl.duoc.pizzeriaapp.utils.validarTelefono

// Registro de clientes y catálogo de productos de una jornada, las demostraciones no afectan la gestión de pedidos
class Registro {

    // Set: un cliente repetido no se agrega dos veces
    private val clientes = mutableSetOf<Cliente>()

    // Correlativo del próximo cliente: solo avanza cuando se registra un cliente nuevo
    private var siguienteIdCliente = 1

    // LinkedHashSet: mantiene el orden del menú y no admite productos duplicados
    private val catalogo = linkedSetOf<Producto>()

    // Registra un cliente validando sus datos; los campos vacíos o nulos toman valores por defecto
    // Si ya existe un cliente igual (mismo nombre y correo) se retorna el registro existente
    fun registrarCliente(nombre: String?, telefono: String?, correo: String?, direccion: String?): Cliente {
        // Normaliza el nombre: quita espacios extra y capitaliza cada palabra
        val nombreFinal = nombre?.takeIf { it.isNotBlank() }
            ?.trim()
            ?.split(" ")
            ?.filter { it.isNotBlank() }
            ?.joinToString(" ") { palabra -> palabra.lowercase().replaceFirstChar { it.uppercase() } }
            ?: "Cliente sin nombre"
        val direccionFinal = direccion?.takeIf { it.isNotBlank() }?.trim() ?: RETIRO_EN_LOCAL
        val cliente = Cliente(nombreFinal, validarTelefono(telefono), validarCorreo(correo), direccionFinal, siguienteIdCliente)

        // add retorna false si el Set ya contiene un cliente igual: se retorna el existente (con su id original)
        if (!clientes.add(cliente)) {
            println("  Cliente duplicado: ${cliente.nombre} (${cliente.correo}) ya está registrado. Se usa el registro existente.")
            return clientes.first { it == cliente }
        }
        siguienteIdCliente++
        return cliente
    }

    // Agrega un producto al catálogo; retorna false si ya existe (mismo nombre y categoría)
    fun agregarAlCatalogo(producto: Producto): Boolean {
        val agregado = catalogo.add(producto)
        if (!agregado) {
            println("  Producto duplicado: ${producto.nombre} (${producto.categoria.descripcion}) ya existe en el catálogo.")
        }
        return agregado
    }

    fun obtenerCatalogo(): List<Producto> = catalogo.toList()

    // mutableSetOf crea un LinkedHashSet: conserva el orden de registro (el último es el más reciente)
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