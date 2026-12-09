package cl.duoc.pizzeriaapp

import cl.duoc.pizzeriaapp.ui.navigation.Pantalla

// Punto de entrada (LAUNCHER): pantalla principal con logotipo, resumen y botones hacia las demás Activities
class MainActivity : PizzeriaActivity() {
    override val pantalla = Pantalla.INICIO
}
