package cl.duoc.pizzeriaapp

import android.app.Application
import androidx.test.runner.AndroidJUnitRunner
import cl.duoc.pizzeriaapp.model.Rol
import cl.duoc.pizzeriaapp.model.Sesion

// Sesión de personal usada por las pruebas de pantallas protegidas
val SESION_PRUEBA = Sesion(1L, "Administrador", "admin@pizzeria.cl", Rol.PERSONAL)

// Runner de las pruebas instrumentadas: deja una sesión iniciada antes de abrir cualquier Activity
class PizzeriaTestRunner : AndroidJUnitRunner() {
    override fun callApplicationOnCreate(app: Application) {
        super.callApplicationOnCreate(app)
        (app as PizzeriaApplication).container.almacenSesion.guardar(SESION_PRUEBA)
    }
}
