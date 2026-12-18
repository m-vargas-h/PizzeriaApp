package cl.duoc.pizzeriaapp.service

import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.PeriodoPromocion
import cl.duoc.pizzeriaapp.utils.formatearFecha
import cl.duoc.pizzeriaapp.utils.formatearHora
import java.time.Duration
import java.time.LocalDateTime

// Tipos de alerta automática y a quién van dirigidas
enum class TipoAlerta(val descripcion: String, val paraPersonal: Boolean) {
    HORA_PROGRAMADA_PROXIMA("Entrega programada próxima", true),
    PEDIDO_ATRASADO("Pedido atrasado", true),
    PEDIDO_DETENIDO("Pedido detenido", true),
    PROMOCION_VIGENTE("Promoción vigente", false)
}

// clave: identifica la alerta para enviarla una sola vez (por ejemplo, "detenido_1005_LISTO")
data class Alerta(
    val tipo: TipoAlerta,
    val clave: String,
    val titulo: String,
    val texto: String,
    val idPedido: Long? = null
)

// Condiciones predefinidas de las alertas
// Los tiempos por defecto son cortos para poder demostrarlos en la presentación
data class ReglasAlerta(
    // Recordatorio: la entrega programada está a menos de este tiempo
    val anticipacionHoraProgramada: Duration = Duration.ofMinutes(15),
    // Un pedido en preparación o listo sin cambios durante este tiempo se considera detenido
    val limiteDetenido: Duration = Duration.ofMinutes(2)
)

// Evalúa el estado de la jornada contra las reglas y devuelve las alertas que corresponden en este momento
// Función pura: no envía nada ni recuerda lo enviado (eso lo hace ControlAlertas), así se prueba en la JVM
object EvaluadorAlertas {

    private val ESTADOS_EN_LOCAL = setOf(EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO)

    fun evaluar(estado: EstadoPizzeria, ahora: LocalDateTime, reglas: ReglasAlerta = ReglasAlerta()): List<Alerta> {
        // Solo los pedidos en curso de la jornada actual (los de días anteriores no generan avisos)
        val pedidosDelDia = estado.pedidos.filter { it.fecha == ahora.toLocalDate() && !it.estado.esFinal }
        return pedidosDelDia.flatMap { alertasDePedido(it, estado, ahora, reglas) } + listOfNotNull(alertaPromocion(ahora))
    }

    private fun alertasDePedido(
        pedido: Pedido,
        estado: EstadoPizzeria,
        ahora: LocalDateTime,
        reglas: ReglasAlerta
    ): List<Alerta> {
        val alertas = mutableListOf<Alerta>()
        val hora = pedido.horaEntrega?.let { ahora.toLocalDate().atTime(it) }

        // Hora programada: atrasado si ya pasó; recordatorio si falta poco (y el pedido aún no sale del local)
        if (hora != null) {
            val faltan = Duration.between(ahora, hora)
            when {
                !faltan.isNegative && !faltan.isZero && faltan <= reglas.anticipacionHoraProgramada &&
                    pedido.estado in ESTADOS_EN_LOCAL -> alertas += Alerta(
                    TipoAlerta.HORA_PROGRAMADA_PROXIMA, "hora_${pedido.idPedido}",
                    "Pedido #${pedido.idPedido} programado para las ${formatearHora(pedido.horaEntrega!!)}",
                    "Faltan ${minutosRedondeados(faltan)} min. ${pedido.cliente.nombre} · ${pedido.descripcionEntrega()} · " +
                        "Estado: ${pedido.estado.descripcion}",
                    pedido.idPedido
                )
                faltan.isNegative || faltan.isZero -> alertas += Alerta(
                    TipoAlerta.PEDIDO_ATRASADO, "atraso_${pedido.idPedido}",
                    "Pedido #${pedido.idPedido} atrasado",
                    "Debía entregarse a las ${formatearHora(pedido.horaEntrega!!)} y sigue ${pedido.estado.descripcion}. " +
                        "Cliente: ${pedido.cliente.nombre}",
                    pedido.idPedido
                )
            }
        }

        // Detenido: sin cambios desde su último evento del historial (una alerta por cada estado en que se detiene)
        val ultimoCambio = estado.historialDePedido(pedido.idPedido).lastOrNull()?.fechaHora
        if (pedido.estado in ESTADOS_EN_LOCAL && ultimoCambio != null) {
            val detenido = Duration.between(ultimoCambio, ahora)
            if (detenido >= reglas.limiteDetenido) {
                alertas += Alerta(
                    TipoAlerta.PEDIDO_DETENIDO, "detenido_${pedido.idPedido}_${pedido.estado.name}",
                    "Pedido #${pedido.idPedido} detenido",
                    "Lleva ${detenido.toMinutes()} min ${pedido.estado.descripcion} sin avanzar. Cliente: ${pedido.cliente.nombre}",
                    pedido.idPedido
                )
            }
        }
        return alertas
    }

    // Promoción del día para los clientes: una vez por día mientras la promoción esté vigente
    private fun alertaPromocion(ahora: LocalDateTime): Alerta? {
        val hoy = ahora.toLocalDate()
        if (!PeriodoPromocion.estaVigente(hoy)) return null
        return Alerta(
            TipoAlerta.PROMOCION_VIGENTE, "promo_$hoy",
            "${PeriodoPromocion.NOMBRE}: ${PeriodoPromocion.PORCENTAJE_DESCUENTO}% de descuento",
            "Pizzas y combos con ${PeriodoPromocion.PORCENTAJE_DESCUENTO}% de descuento hasta el " +
                "${formatearFecha(PeriodoPromocion.FIN)}. ¡Haz tu pedido!"
        )
    }

    // Redondea hacia arriba: 4 min 10 s se informa como 5 min
    private fun minutosRedondeados(duracion: Duration): Long = (duracion.seconds + 59) / 60
}

// Recuerda las alertas ya enviadas para no repetirlas en cada revisión del monitor
// Las alertas del personal solo se envían con una sesión de personal iniciada; si no, quedan pendientes
class ControlAlertas {

    private val enviadas = mutableSetOf<String>()

    fun nuevas(alertas: List<Alerta>, hayPersonal: Boolean): List<Alerta> =
        alertas.filter { (!it.tipo.paraPersonal || hayPersonal) && enviadas.add(it.clave) }
}
