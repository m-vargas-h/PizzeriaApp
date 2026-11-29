package cl.duoc.pizzeriaapp.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector

// Pantallas de la app: cada una aparece como opción del menú desplegable con su título, descripción e ícono
// La navegación se controla con una variable de estado (Pantalla actual), sin XML ni Navigation Compose
enum class Pantalla(val titulo: String, val descripcion: String, val icono: ImageVector) {
    INICIO("Inicio", "Resumen de la jornada", Icons.Filled.Home),
    CLIENTES("Clientes", "Gestión de clientes", Icons.Filled.Person),
    PRODUCTOS("Productos", "Menú del día", Icons.AutoMirrored.Filled.List),
    PEDIDOS("Pedidos", "Registro y listado de pedidos", Icons.Filled.ShoppingCart)
}
