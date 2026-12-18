package cl.duoc.pizzeriaapp.model

// Tamaño de una pizza: ajusta el precio base y los ingredientes que se descuentan del inventario
// porcentajePrecio: sobre el precio del menú (Mediana = precio del menú)
// multiplicadorIngredientes: la Familiar usa el doble de cada ingrediente
enum class TamanoPizza(
    val descripcion: String,
    val porcentajePrecio: Int,
    val multiplicadorIngredientes: Int
) {
    PERSONAL("Personal", 75, 1),
    MEDIANA("Mediana", 100, 1),
    FAMILIAR("Familiar", 150, 2)
}
