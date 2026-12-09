package cl.duoc.pizzeriaapp

import android.os.Bundle
import cl.duoc.pizzeriaapp.ui.navigation.Pantalla

// Menú del día: catálogo de productos
class ProductosActivity : PizzeriaActivity() {
    override val pantalla = Pantalla.PRODUCTOS

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Solo al abrir la Activity: al rotar, ConsultaViewModel conserva el catálogo
        if (savedInstanceState == null) consultaViewModel.cargarCatalogo()
    }
}
