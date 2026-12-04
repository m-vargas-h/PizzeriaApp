package cl.duoc.pizzeriaapp

import cl.duoc.pizzeriaapp.data.FuenteDatosPizzeria
import cl.duoc.pizzeriaapp.data.repository.ClienteRepository
import cl.duoc.pizzeriaapp.data.repository.ClienteRepositoryImpl
import cl.duoc.pizzeriaapp.data.repository.PedidoRepository
import cl.duoc.pizzeriaapp.data.repository.PedidoRepositoryImpl
import cl.duoc.pizzeriaapp.data.repository.ProductoRepository
import cl.duoc.pizzeriaapp.data.repository.ProductoRepositoryImpl
import cl.duoc.pizzeriaapp.data.repository.ResumenRepository
import cl.duoc.pizzeriaapp.data.repository.ResumenRepositoryImpl

// Inyección de dependencias manual (KISS, sin librerías): único lugar donde se eligen las implementaciones
// Todos los repositorios comparten la misma fuente, así un cliente registrado aparece en todas las pantallas
class AppContainer {

    private val fuente = FuenteDatosPizzeria()

    val clienteRepository: ClienteRepository = ClienteRepositoryImpl(fuente)
    val productoRepository: ProductoRepository = ProductoRepositoryImpl(fuente)
    val pedidoRepository: PedidoRepository = PedidoRepositoryImpl(fuente)
    val resumenRepository: ResumenRepository = ResumenRepositoryImpl(fuente)
}
