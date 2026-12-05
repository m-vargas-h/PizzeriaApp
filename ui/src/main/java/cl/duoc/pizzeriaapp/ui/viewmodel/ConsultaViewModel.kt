package cl.duoc.pizzeriaapp.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import cl.duoc.pizzeriaapp.data.repository.ProductoRepository
import cl.duoc.pizzeriaapp.model.Producto
import kotlinx.coroutines.launch

// ViewModel de la pantalla Productos: consulta el catálogo del día
class ConsultaViewModel(
    private val productoRepository: ProductoRepository
) : BaseViewModel() {

    private val _productos = MutableLiveData<List<Producto>>(emptyList())
    val productos: LiveData<List<Producto>> = _productos

    // Se llama al entrar a Productos; si ya hay una consulta en curso no se repite
    fun cargarCatalogo() {
        if (cargando.value == true) return
        viewModelScope.launch {
            _productos.value = conProgreso(MENSAJE_CATALOGO) { productoRepository.obtenerCatalogo() }
        }
    }

    companion object {
        const val MENSAJE_CATALOGO = "Cargando productos..."
    }
}
