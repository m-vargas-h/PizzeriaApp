package cl.duoc.pizzeriaapp.service

import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.data.crearMenu
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.EventoActividad
import cl.duoc.pizzeriaapp.model.ItemPedido
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.TipoEvento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

// Condiciones predefinidas de las notificaciones automáticas
class EvaluadorAlertasTest {

    private val hoy = LocalDate.of(2026, 10, 20)                    // sin promoción vigente
    private val ahora = hoy.atTime(20, 0)
    private val pepperoni = crearMenu().first { it.nombre == "Pepperoni" }
    private val ana = Cliente("Ana Soto", "+56 9 12345678", "ana@mail.cl", "Los Aromos 456", id = 1)

    private fun pedido(id: Long, hora: LocalTime? = null, estado: EstadoPedido = EstadoPedido.EN_PREPARACION, fecha: LocalDate = hoy) =
        Pedido(id, ana, listOf(ItemPedido(pepperoni, 1)), fecha = fecha, horaEntrega = hora).apply {
            cambiarEstado(EstadoPedido.EN_PREPARACION)
            if (estado != EstadoPedido.EN_PREPARACION) cambiarEstado(estado)
        }

    // Último evento del pedido: define desde cuándo está sin cambios
    private fun evento(idPedido: Long, momento: LocalDateTime) =
        EventoActividad(idPedido, momento, TipoEvento.CAMBIO_ESTADO, "", "Prueba", idPedido, 1)

    private fun estado(pedidos: List<Pedido>, eventos: List<EventoActividad> = pedidos.map { evento(it.idPedido, ahora) }) =
        EstadoPizzeria(crearMenu(), pedidos, listOf(ana), emptyList(), eventos)

    private fun tipos(estado: EstadoPizzeria, momento: LocalDateTime = ahora) =
        EvaluadorAlertas.evaluar(estado, momento).map { it.tipo }

    @Test
    fun `recuerda la entrega programada cuando falta poco`() {
        val alertas = EvaluadorAlertas.evaluar(estado(listOf(pedido(1, LocalTime.of(20, 10)))), ahora)
        assertEquals(listOf(TipoAlerta.HORA_PROGRAMADA_PROXIMA), alertas.map { it.tipo })
        assertTrue(alertas.first().texto.startsWith("Faltan 10 min"))
    }

    @Test
    fun `no recuerda una entrega programada lejana`() {
        assertTrue(tipos(estado(listOf(pedido(1, LocalTime.of(21, 0))))).isEmpty())
    }

    @Test
    fun `alerta un pedido cuya hora ya paso`() {
        assertEquals(listOf(TipoAlerta.PEDIDO_ATRASADO), tipos(estado(listOf(pedido(1, LocalTime.of(19, 30))))))
    }

    @Test
    fun `alerta un pedido detenido segun su ultimo evento`() {
        val listo = pedido(1, estado = EstadoPedido.LISTO)
        val alertas = EvaluadorAlertas.evaluar(estado(listOf(listo), listOf(evento(1, ahora.minusMinutes(3)))), ahora)
        assertEquals(listOf(TipoAlerta.PEDIDO_DETENIDO), alertas.map { it.tipo })
        assertEquals("detenido_1_LISTO", alertas.first().clave)
    }

    @Test
    fun `un pedido con cambios recientes no esta detenido`() {
        assertTrue(tipos(estado(listOf(pedido(1))), ahora.plusMinutes(1)).isEmpty())
    }

    @Test
    fun `los pedidos finalizados, en camino o de otros dias no generan alertas`() {
        val pedidos = listOf(
            pedido(1, LocalTime.of(19, 0), EstadoPedido.CANCELADO),
            pedido(2, LocalTime.of(20, 5), EstadoPedido.LISTO).apply { cambiarEstado(EstadoPedido.EN_CAMINO) },
            pedido(3, LocalTime.of(19, 0), fecha = hoy.minusDays(1))
        )
        assertTrue(tipos(estado(pedidos, pedidos.map { evento(it.idPedido, ahora.minusHours(1)) })).isEmpty())
    }

    @Test
    fun `la promocion se avisa solo mientras esta vigente`() {
        assertTrue(TipoAlerta.PROMOCION_VIGENTE !in tipos(estado(emptyList())))
        val enNoviembre = LocalDate.of(2026, 11, 10).atTime(12, 0)
        assertEquals(listOf(TipoAlerta.PROMOCION_VIGENTE), tipos(estado(emptyList()), enNoviembre))
    }

    @Test
    fun `en diciembre se avisa la promo navidad`() {
        val alertas = EvaluadorAlertas.evaluar(estado(emptyList()), LocalDate.of(2026, 12, 18).atTime(12, 0))
        assertEquals("Promo Navidad: 20% de descuento", alertas.single().titulo)
    }

    @Test
    fun `cada alerta se envia una sola vez`() {
        val control = ControlAlertas()
        val alertas = EvaluadorAlertas.evaluar(estado(listOf(pedido(1, LocalTime.of(19, 30)))), ahora)
        assertEquals(1, control.nuevas(alertas, hayPersonal = true).size)
        assertTrue(control.nuevas(alertas, hayPersonal = true).isEmpty())
    }

    @Test
    fun `las alertas del personal esperan a que haya una sesion de personal`() {
        val control = ControlAlertas()
        val alertas = EvaluadorAlertas.evaluar(estado(listOf(pedido(1, LocalTime.of(19, 30)))), ahora)
        assertTrue(control.nuevas(alertas, hayPersonal = false).isEmpty())
        assertEquals(1, control.nuevas(alertas, hayPersonal = true).size)
    }
}
