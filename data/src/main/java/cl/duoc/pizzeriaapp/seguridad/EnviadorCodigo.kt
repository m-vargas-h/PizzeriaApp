package cl.duoc.pizzeriaapp.seguridad

// Canal por el que llega el código de recuperación (DIP): la app lo muestra como notificación;
// en producción sería un correo o SMS sin cambiar el repositorio
fun interface EnviadorCodigo {
    fun enviar(correo: String, nombre: String, codigo: String, minutosVigencia: Int)
}
