package cl.duoc.pizzeriaapp

import android.content.Context
import cl.duoc.pizzeriaapp.componentes.notifications.EnviadorCodigoNotificacion
import cl.duoc.pizzeriaapp.data.FuenteDatosPizzeria
import cl.duoc.pizzeriaapp.data.repository.AuthRepository
import cl.duoc.pizzeriaapp.data.repository.ClienteRepository
import cl.duoc.pizzeriaapp.data.repository.ClienteRepositoryImpl
import cl.duoc.pizzeriaapp.data.repository.PedidoRepository
import cl.duoc.pizzeriaapp.data.repository.PedidoRepositoryImpl
import cl.duoc.pizzeriaapp.data.repository.ProductoRepository
import cl.duoc.pizzeriaapp.data.repository.ProductoRepositoryImpl
import cl.duoc.pizzeriaapp.data.repository.ResumenRepository
import cl.duoc.pizzeriaapp.data.repository.ResumenRepositoryImpl
import cl.duoc.pizzeriaapp.model.EventoActividad
import cl.duoc.pizzeriaapp.persistencia.AlmacenSesion
import cl.duoc.pizzeriaapp.persistencia.AuthRepositoryImpl
import cl.duoc.pizzeriaapp.persistencia.PizzeriaDatabase

// Inyección de dependencias manual (KISS, sin librerías): único lugar donde se eligen las implementaciones
// Todos los repositorios comparten la misma fuente, así un cliente registrado aparece en todas las pantallas
// context: Room, SharedPreferences y notificaciones lo necesitan (se recibe el de la Application)
class AppContainer(context: Context) {

    // Público para que el runner de pruebas instrumentadas deje una sesión iniciada
    val almacenSesion = AlmacenSesion(context)

    // El historial registra como responsable al usuario con sesión iniciada
    private val fuente = FuenteDatosPizzeria(
        responsable = { almacenSesion.leer()?.nombre ?: EventoActividad.RESPONSABLE_SISTEMA }
    )
    private val baseDatos = PizzeriaDatabase.crear(context)

    val clienteRepository: ClienteRepository = ClienteRepositoryImpl(fuente)
    val productoRepository: ProductoRepository = ProductoRepositoryImpl(fuente)
    val pedidoRepository: PedidoRepository = PedidoRepositoryImpl(fuente)
    val resumenRepository: ResumenRepository = ResumenRepositoryImpl(fuente)
    val authRepository: AuthRepository =
        AuthRepositoryImpl(baseDatos.usuarioDao(), almacenSesion, EnviadorCodigoNotificacion(context))
}
