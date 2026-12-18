package cl.duoc.pizzeriaapp

import android.app.Application

// El contenedor vive mientras viva la app: no se recrea al rotar la pantalla ni al recrear la Activity
class PizzeriaApplication : Application() {

    val container: AppContainer by lazy { AppContainer(this) }
}
