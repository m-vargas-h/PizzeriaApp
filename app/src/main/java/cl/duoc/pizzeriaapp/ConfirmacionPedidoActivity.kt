package cl.duoc.pizzeriaapp

import cl.duoc.pizzeriaapp.componentes.intents.CompartirPedido
import cl.duoc.pizzeriaapp.ui.navigation.Pantalla

// Confirmación de un pedido: se abre desde un enlace externo (intent filter del manifest)
// Ejemplo: pizzeriaapp://pedido/1002 -> muestra el pedido #1002
class ConfirmacionPedidoActivity : PizzeriaActivity() {
    override val pantalla = Pantalla.CONFIRMACION

    // intent.data: la URI con la que se abrió la Activity
    override val idPedidoSeleccionado: Long?
        get() = CompartirPedido.idDesdeEnlace(intent?.data)
}
