package cl.duoc.pizzeriaapp.persistencia

import cl.duoc.pizzeriaapp.data.repository.AuthRepository
import cl.duoc.pizzeriaapp.data.repository.ResultadoLogin
import cl.duoc.pizzeriaapp.data.repository.ResultadoRestablecer
import cl.duoc.pizzeriaapp.model.Rol
import cl.duoc.pizzeriaapp.model.Sesion
import cl.duoc.pizzeriaapp.seguridad.EnviadorCodigo
import cl.duoc.pizzeriaapp.seguridad.SeguridadContrasena
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Autenticación sobre Room: login con bloqueo por intentos y recuperación con código de un solo uso
// reloj inyectable: las pruebas pueden simular el paso del tiempo (bloqueo y vencimiento del código)
class AuthRepositoryImpl(
    private val dao: UsuarioDao,
    private val almacenSesion: AlmacenSesion,
    private val enviadorCodigo: EnviadorCodigo,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val reloj: () -> Long = System::currentTimeMillis
) : AuthRepository {

    // Mutex: dos intentos simultáneos no pisan el contador de intentos fallidos
    private val mutex = Mutex()
    private var usuariosVerificados = false

    override suspend fun iniciarSesion(correo: String, contrasena: String): ResultadoLogin = conUsuarios {
        val usuario = dao.buscarPorCorreo(normalizar(correo))
            ?: return@conUsuarios ResultadoLogin.CredencialesInvalidas(intentosRestantes = null)
        val ahora = reloj()

        if (usuario.bloqueadoHasta > ahora) {
            return@conUsuarios ResultadoLogin.Bloqueado(aSegundos(usuario.bloqueadoHasta - ahora))
        }

        if (SeguridadContrasena.coincide(contrasena, usuario.salt, usuario.hashContrasena)) {
            dao.actualizar(usuario.copy(intentosFallidos = 0, bloqueadoHasta = 0L))
            val sesion = usuario.aSesion()
            almacenSesion.guardar(sesion)
            ResultadoLogin.Exitoso(sesion)
        } else {
            val intentos = usuario.intentosFallidos + 1
            if (intentos >= MAX_INTENTOS) {
                dao.actualizar(usuario.copy(intentosFallidos = 0, bloqueadoHasta = ahora + BLOQUEO_MS))
                ResultadoLogin.Bloqueado(aSegundos(BLOQUEO_MS))
            } else {
                dao.actualizar(usuario.copy(intentosFallidos = intentos))
                ResultadoLogin.CredencialesInvalidas(MAX_INTENTOS - intentos)
            }
        }
    }

    // Se guarda solo el hash del código (mismo salt del usuario) y su vencimiento
    override suspend fun solicitarRecuperacion(correo: String) = conUsuarios {
        val usuario = dao.buscarPorCorreo(normalizar(correo)) ?: return@conUsuarios
        val codigo = SeguridadContrasena.generarCodigo()
        dao.actualizar(
            usuario.copy(
                hashCodigo = SeguridadContrasena.hash(codigo, usuario.salt),
                codigoVenceEn = reloj() + VIGENCIA_CODIGO_MIN * 60_000L
            )
        )
        enviadorCodigo.enviar(usuario.correo, usuario.nombre, codigo, VIGENCIA_CODIGO_MIN)
    }

    override suspend fun restablecerContrasena(
        correo: String,
        codigo: String,
        nuevaContrasena: String
    ): ResultadoRestablecer = conUsuarios {
        val usuario = dao.buscarPorCorreo(normalizar(correo))
            ?: return@conUsuarios ResultadoRestablecer.CODIGO_INVALIDO
        val hashCodigo = usuario.hashCodigo ?: return@conUsuarios ResultadoRestablecer.CODIGO_INVALIDO

        when {
            reloj() > usuario.codigoVenceEn -> ResultadoRestablecer.CODIGO_VENCIDO
            !SeguridadContrasena.coincide(codigo.trim(), usuario.salt, hashCodigo) -> ResultadoRestablecer.CODIGO_INVALIDO
            !SeguridadContrasena.esSegura(nuevaContrasena) -> ResultadoRestablecer.CONTRASENA_DEBIL
            else -> {
                // Nuevo salt con la nueva contraseña; el código queda usado (un solo uso) y se quita el bloqueo
                val salt = SeguridadContrasena.generarSalt()
                dao.actualizar(
                    usuario.copy(
                        hashContrasena = SeguridadContrasena.hash(nuevaContrasena, salt),
                        salt = salt,
                        hashCodigo = null,
                        codigoVenceEn = 0L,
                        intentosFallidos = 0,
                        bloqueadoHasta = 0L
                    )
                )
                ResultadoRestablecer.EXITOSO
            }
        }
    }

    override fun sesionActual(): Sesion? = almacenSesion.leer()

    override fun cerrarSesion() = almacenSesion.borrar()

    // Todo corre fuera del hilo principal (el hash iterado toma unos milisegundos)
    // La primera operación crea las cuentas iniciales que falten
    private suspend fun <T> conUsuarios(operacion: suspend () -> T): T = withContext(dispatcher) {
        mutex.withLock {
            if (!usuariosVerificados) {
                crearUsuariosIniciales()
                usuariosVerificados = true
            }
            operacion()
        }
    }

    // Se revisa cuenta por cuenta (no solo si la tabla está vacía): así una instalación anterior,
    // que solo tenía cuentas del personal, recibe también las cuentas de cliente
    private suspend fun crearUsuariosIniciales() {
        USUARIOS_INICIALES.filter { dao.buscarPorCorreo(it.correo) == null }.forEach { inicial ->
            val salt = SeguridadContrasena.generarSalt()
            dao.insertar(
                UsuarioEntity(
                    nombre = inicial.nombre,
                    correo = inicial.correo,
                    hashContrasena = SeguridadContrasena.hash(inicial.contrasena, salt),
                    salt = salt,
                    rol = inicial.rol,
                    idCliente = inicial.idCliente
                )
            )
        }
    }

    // idCliente: enlaza la cuenta con el registro del cliente en la jornada (ids de los clientes precargados)
    private data class UsuarioInicial(
        val nombre: String,
        val correo: String,
        val contrasena: String,
        val rol: Rol,
        val idCliente: Int? = null
    )

    private fun normalizar(correo: String) = correo.trim().lowercase()

    // Redondea hacia arriba: 29.200 ms se informan como 30 s
    private fun aSegundos(ms: Long) = (ms + 999) / 1000

    companion object {
        const val MAX_INTENTOS = 3
        // 30 s: suficiente para demostrar el bloqueo en el video
        const val BLOQUEO_MS = 30_000L
        const val VIGENCIA_CODIGO_MIN = 10

        // Cuentas de demostración (documentadas en el README)
        // Clientes: Juan (#1), Ana (#2) y Pedro (#3); Sofía no tiene cuenta porque su correo no es válido
        private val USUARIOS_INICIALES = listOf(
            UsuarioInicial("Administrador", "admin@pizzeria.cl", "Pizza2026", Rol.PERSONAL),
            UsuarioInicial("Camila Muñoz", "caja@pizzeria.cl", "Caja2026", Rol.PERSONAL),
            UsuarioInicial("Juan Pérez", "juan@mail.com", "Cliente2026", Rol.CLIENTE, idCliente = 1),
            UsuarioInicial("Ana Soto", "ana.soto@mail.cl", "Cliente2026", Rol.CLIENTE, idCliente = 2),
            UsuarioInicial("Pedro Rojas", "pedro@correo.cl", "Cliente2026", Rol.CLIENTE, idCliente = 3)
        )
    }
}
