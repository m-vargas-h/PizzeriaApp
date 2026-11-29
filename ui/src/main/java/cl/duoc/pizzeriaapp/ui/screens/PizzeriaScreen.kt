package cl.duoc.pizzeriaapp.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.ui.navigation.Pantalla

// Contenedor de pantallas: muestra la pantalla elegida en el menú desplegable de la barra superior
// Recibe el estado desde MainActivity (que lo observa en el ViewModel); null mientras se cargan los datos
// Las acciones de los formularios se delegan al ViewModel mediante los callbacks
@Composable
fun PizzeriaScreen(
    estado: EstadoPizzeria?,
    pantalla: Pantalla,
    modifier: Modifier = Modifier,
    onRegistrarCliente: (nombre: String, telefono: String, correo: String, direccion: String) -> Unit = { _, _, _, _ -> },
    onCrearPedido: (cliente: Cliente, producto: Producto, cantidad: Int, notas: String) -> Unit = { _, _, _, _ -> }
) {
    if (estado == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    when (pantalla) {
        Pantalla.INICIO -> InicioScreen(estado = estado, modifier = modifier)
        Pantalla.CLIENTES -> ClientesScreen(
            estado = estado,
            modifier = modifier,
            onRegistrarCliente = onRegistrarCliente
        )
        Pantalla.PRODUCTOS -> ProductosScreen(estado = estado, modifier = modifier)
        Pantalla.PEDIDOS -> PedidosScreen(
            estado = estado,
            modifier = modifier,
            onCrearPedido = onCrearPedido
        )
    }
}
