package cl.duoc.pizzeriaapp.ui.viewmodel

import cl.duoc.pizzeriaapp.annotations.esPromocionable
import cl.duoc.pizzeriaapp.data.repository.ProductoRepository
import cl.duoc.pizzeriaapp.model.Producto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Producto listo para mostrar: la vista no necesita leer anotaciones ni aplicar reglas
data class ProductoConsulta(
    val producto: Producto,
    val aplicaPromocion: Boolean
)

// ViewModel de la pantalla Productos: consulta el catálogo del día
class ConsultaViewModel(
    private val productoRepository: ProductoRepository
) : BaseViewModel() {

    private val _productos = MutableStateFlow<List<ProductoConsulta>>(emptyList())
    val productos: StateFlow<List<ProductoConsulta>> = _productos.asStateFlow()

    // Búsqueda, categorías y orden del catálogo (se conserva al rotar; la vista aplica filtrarProductos)
    private val _filtro = MutableStateFlow(FiltroProductos())
    val filtro: StateFlow<FiltroProductos> = _filtro.asStateFlow()

    fun cambiarFiltro(filtro: FiltroProductos) {
        _filtro.value = filtro
    }

    // Se llama al entrar a Productos; si ya hay una consulta en curso no se repite
    fun cargarCatalogo() {
        ejecutar(MENSAJE_CATALOGO, ERROR_CATALOGO) {
            val catalogo = productoRepository.obtenerCatalogo()
            // Anotaciones: @Promocionable se lee con reflection aquí, no en la vista
            _productos.value = catalogo.map { ProductoConsulta(it, esPromocionable(it)) }
        }
    }

    companion object {
        const val MENSAJE_CATALOGO = "Cargando productos..."
        const val ERROR_CATALOGO = "No se pudo cargar el catálogo."
    }
}
