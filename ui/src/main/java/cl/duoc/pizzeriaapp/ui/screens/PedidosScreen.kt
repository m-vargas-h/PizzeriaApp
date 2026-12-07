package cl.duoc.pizzeriaapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.PeriodoPromocion
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.ui.components.FormularioPedido
import cl.duoc.pizzeriaapp.ui.components.TituloSeccion
import cl.duoc.pizzeriaapp.ui.viewmodel.ValidacionPedido
import cl.duoc.pizzeriaapp.utils.formatearFecha
import cl.duoc.pizzeriaapp.utils.formatearPesos

// Gestión de pedidos: registro de pedidos nuevos, listado dinámico y totales del día
// Los totales ya vienen calculados en EstadoPizzeria; crear y validar se delega a RegistroViewModel
@Composable
fun PedidosScreen(
    estado: EstadoPizzeria,
    modifier: Modifier = Modifier,
    // Mientras hay una operación en curso, el botón se deshabilita para evitar pedidos duplicados
    cargando: Boolean = false,
    onCrearPedido: (cliente: Cliente, producto: Producto, cantidad: Int, notas: String) -> Unit,
    validarPedido: (cliente: Cliente?, producto: Producto?, cantidadTexto: String) -> ValidacionPedido
) {
    // rememberSaveable: el formulario abierto se mantiene al rotar la pantalla
    var mostrarFormularioPedido by rememberSaveable { mutableStateOf(false) }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Button(
                onClick = { mostrarFormularioPedido = true },
                enabled = !cargando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Nuevo pedido")
            }
        }
        item { TituloSeccion("Pedidos del día") }
        // key + animateItem: un pedido nuevo aparece con fade in en la lista en vez de surgir de golpe
        items(estado.pedidos, key = { it.idPedido }) { pedido ->
            TarjetaPedido(pedido, modifier = Modifier.animateItem())
        }
        item { ResumenDelDia(estado) }
    }

    if (mostrarFormularioPedido) {
        FormularioPedido(
            clientes = estado.clientes,
            productos = estado.catalogo,
            validar = validarPedido,
            onCrear = onCrearPedido,
            onCerrar = { mostrarFormularioPedido = false }
        )
    }
}

@Composable
private fun TarjetaPedido(pedido: Pedido, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "#${pedido.idPedido} - ${pedido.cliente.nombre}", fontWeight = FontWeight.Bold)
                Text(
                    text = pedido.estado.descripcion,
                    color = colorEstado(pedido.estado),
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = pedido.items.joinToString(", ") { "${it.cantidad}x ${it.producto.nombre}" },
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Fecha: ${formatearFecha(pedido.fecha)} | Repartidor: ${pedido.repartidor?.nombre ?: "Sin asignar"}",
                style = MaterialTheme.typography.bodySmall
            )
            if (pedido.descuento > 0) {
                Text(
                    text = "Descuento por cantidad (${Pedido.PORCENTAJE_DESCUENTO}%): -${formatearPesos(pedido.descuento)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (pedido.descuentoPromocion > 0) {
                Text(
                    text = "${PeriodoPromocion.NOMBRE} (${PeriodoPromocion.PORCENTAJE_DESCUENTO}%): -${formatearPesos(pedido.descuentoPromocion)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(
                text = "Total: ${formatearPesos(pedido.total)} (IVA ${formatearPesos(pedido.iva)} incluido)",
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun colorEstado(estado: EstadoPedido): Color = when (estado) {
    EstadoPedido.RECHAZADO -> MaterialTheme.colorScheme.error
    EstadoPedido.ENTREGADO -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.tertiary
}

// Totales del día (calculados en EstadoPizzeria): los pedidos rechazados no suman al total vendido
@Composable
private fun ResumenDelDia(estado: EstadoPizzeria) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = "Entregados: ${estado.pedidosEntregados} | En curso: ${estado.pedidosEnCurso} | Rechazados: ${estado.pedidosRechazados}")
            Text(text = "Total vendido: ${formatearPesos(estado.totalVendido)}", fontWeight = FontWeight.Bold)
        }
    }
}
