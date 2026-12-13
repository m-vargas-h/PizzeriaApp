package cl.duoc.pizzeriaapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// ProductosActivity: el catálogo llega desde ConsultaViewModel al abrir la Activity
@RunWith(AndroidJUnit4::class)
class ProductosUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ProductosActivity>()

    @Test
    fun productosMuestraElCatalogoEntregadoPorConsultaViewModel() {
        composeRule.esperarTexto("Pepperoni")
        composeRule.onNodeWithText("Pepperoni").assertIsDisplayed()
    }
}
