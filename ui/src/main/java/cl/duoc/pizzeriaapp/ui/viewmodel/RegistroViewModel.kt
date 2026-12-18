package cl.duoc.pizzeriaapp.ui.viewmodel

import cl.duoc.pizzeriaapp.data.repository.ClienteRepository
import cl.duoc.pizzeriaapp.data.repository.PedidoRepository
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.ItemPedido
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.Pizza
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.model.ResultadoOperacion
import cl.duoc.pizzeriaapp.model.SolicitudPedido
import cl.duoc.pizzeriaapp.model.TamanoPizza
import cl.duoc.pizzeriaapp.model.TipoEntrega
import cl.duoc.pizzeriaapp.utils.CORREO_POR_DEFECTO
import cl.duoc.pizzeriaapp.utils.TELEFONO_POR_DEFECTO
import cl.duoc.pizzeriaapp.utils.esCorreoValido
import cl.duoc.pizzeriaapp.utils.esTelefonoValido
import cl.duoc.pizzeriaapp.utils.formatearPesos
import cl.duoc.pizzeriaapp.utils.parsearHora
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalTime

// ViewModel de las operaciones que modifican la jornada (CRUD):
// clientes (registrar, actualizar, eliminar) y pedidos (crear, avanzar, cancelar, editar entrega, eliminar)
// Valida los campos, envía las operaciones al repositorio y traduce el resultado a un mensaje para la vista
class RegistroViewModel(
    private val clienteRepository: ClienteRepository,
    private val pedidoRepository: PedidoRepository
) : BaseViewModel() {

    // Los cambios en la jornada llegan a las pantallas por el StateFlow del repositorio;
    // mensaje (heredado de BaseViewModel) solo informa el resultado en el Snackbar

    // Id del pedido que acaba de salir a reparto: la Activity inicia EntregaService con él
    private val _pedidoEnCamino = MutableStateFlow<Long?>(null)
    val pedidoEnCamino: StateFlow<Long?> = _pedidoEnCamino.asStateFlow()

    // ---------- Validación de formularios ----------

    // Validación en vivo del formulario de cliente (funciones Regex del módulo :utils)
    // Teléfono y correo son opcionales: si quedan vacíos, Registro asigna los valores por defecto
    fun validarCliente(nombre: String, telefono: String, correo: String) = ValidacionCliente(
        errorNombre = if (nombre.isBlank()) "Obligatorio" else null,
        errorTelefono = if (telefono.isNotBlank() && !esTelefonoValido(telefono)) "Formato: +56 9 12345678" else null,
        errorCorreo = if (correo.isNotBlank() && !esCorreoValido(correo)) "Formato: nombre@dominio.cl" else null
    )

    // Preferencia de entrega: hora opcional en formato HH:mm y despacho solo si el cliente tiene dirección
    fun validarEntrega(cliente: Cliente?, tipo: TipoEntrega, horaTexto: String): ValidacionEntrega {
        val hora = parsearHora(horaTexto)
        return ValidacionEntrega(
            hora = hora,
            errorHora = if (horaTexto.isNotBlank() && hora == null) "Formato HH:mm (ej. 20:30)" else null,
            errorEntrega = if (tipo == TipoEntrega.DESPACHO && cliente != null && cliente.esRetiroEnLocal()) {
                "${cliente.nombre} no tiene dirección: solo retiro en local"
            } else null
        )
    }

    // Validación del formulario de pedido: mismo rango de cantidad que valida ItemPedido en el modelo
    // Si todo es válido arma la solicitud y calcula el subtotal (vista previa del precio)
    // Tamaño y extras solo se consideran si el producto es una pizza
    fun validarPedido(entrada: EntradaPedido): ValidacionPedido {
        val cliente = entrada.cliente
        val producto = entrada.producto
        val cantidad = entrada.cantidadTexto.toIntOrNull()?.takeIf { it in ItemPedido.RANGO_CANTIDAD }
        val tipo = entrada.tipoEntrega ?: cliente?.let { TipoEntrega.porDefecto(it) } ?: TipoEntrega.DESPACHO
        val entrega = validarEntrega(cliente, tipo, entrada.horaTexto)
        val esPizza = producto is Pizza

        val solicitud = if (cliente != null && producto != null && cantidad != null && entrega.esValido) {
            SolicitudPedido(
                cliente = cliente,
                producto = producto,
                cantidad = cantidad,
                tamano = if (esPizza) entrada.tamano else TamanoPizza.MEDIANA,
                extras = if (esPizza) entrada.extras else emptyList(),
                tipoEntrega = tipo,
                horaEntrega = entrega.hora,
                notas = entrada.notas
            )
        } else null

        return ValidacionPedido(
            cantidad = cantidad,
            errorCantidad = if (cantidad == null) {
                "Entre ${ItemPedido.RANGO_CANTIDAD.first} y ${ItemPedido.RANGO_CANTIDAD.last}"
            } else null,
            faltaSeleccion = cliente == null || producto == null,
            entrega = entrega,
            solicitud = solicitud,
            subtotal = solicitud?.aItem()?.subtotal()
        )
    }

    // Atajo: pizza mediana sin extras y entrega por defecto del cliente
    fun validarPedido(cliente: Cliente?, producto: Producto?, cantidadTexto: String): ValidacionPedido =
        validarPedido(EntradaPedido(cliente, producto, cantidadTexto))

    // ---------- Clientes ----------

    // El formulario de cliente sirve para registrar (idCliente null) y para editar
    fun guardarCliente(idCliente: Int?, datos: DatosCliente) {
        if (idCliente == null) {
            registrarCliente(datos.nombre, datos.telefono, datos.correo, datos.direccion, datos.preferencias)
        } else {
            actualizarCliente(idCliente, datos)
        }
    }

    // ejecutar: ignora un segundo registro mientras el primero está en curso y captura errores inesperados
    // El mensaje se publica dentro de la operación, con el indicador de progreso aún visible
    fun registrarCliente(nombre: String, telefono: String, correo: String, direccion: String, preferencias: String = "") {
        ejecutar(MENSAJE_REGISTRO, ERROR_REGISTRO) {
            val clientesAntes = clienteRepository.obtenerClientes().size
            val cliente = clienteRepository.registrarCliente(nombre, telefono, correo, direccion, preferencias)
            val clientesDespues = clienteRepository.obtenerClientes().size

            publicarMensaje(
                if (clientesDespues == clientesAntes) {
                    "${cliente.nombre} ya estaba registrado"
                } else {
                    "Cliente registrado: ${cliente.nombre}" + avisosContacto(cliente)
                }
            )
        }
    }

    fun actualizarCliente(idCliente: Int, datos: DatosCliente) {
        ejecutar(MENSAJE_ACTUALIZAR_CLIENTE, ERROR_ACTUALIZAR_CLIENTE) {
            val resultado = clienteRepository.actualizarCliente(
                idCliente, datos.nombre, datos.telefono, datos.correo, datos.direccion, datos.preferencias
            )
            publicarMensaje(
                when (resultado) {
                    ResultadoOperacion.EXITOSA -> {
                        val cliente = clienteRepository.obtenerClientes().find { it.id == idCliente }
                        "Cliente actualizado: ${cliente?.nombre ?: datos.nombre}" + (cliente?.let { avisosContacto(it) } ?: "")
                    }
                    ResultadoOperacion.DUPLICADO -> "Ya existe otro cliente con ese nombre y correo"
                    ResultadoOperacion.NO_ENCONTRADO -> "No se encontró el cliente #$idCliente"
                    else -> ERROR_ACTUALIZAR_CLIENTE
                }
            )
        }
    }

    // Después de confirmar en el diálogo
    fun eliminarCliente(cliente: Cliente) {
        ejecutar(MENSAJE_ELIMINAR_CLIENTE, ERROR_ELIMINAR_CLIENTE) {
            publicarMensaje(
                when (clienteRepository.eliminarCliente(cliente.id)) {
                    ResultadoOperacion.EXITOSA -> "Cliente eliminado: ${cliente.nombre}"
                    ResultadoOperacion.CON_PEDIDOS_ACTIVOS ->
                        "${cliente.nombre} tiene pedidos en curso: finalízalos o cancélalos antes de eliminarlo"
                    ResultadoOperacion.NO_ENCONTRADO -> "No se encontró el cliente #${cliente.id}"
                    else -> ERROR_ELIMINAR_CLIENTE
                }
            )
        }
    }

    // Se informa si el teléfono o el correo quedaron con el valor por defecto por no ser válidos
    private fun avisosContacto(cliente: Cliente): String {
        val avisos = listOfNotNull(
            "teléfono".takeIf { cliente.telefono == TELEFONO_POR_DEFECTO },
            "correo".takeIf { cliente.correo == CORREO_POR_DEFECTO }
        )
        return if (avisos.isEmpty()) "" else " (sin ${avisos.joinToString(" ni ")} válido)"
    }

    // ---------- Pedidos ----------

    fun crearPedido(solicitud: SolicitudPedido) {
        ejecutar(MENSAJE_PEDIDO, ERROR_PEDIDO) {
            publicarMensaje(
                try {
                    val pedido = pedidoRepository.crearPedido(solicitud)
                    if (pedido.estado == EstadoPedido.RECHAZADO) {
                        "Pedido #${pedido.idPedido} rechazado por falta de ingredientes"
                    } else {
                        "Pedido #${pedido.idPedido} de ${solicitud.cliente.nombre}: ${pedido.estado.descripcion} (${formatearPesos(pedido.total)})"
                    }
                } catch (e: IllegalArgumentException) {
                    // Error esperado del modelo (cantidad fuera de rango, despacho sin dirección): se muestra su mensaje
                    e.message
                }
            )
        }
    }

    // Atajo: pizza mediana sin extras y entrega por defecto del cliente
    fun crearPedido(cliente: Cliente, producto: Producto, cantidad: Int, notas: String) =
        crearPedido(SolicitudPedido(cliente, producto, cantidad, notas = notas))

    // Botón Actualizar del listado: avanza el pedido una etapa
    fun actualizarPedido(pedido: Pedido) {
        ejecutar(MENSAJE_ACTUALIZACION, ERROR_ACTUALIZACION) {
            val estadoAnterior = pedido.estado
            val actualizado = pedidoRepository.avanzarEstado(pedido.idPedido)
            if (actualizado?.estado == EstadoPedido.EN_CAMINO) _pedidoEnCamino.value = actualizado.idPedido
            publicarMensaje(
                when {
                    actualizado == null -> "No se encontró el pedido #${pedido.idPedido}"
                    actualizado.estado == estadoAnterior ->
                        "El pedido #${pedido.idPedido} sigue ${estadoAnterior.descripcion}: no hay repartidores disponibles"
                    else -> "Pedido #${pedido.idPedido}: ${actualizado.estado.descripcion}"
                }
            )
        }
    }

    // Botón Cancelar del listado (después de confirmar en el diálogo)
    fun cancelarPedido(pedido: Pedido) {
        ejecutar(MENSAJE_CANCELACION, ERROR_ACTUALIZACION) {
            val actualizado = pedidoRepository.cancelarPedido(pedido.idPedido)
            publicarMensaje(
                if (actualizado?.estado == EstadoPedido.CANCELADO) "Pedido #${pedido.idPedido} cancelado"
                else "El pedido #${pedido.idPedido} ya no se puede cancelar"
            )
        }
    }

    // Formulario de edición de la entrega (tipo, hora y notas)
    fun actualizarEntrega(pedido: Pedido, tipo: TipoEntrega, hora: LocalTime?, notas: String) {
        ejecutar(MENSAJE_ACTUALIZACION, ERROR_ACTUALIZACION) {
            publicarMensaje(
                when (pedidoRepository.actualizarEntrega(pedido.idPedido, tipo, hora, notas)) {
                    ResultadoOperacion.EXITOSA -> "Pedido #${pedido.idPedido}: entrega actualizada (${tipo.descripcion})"
                    ResultadoOperacion.NO_EDITABLE ->
                        "El pedido #${pedido.idPedido} ya salió a reparto o finalizó: no se puede editar"
                    ResultadoOperacion.SIN_DIRECCION -> "${pedido.cliente.nombre} no tiene dirección: solo retiro en local"
                    ResultadoOperacion.NO_ENCONTRADO -> "No se encontró el pedido #${pedido.idPedido}"
                    else -> ERROR_ACTUALIZACION
                }
            )
        }
    }

    // Botón Eliminar del listado (después de confirmar en el diálogo)
    fun eliminarPedido(pedido: Pedido) {
        ejecutar(MENSAJE_ELIMINAR_PEDIDO, ERROR_ACTUALIZACION) {
            publicarMensaje(
                when (pedidoRepository.eliminarPedido(pedido.idPedido)) {
                    ResultadoOperacion.EXITOSA -> "Pedido #${pedido.idPedido} eliminado"
                    ResultadoOperacion.NO_ELIMINABLE -> "Solo se pueden eliminar pedidos cancelados o rechazados"
                    ResultadoOperacion.NO_ENCONTRADO -> "No se encontró el pedido #${pedido.idPedido}"
                    else -> ERROR_ACTUALIZACION
                }
            )
        }
    }

    // La Activity avisa que ya inició el servicio, para no iniciarlo de nuevo al recomponer
    fun pedidoEnCaminoAtendido() {
        _pedidoEnCamino.value = null
    }

    companion object {
        const val MENSAJE_ACTUALIZACION = "Actualizando pedido..."
        const val MENSAJE_CANCELACION = "Cancelando pedido..."
        const val MENSAJE_ELIMINAR_PEDIDO = "Eliminando pedido..."
        const val ERROR_ACTUALIZACION = "Error al actualizar el pedido."
        const val MENSAJE_REGISTRO = "Registrando cliente..."
        const val MENSAJE_ACTUALIZAR_CLIENTE = "Actualizando cliente..."
        const val MENSAJE_ELIMINAR_CLIENTE = "Eliminando cliente..."
        const val MENSAJE_PEDIDO = "Procesando pedido..."
        const val ERROR_REGISTRO = "Error al registrar el cliente."
        const val ERROR_ACTUALIZAR_CLIENTE = "Error al actualizar el cliente."
        const val ERROR_ELIMINAR_CLIENTE = "Error al eliminar el cliente."
        const val ERROR_PEDIDO = "Error al procesar el pedido."
    }
}
