package cl.duoc.pizzeriaapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.duoc.pizzeriaapp.ui.components.progreso.ErrorCarga
import cl.duoc.pizzeriaapp.ui.theme.PizzeriaAppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Pantalla de error de la carga inicial: explica el problema y el botón Reintentar vuelve a cargar
@RunWith(AndroidJUnit4::class)
class ErrorCargaTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun laPantallaDeErrorPermiteReintentar() {
        var reintentos = 0
        composeRule.setContent {
            PizzeriaAppTheme { ErrorCarga(mensaje = "No se pudieron cargar los datos de la jornada.", onReintentar = { reintentos++ }) }
        }
        composeRule.onNodeWithText("No se pudieron cargar los datos de la jornada.").assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").performClick()
        assertEquals(1, reintentos)
    }
}
