package cl.duoc.pizzeriaapp

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.duoc.pizzeriaapp.data.repository.ResultadoLogin
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Pantalla de acceso: errores de credenciales y de formato, y paso a la recuperación de contraseña
@RunWith(AndroidJUnit4::class)
class LoginUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val container
        get() = ApplicationProvider.getApplicationContext<PizzeriaApplication>().container

    // Login correcto (reinicia el contador de intentos) y luego sin sesión para ver el formulario
    @Before
    fun prepararSinSesion() {
        val resultado = runBlocking { container.authRepository.iniciarSesion("admin@pizzeria.cl", "Pizza2026") }
        assertTrue(resultado is ResultadoLogin.Exitoso)
        container.authRepository.cerrarSesion()
    }

    // Las demás pruebas necesitan la sesión del runner
    @After
    fun restaurarSesion() = container.almacenSesion.guardar(SESION_PRUEBA)

    @Test
    fun contrasenaIncorrecta_muestraErrorEIntentosRestantes() {
        ActivityScenario.launch(LoginActivity::class.java).use {
            composeRule.onNodeWithText("Correo").performTextInput("admin@pizzeria.cl")
            composeRule.onNodeWithText("Contraseña").performTextInput("incorrecta1")
            composeRule.onNodeWithText("Iniciar sesión").performClick()
            composeRule.esperarTexto("Te quedan 2 intentos", substring = true)
        }
    }

    @Test
    fun correoInvalido_muestraErrorDeFormato() {
        ActivityScenario.launch(LoginActivity::class.java).use {
            composeRule.onNodeWithText("Correo").performTextInput("admin")
            composeRule.onNodeWithText("Contraseña").performTextInput("Pizza2026")
            composeRule.onNodeWithText("Iniciar sesión").performClick()
            composeRule.esperarTexto("formato válido", substring = true)
        }
    }

    @Test
    fun recuperarContrasena_muestraFormularioDeCodigo() {
        ActivityScenario.launch(LoginActivity::class.java).use {
            composeRule.onNodeWithText("¿Olvidaste tu contraseña?").performClick()
            composeRule.esperarTexto("Enviar código")
            composeRule.onNodeWithText("Correo").performTextInput("admin@pizzeria.cl")
            composeRule.onNodeWithText("Enviar código").performClick()
            composeRule.esperarTexto("Código de 6 dígitos")
        }
    }

    @Test
    fun unClienteIniciaSesionYEntraASuPortal() {
        ActivityScenario.launch(LoginActivity::class.java).use {
            composeRule.onNodeWithText("Correo").performTextInput("ana.soto@mail.cl")
            composeRule.onNodeWithText("Contraseña").performTextInput("Cliente2026")
            composeRule.onNodeWithText("Iniciar sesión").performClick()
            composeRule.esperarTexto("Hola, Ana Soto")
        }
    }
}
