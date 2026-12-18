package cl.duoc.pizzeriaapp.ui.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.pizzeriaapp.data.repository.AuthRepository
import cl.duoc.pizzeriaapp.data.repository.ClienteRepository
import cl.duoc.pizzeriaapp.data.repository.PedidoRepository
import cl.duoc.pizzeriaapp.data.repository.ProductoRepository
import cl.duoc.pizzeriaapp.data.repository.ResumenRepository

// Factory: crea cada ViewModel entregándole solo los repositorios (interfaces) que necesita
// Los ViewModels tienen parámetros en su constructor, por eso el sistema no puede crearlos solo
object PizzeriaViewModelFactory {

    fun crear(
        resumenRepository: ResumenRepository,
        clienteRepository: ClienteRepository,
        productoRepository: ProductoRepository,
        pedidoRepository: PedidoRepository
    ): ViewModelProvider.Factory = viewModelFactory {
        initializer { MainViewModel(resumenRepository) }
        initializer { RegistroViewModel(clienteRepository, pedidoRepository) }
        initializer { ConsultaViewModel(productoRepository) }
    }

    // Factory del portal del cliente: recibe el id del cliente de la sesión
    fun crearPortal(resumenRepository: ResumenRepository, idCliente: Int): ViewModelProvider.Factory = viewModelFactory {
        initializer { PortalClienteViewModel(resumenRepository, idCliente) }
    }

    // Factory de la pantalla de acceso (LoginActivity no usa los repositorios de la jornada)
    fun crearAuth(authRepository: AuthRepository): ViewModelProvider.Factory = viewModelFactory {
        initializer { AuthViewModel(authRepository) }
    }
}
