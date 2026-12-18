package cl.duoc.pizzeriaapp.model

// Rol de la cuenta: define a qué pantallas entra el usuario después de iniciar sesión
enum class Rol(val descripcion: String) {
    PERSONAL("Personal de la pizzería"),
    CLIENTE("Cliente")
}
