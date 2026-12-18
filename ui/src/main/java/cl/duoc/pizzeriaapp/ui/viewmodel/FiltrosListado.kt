package cl.duoc.pizzeriaapp.ui.viewmodel

import cl.duoc.pizzeriaapp.model.CategoriaProducto
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.Repartidor
import cl.duoc.pizzeriaapp.model.TipoEntrega
import cl.duoc.pizzeriaapp.model.Usuario
import java.time.LocalDate

// Búsqueda, filtros y orden de los listados (Pedidos, Clientes y Productos)
// Funciones puras: reciben la lista completa y el filtro, y devuelven la lista a mostrar
// El filtro vive en el ViewModel (se conserva al rotar) y la vista solo lo muestra y lo cambia
// Conjunto vacío en un filtro = sin restricción (se muestran todos)

// ---------- Pedidos ----------

enum class OrdenPedidos(val descripcion: String) {
    NUMERO("N° de pedido"),
    RECIENTES("Más recientes"),
    TOTAL_MAYOR("Mayor total"),
    TOTAL_MENOR("Menor total"),
    CLIENTE("Cliente (A-Z)")
}

// Rango de fechas del pedido, contado hacia atrás desde hoy (incluye el día de hoy)
enum class RangoFecha(val descripcion: String, val diasAtras: Long?) {
    TODAS("Todas las fechas", null),
    HOY("Hoy", 0),
    SEMANA("Últimos 7 días", 6),
    MES("Últimos 30 días", 29),
    TRIMESTRE("Últimos 90 días", 89);

    fun incluye(fecha: LocalDate, hoy: LocalDate): Boolean =
        diasAtras == null || (!fecha.isBefore(hoy.minusDays(diasAtras)) && !fecha.isAfter(hoy))
}

// Opción del filtro de repartidor para los pedidos que aún no tienen uno
const val SIN_REPARTIDOR = "Sin asignar"

// Filtros avanzados: texto, estados, tipo de entrega, rango de fechas y repartidor se combinan entre sí
data class FiltroPedidos(
    val texto: String = "",
    val estados: Set<EstadoPedido> = emptySet(),
    val entregas: Set<TipoEntrega> = emptySet(),
    val rango: RangoFecha = RangoFecha.TODAS,
    val repartidores: Set<String> = emptySet(),
    val orden: OrdenPedidos = OrdenPedidos.NUMERO
) {
    // El orden no cuenta: no oculta pedidos
    val activo: Boolean
        get() = texto.isNotBlank() || estados.isNotEmpty() || entregas.isNotEmpty() ||
            rango != RangoFecha.TODAS || repartidores.isNotEmpty()

    // Filtros del panel "Más filtros" (para mostrar cuántos hay activos aunque el panel esté cerrado)
    val avanzadosActivos: Int
        get() = listOf(entregas.isNotEmpty(), rango != RangoFecha.TODAS, repartidores.isNotEmpty()).count { it }

    fun limpio(): FiltroPedidos = FiltroPedidos(orden = orden)
}

// Estados que se ofrecen como filtro (Pendiente dura un instante: el inventario lo acepta o rechaza al crearlo)
val ESTADOS_FILTRABLES: List<EstadoPedido> = EstadoPedido.entries.filter { it != EstadoPedido.PENDIENTE }

// Texto: n° de pedido (con o sin #), nombre del cliente o productos (ej. "familiar", "pepperoni")
// hoy: referencia del rango de fechas (inyectable en las pruebas)
fun filtrarPedidos(pedidos: List<Pedido>, filtro: FiltroPedidos, hoy: LocalDate = LocalDate.now()): List<Pedido> {
    val texto = filtro.texto.trim().removePrefix("#")
    val filtrados = pedidos.filter { pedido ->
        (filtro.estados.isEmpty() || pedido.estado in filtro.estados) &&
            (filtro.entregas.isEmpty() || pedido.tipoEntrega in filtro.entregas) &&
            filtro.rango.incluye(pedido.fecha, hoy) &&
            (filtro.repartidores.isEmpty() || (pedido.repartidor?.nombre ?: SIN_REPARTIDOR) in filtro.repartidores) &&
            (texto.isEmpty() ||
                pedido.idPedido.toString().contains(texto) ||
                pedido.cliente.nombre.contains(texto, ignoreCase = true) ||
                pedido.detalleProductos().contains(texto, ignoreCase = true))
    }
    return when (filtro.orden) {
        OrdenPedidos.NUMERO -> filtrados.sortedBy { it.idPedido }
        OrdenPedidos.RECIENTES -> filtrados.sortedByDescending { it.idPedido }
        OrdenPedidos.TOTAL_MAYOR -> filtrados.sortedByDescending { it.total }
        OrdenPedidos.TOTAL_MENOR -> filtrados.sortedBy { it.total }
        OrdenPedidos.CLIENTE -> filtrados.sortedBy { it.cliente.nombre.lowercase() }
    }
}

// ---------- Clientes y repartidores ----------

enum class TipoUsuario(val descripcion: String) {
    CLIENTES("Clientes"),
    REPARTIDORES("Repartidores")
}

enum class OrdenUsuarios(val descripcion: String) {
    REGISTRO("Orden de registro"),
    NOMBRE_AZ("Nombre (A-Z)"),
    NOMBRE_ZA("Nombre (Z-A)")
}

data class FiltroUsuarios(
    val texto: String = "",
    val tipos: Set<TipoUsuario> = emptySet(),
    val orden: OrdenUsuarios = OrdenUsuarios.REGISTRO
) {
    val activo: Boolean get() = texto.isNotBlank() || tipos.isNotEmpty()

    fun limpio(): FiltroUsuarios = FiltroUsuarios(orden = orden)
}

private fun Usuario.tipo(): TipoUsuario = if (this is Repartidor) TipoUsuario.REPARTIDORES else TipoUsuario.CLIENTES

// Texto: nombre, teléfono o correo; en los clientes también dirección y preferencias de compra
fun filtrarUsuarios(usuarios: List<Usuario>, filtro: FiltroUsuarios): List<Usuario> {
    val texto = filtro.texto.trim()
    val filtrados = usuarios.filter { usuario ->
        (filtro.tipos.isEmpty() || usuario.tipo() in filtro.tipos) &&
            (texto.isEmpty() ||
                listOfNotNull(
                    usuario.nombre,
                    usuario.telefono,
                    usuario.correo,
                    (usuario as? Cliente)?.direccion,
                    (usuario as? Cliente)?.preferencias
                ).any { it.contains(texto, ignoreCase = true) })
    }
    return when (filtro.orden) {
        OrdenUsuarios.REGISTRO -> filtrados
        OrdenUsuarios.NOMBRE_AZ -> filtrados.sortedBy { it.nombre.lowercase() }
        OrdenUsuarios.NOMBRE_ZA -> filtrados.sortedByDescending { it.nombre.lowercase() }
    }
}

// ---------- Productos ----------

enum class OrdenProductos(val descripcion: String) {
    MENU("Orden del menú"),
    PRECIO_MENOR("Menor precio"),
    PRECIO_MAYOR("Mayor precio"),
    NOMBRE("Nombre (A-Z)")
}

data class FiltroProductos(
    val texto: String = "",
    val categorias: Set<CategoriaProducto> = emptySet(),
    val soloPromocion: Boolean = false,
    val orden: OrdenProductos = OrdenProductos.MENU
) {
    val activo: Boolean get() = texto.isNotBlank() || categorias.isNotEmpty() || soloPromocion

    fun limpio(): FiltroProductos = FiltroProductos(orden = orden)
}

fun filtrarProductos(productos: List<ProductoConsulta>, filtro: FiltroProductos): List<ProductoConsulta> {
    val texto = filtro.texto.trim()
    val filtrados = productos.filter { item ->
        (filtro.categorias.isEmpty() || item.producto.categoria in filtro.categorias) &&
            (!filtro.soloPromocion || item.aplicaPromocion) &&
            (texto.isEmpty() || item.producto.nombre.contains(texto, ignoreCase = true))
    }
    return when (filtro.orden) {
        OrdenProductos.MENU -> filtrados
        OrdenProductos.PRECIO_MENOR -> filtrados.sortedBy { it.producto.precio }
        OrdenProductos.PRECIO_MAYOR -> filtrados.sortedByDescending { it.producto.precio }
        OrdenProductos.NOMBRE -> filtrados.sortedBy { it.producto.nombre.lowercase() }
    }
}

// Organización por categorías: grupos en el orden de CategoriaProducto, conservando el orden elegido dentro de cada uno
fun agruparPorCategoria(productos: List<ProductoConsulta>): List<Pair<CategoriaProducto, List<ProductoConsulta>>> {
    val grupos = productos.groupBy { it.producto.categoria }
    return CategoriaProducto.entries.mapNotNull { categoria -> grupos[categoria]?.let { categoria to it } }
}

// Alterna una opción de un filtro de selección múltiple (chips)
fun <T> Set<T>.alternar(opcion: T): Set<T> = if (opcion in this) this - opcion else this + opcion
