package cl.duoc.pizzeriaapp.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import cl.duoc.pizzeriaapp.annotations.esPromocionable
import cl.duoc.pizzeriaapp.data.repository.ProductoRepository
import cl.duoc.pizzeriaapp.model.Producto
import kotlinx.coroutines.launch

// Producto listo para mostrar: la vista no necesita leer anotaciones ni aplicar reglas
data class ProductoConsulta(
    val producto: Producto,
    val aplicaPromocion: Boolean
)

// ViewModel de la pantalla Productos: consulta el catálogo del día
class ConsultaViewModel(
    private val productoRepository: ProductoRepository
) : BaseViewModel() {

    private val _productos = MutableLiveData<List<ProductoConsulta>>(emptyList())
    val productos: LiveData<List<ProductoConsulta>> = _productos

    // Se llama al entrar a Productos; si ya hay una consulta en curso no se repite
    fun cargarCatalogo() {
        if (cargando.value == true) return
        viewModelScope.launch {
            val catalogo = conProgreso(MENSAJE_CATALOGO) { productoRepository.obtenerCatalogo() }
            // Anotaciones: @Promocionable se lee con reflection aquí, no en la vista
            _productos.value = catalogo.map { ProductoConsulta(it, esPromocionable(it)) }
        }
    }

    companion object {
        const val MENSAJE_CATALOGO = "Cargando productos..."
    }
}
