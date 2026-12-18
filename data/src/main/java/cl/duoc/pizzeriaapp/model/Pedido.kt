package cl.duoc.pizzeriaapp.model

import java.time.LocalDate
import java.time.LocalTime
import cl.duoc.pizzeriaapp.utils.formatearHora
import cl.duoc.pizzeriaapp.utils.aplicarPorcentaje
import cl.duoc.pizzeriaapp.utils.dividirRedondeado
import cl.duoc.pizzeriaapp.annotations.esPromocionable

// Pedido con varios productos; los precios ya incluyen IVA
// tipoEntrega y horaEntrega: preferencias de entrega (horaEntrega null = lo antes posible)
class Pedido(
    val idPedido: Long,
    val cliente: Cliente,
    val items: List<ItemPedido>,
    notas: String? = null,                    // opcional
    val fecha: LocalDate = LocalDate.now(),   // define si aplica la promoción
    tipoEntrega: TipoEntrega = TipoEntrega.porDefecto(cliente),
    horaEntrega: LocalTime? = null
) {
    init {
        require(tipoEntrega == TipoEntrega.RETIRO || !cliente.esRetiroEnLocal()) {
            "${cliente.nombre} no tiene dirección registrada: el pedido solo puede retirarse en el local."
        }
    }

    // Datos de entrega editables mientras el pedido no sale a reparto (actualizarEntrega)
    var notas: String? = notas
        private set
    var tipoEntrega: TipoEntrega = tipoEntrega
        private set
    var horaEntrega: LocalTime? = horaEntrega
        private set

    // El estado solo cambia mediante cambiarEstado()
    var estado: EstadoPedido = EstadoPedido.PENDIENTE
        private set

    // El repartidor solo se asigna mediante asignarRepartidor() (null hasta entonces)
    var repartidor: Repartidor? = null
        private set

    // Se asigna una sola vez y solo si el pedido está Listo; el pedido pasa a En camino
    fun asignarRepartidor(nuevo: Repartidor): Boolean {
        if (repartidor != null || estado != EstadoPedido.LISTO) return false
        repartidor = nuevo
        return cambiarEstado(EstadoPedido.EN_CAMINO)
    }

    // Acciones del listado de pedidos: qué botones se habilitan según el estado
    // Se puede avanzar mientras el pedido está en preparación, listo o en camino
    val puedeAvanzar: Boolean
        get() = estado in ESTADOS_AVANZABLES

    // Solo se cancela antes de salir a reparto: un pedido en camino o finalizado ya no se cancela
    val puedeCancelarse: Boolean
        get() = estado in ESTADOS_CANCELABLES

    // La entrega se edita con las mismas reglas que la cancelación: antes de salir a reparto
    val puedeEditarseEntrega: Boolean
        get() = estado in ESTADOS_CANCELABLES

    // Solo se eliminan del registro los pedidos cancelados o rechazados; los entregados quedan como historial
    val puedeEliminarse: Boolean
        get() = estado == EstadoPedido.CANCELADO || estado == EstadoPedido.RECHAZADO

    fun esRetiroEnLocal(): Boolean = tipoEntrega == TipoEntrega.RETIRO

    fun actualizarEntrega(tipo: TipoEntrega, hora: LocalTime?, nuevasNotas: String?): ResultadoOperacion {
        if (!puedeEditarseEntrega) return ResultadoOperacion.NO_EDITABLE
        if (tipo == TipoEntrega.DESPACHO && cliente.esRetiroEnLocal()) return ResultadoOperacion.SIN_DIRECCION
        tipoEntrega = tipo
        horaEntrega = hora
        notas = nuevasNotas?.takeIf { it.isNotBlank() }
        return ResultadoOperacion.EXITOSA
    }

    // Textos para listados, confirmación y para compartir
    fun detalleProductos(): String = items.joinToString(", ") { it.descripcion() }

    fun descripcionEntrega(): String =
        "${tipoEntrega.descripcion} · " + (horaEntrega?.let { "a las ${formatearHora(it)}" } ?: "lo antes posible")

    fun cancelar(): Boolean {
        if (!puedeCancelarse) {
            println("El pedido #$idPedido no se puede cancelar (estado: ${estado.descripcion}).")
            return false
        }
        estado = EstadoPedido.CANCELADO
        return true
    }

    // Si no hay notas (null o vacías) se muestra "Sin notas"
    fun notasParaMostrar(): String = notas?.takeIf { it.isNotBlank() } ?: "Sin notas"

    // Solo cuenta pizzas (incluidas las de un combo); bebidas e ingredientes no suman
    fun cantidadPizzas(): Int = items.sumOf { it.cantidad * it.producto.pizzasIncluidas() }

    // Anotaciones: productos del pedido marcados con @Promocionable (detectados con reflection)
    fun productosPromocionables(): List<Producto> =
        items.map { it.producto }.filter { esPromocionable(it) }.distinct()

    // Range: la promoción vigente en la fecha del pedido, si tiene al menos un producto promocionable
    // Se calcula al crear el pedido (items y fecha no cambian)
    val promocion: Promocion? =
        PeriodoPromocion.vigente(fecha)?.takeIf { productosPromocionables().isNotEmpty() }

    fun aplicaPromocion(): Boolean = promocion != null

    // Montos en pesos enteros (Long). items y fecha no cambian, así que se calculan una sola vez
    // al crear el pedido y se reutilizan en descuentos, IVA, total y resúmenes
    val subtotal: Long = items.sumOf { it.subtotal() }

    // 10% de descuento si el pedido supera 3 pizzas
    val descuento: Long =
        if (cantidadPizzas() > MINIMO_PIZZAS_DESCUENTO) aplicarPorcentaje(subtotal, PORCENTAJE_DESCUENTO) else 0L

    // Promoción sobre el total después del descuento por cantidad (el porcentaje depende de la promoción)
    val descuentoPromocion: Long =
        promocion?.let { aplicarPorcentaje(subtotal - descuento, it.porcentaje) } ?: 0L

    // Total final (IVA incluido)
    val total: Long = subtotal - descuento - descuentoPromocion

    // Desglose del IVA contenido en el total
    val neto: Long = dividirRedondeado(total * 100, (100 + PORCENTAJE_IVA).toLong())
    val iva: Long = total - neto

    // Operator overloading (+): combina dos pedidos del mismo cliente en uno nuevo
    // Suma las cantidades de productos iguales (equals/hashCode de Producto) y recalcula el total con descuentos
    operator fun plus(otro: Pedido): Pedido {
        require(cliente == otro.cliente) {
            "Solo se pueden combinar pedidos del mismo cliente (${cliente.nombre} / ${otro.cliente.nombre})."
        }
        // Se suman las líneas del mismo producto con el mismo tamaño y extras
        val itemsCombinados = (items + otro.items)
            .groupBy { Triple(it.producto, it.tamano, it.extras) }
            .map { (clave, lineas) -> ItemPedido(clave.first, lineas.sumOf { it.cantidad }, clave.second, clave.third) }
        val notasCombinadas = listOfNotNull(notas, otro.notas)
            .filter { it.isNotBlank() }
            .joinToString(" | ")
            .ifBlank { null }
        val fechaCombinada = if (otro.fecha.isAfter(fecha)) otro.fecha else fecha
        return Pedido(++contadorCombinados, cliente, itemsCombinados, notasCombinadas, fechaCombinada, tipoEntrega, horaEntrega)
    }

    // Desestructuración: val (cliente, productos, total) = pedido
    operator fun component1(): Cliente = cliente
    operator fun component2(): List<ItemPedido> = items
    operator fun component3(): Long = total

    fun cambiarEstado(nuevoEstado: EstadoPedido): Boolean {
        if (estado.esFinal) {
            println("El pedido #$idPedido ya está ${estado.descripcion} y no puede cambiar de estado.")
            return false
        }
        estado = nuevoEstado
        return true
    }

    companion object {
        const val PORCENTAJE_IVA = 19
        const val PORCENTAJE_DESCUENTO = 10
        const val MINIMO_PIZZAS_DESCUENTO = 3

        private val ESTADOS_AVANZABLES = setOf(EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO, EstadoPedido.EN_CAMINO)
        private val ESTADOS_CANCELABLES = setOf(EstadoPedido.PENDIENTE, EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO)

        // Los pedidos combinados reciben ids desde #9001
        private var contadorCombinados = 9000L
    }
}