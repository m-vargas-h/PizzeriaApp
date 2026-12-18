package cl.duoc.pizzeriaapp.model

// Clase base: "open" permite heredar (en Kotlin las clases son final por defecto)
// protected set: los datos solo cambian desde la propia clase o sus subclases (Cliente.actualizarDatos)
open class Usuario(
    nombre: String,
    telefono: String,
    correo: String
) {
    var nombre: String = nombre
        protected set
    var telefono: String = telefono
        protected set
    var correo: String = correo
        protected set

    fun contacto(): String = "Tel: $telefono | Correo: $correo"

    // Polimorfismo: cada subclase redefine su descripción
    open fun describir(): String = "Usuario: $nombre"
}
