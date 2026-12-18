package cl.duoc.pizzeriaapp.ui.viewmodel

import cl.duoc.pizzeriaapp.data.repository.AuthRepository
import cl.duoc.pizzeriaapp.data.repository.ResultadoLogin
import cl.duoc.pizzeriaapp.data.repository.ResultadoRestablecer
import cl.duoc.pizzeriaapp.model.Rol
import cl.duoc.pizzeriaapp.model.Sesion
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// AuthViewModel con un repositorio falso: validaciones, resultados del login y flujo de recuperación
@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    // Unconfined: la corrutina de ejecutar() termina antes de revisar el estado
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(UnconfinedTestDispatcher())

    private val sesion = Sesion(1L, "Administrador", "admin@pizzeria.cl", Rol.PERSONAL)

    @Test
    fun camposVacios_muestranErrorSinConsultarRepositorio() {
        val repo = FakeAuthRepository()
        val viewModel = AuthViewModel(repo)
        viewModel.iniciarSesion("", "")
        assertEquals("Ingresa tu correo y contraseña.", viewModel.estado.value.error)
        assertEquals(0, repo.llamadasLogin)
    }

    @Test
    fun correoMalFormado_muestraErrorSinConsultarRepositorio() {
        val repo = FakeAuthRepository()
        val viewModel = AuthViewModel(repo)
        viewModel.iniciarSesion("admin", "Pizza2026")
        assertTrue(viewModel.estado.value.error!!.contains("formato válido"))
        assertEquals(0, repo.llamadasLogin)
    }

    @Test
    fun credencialesValidas_publicanLaSesion() {
        val viewModel = AuthViewModel(FakeAuthRepository(resultadoLogin = ResultadoLogin.Exitoso(sesion)))
        viewModel.iniciarSesion("admin@pizzeria.cl", "Pizza2026")
        assertEquals(sesion, viewModel.estado.value.sesion)
        assertNull(viewModel.estado.value.error)
    }

    @Test
    fun credencialesInvalidas_indicanIntentosRestantes() {
        val viewModel = AuthViewModel(FakeAuthRepository(resultadoLogin = ResultadoLogin.CredencialesInvalidas(2)))
        viewModel.iniciarSesion("admin@pizzeria.cl", "mala1234")
        assertEquals("Correo o contraseña incorrectos. Te quedan 2 intentos.", viewModel.estado.value.error)
        assertNull(viewModel.estado.value.sesion)
    }

    @Test
    fun cuentaBloqueada_informaLosSegundos() {
        val viewModel = AuthViewModel(FakeAuthRepository(resultadoLogin = ResultadoLogin.Bloqueado(30)))
        viewModel.iniciarSesion("admin@pizzeria.cl", "mala1234")
        assertTrue(viewModel.estado.value.error!!.contains("30 s"))
    }

    @Test
    fun errorInesperado_seMuestraSinCerrarLaApp() {
        val viewModel = AuthViewModel(FakeAuthRepository(fallar = true))
        viewModel.iniciarSesion("admin@pizzeria.cl", "Pizza2026")
        assertEquals(AuthViewModel.MENSAJE_ERROR, viewModel.estado.value.error)
        assertEquals(false, viewModel.estado.value.cargando)
    }

    @Test
    fun solicitarCodigo_pasaAlPasoDeRestablecer() {
        val repo = FakeAuthRepository()
        val viewModel = AuthViewModel(repo)
        viewModel.irARecuperar()
        viewModel.solicitarCodigo("admin@pizzeria.cl")
        assertEquals(PasoAuth.RESTABLECER, viewModel.estado.value.paso)
        assertEquals("admin@pizzeria.cl", repo.correoRecuperacion)
        assertNotNull(viewModel.estado.value.aviso)
    }

    @Test
    fun restablecer_conContrasenasDistintas_muestraError() {
        val viewModel = AuthViewModel(FakeAuthRepository())
        viewModel.restablecer("123456", "Nueva2026", "Otra2026")
        assertEquals("Las contraseñas no coinciden.", viewModel.estado.value.error)
    }

    @Test
    fun restablecer_conContrasenaDebil_muestraPolitica() {
        val viewModel = AuthViewModel(FakeAuthRepository())
        viewModel.restablecer("123456", "corta", "corta")
        assertEquals(AuthViewModel.MENSAJE_POLITICA, viewModel.estado.value.error)
    }

    @Test
    fun restablecer_exitoso_vuelveAlLoginConAviso() {
        val viewModel = AuthViewModel(FakeAuthRepository())
        viewModel.irARecuperar()
        viewModel.solicitarCodigo("admin@pizzeria.cl")
        viewModel.restablecer("123456", "Nueva2026", "Nueva2026")
        assertEquals(PasoAuth.LOGIN, viewModel.estado.value.paso)
        assertEquals("Contraseña actualizada. Ya puedes iniciar sesión.", viewModel.estado.value.aviso)
    }

    @Test
    fun codigoVencido_muestraMensajeDeVencimiento() {
        val viewModel = AuthViewModel(FakeAuthRepository(resultadoRestablecer = ResultadoRestablecer.CODIGO_VENCIDO))
        viewModel.restablecer("123456", "Nueva2026", "Nueva2026")
        assertTrue(viewModel.estado.value.error!!.contains("venció"))
    }
}

// Repositorio falso: devuelve resultados fijos y registra las llamadas
private class FakeAuthRepository(
    private val resultadoLogin: ResultadoLogin = ResultadoLogin.CredencialesInvalidas(null),
    private val resultadoRestablecer: ResultadoRestablecer = ResultadoRestablecer.EXITOSO,
    private val fallar: Boolean = false
) : AuthRepository {
    var llamadasLogin = 0
    var correoRecuperacion: String? = null

    override suspend fun iniciarSesion(correo: String, contrasena: String): ResultadoLogin {
        llamadasLogin++
        if (fallar) throw IllegalStateException("Base de datos no disponible")
        return resultadoLogin
    }

    override suspend fun solicitarRecuperacion(correo: String) {
        correoRecuperacion = correo
    }

    override suspend fun restablecerContrasena(correo: String, codigo: String, nuevaContrasena: String) =
        resultadoRestablecer

    override fun sesionActual(): Sesion? = null
    override fun cerrarSesion() = Unit
}
