package cl.duoc.pizzeriaapp.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector

// Pantallas de la app: cada una se muestra en su propia Activity (módulo app)
// El módulo :ui solo conoce este enum; el módulo app resuelve la Activity de destino con un intent explícito
// El orden define el orden de los botones de Inicio y del menú desplegable
// enMenu = false: la pantalla no aparece en el menú ni en Inicio (se abre desde un enlace externo)
enum class Pantalla(
    val titulo: String,
    val descripcion: String,
    val icono: ImageVector,
    val enMenu: Boolean = true
) {
    INICIO("Inicio", "Resumen de la jornada", Icons.Filled.Home),
    PEDIDOS("Pedidos", "Registro y listado de pedidos", Icons.Filled.ShoppingCart),
    CLIENTES("Clientes", "Gestión de clientes", Icons.Filled.Person),
    REPARTIDORES("Repartidores", "Seguimiento de repartidores", Icons.Filled.LocationOn),
    PRODUCTOS("Productos", "Menú del día", Icons.AutoMirrored.Filled.List),
    CONFIRMACION("Confirmación", "Detalle de un pedido", Icons.Filled.CheckCircle, enMenu = false)
}
