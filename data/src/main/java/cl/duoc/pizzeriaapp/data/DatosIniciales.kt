package cl.duoc.pizzeriaapp.data

import cl.duoc.pizzeriaapp.model.Bebida
import cl.duoc.pizzeriaapp.model.Combo
import cl.duoc.pizzeriaapp.model.IngredienteExtra
import cl.duoc.pizzeriaapp.model.Ingredientes
import cl.duoc.pizzeriaapp.model.Pizza
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.model.Repartidor
import cl.duoc.pizzeriaapp.service.Inventario

// Datos base con los que parte el día

fun crearInventario(): Inventario = Inventario(
    mapOf(
        Ingredientes.MASA to 40,
        Ingredientes.SALSA_TOMATE to 40,
        Ingredientes.QUESO to 80,
        Ingredientes.PEPPERONI to 60,
        Ingredientes.CHAMPINONES to 5
    )
)

fun crearMenu(): List<Producto> {
    val pepperoni = Pizza("Pepperoni", 8990, mapOf(
        Ingredientes.MASA to 1, Ingredientes.SALSA_TOMATE to 1, Ingredientes.QUESO to 2, Ingredientes.PEPPERONI to 3))
    val cuatroQuesos = Pizza("Cuatro Quesos", 9990, mapOf(
        Ingredientes.MASA to 1, Ingredientes.QUESO to 4))
    val vegetariana = Pizza("Vegetariana", 9490, mapOf(
        Ingredientes.MASA to 1, Ingredientes.SALSA_TOMATE to 1, Ingredientes.QUESO to 2, Ingredientes.CHAMPINONES to 2))
    val bebida = Bebida("Bebida 1.5L", 2490)
    val extraQueso = IngredienteExtra(Ingredientes.QUESO, 1200)
    val comboPareja = Combo("Combo Pareja", 19990, listOf(pepperoni, cuatroQuesos, bebida))
    // Extras que se pueden agregar a una pizza en el formulario de pedido (se agregan al final para no alterar el orden)
    val extraPepperoni = IngredienteExtra(Ingredientes.PEPPERONI, 1500)
    val extraChampinones = IngredienteExtra(Ingredientes.CHAMPINONES, 1300)
    return listOf(pepperoni, cuatroQuesos, vegetariana, bebida, extraQueso, comboPareja, extraPepperoni, extraChampinones)
}

// distanciaKm: distancia de cada repartidor al local al inicio del turno
fun crearRepartidores(): List<Repartidor> = listOf(
    Repartidor("Carlos", "+56 9 11112222", "carlos@pizzeria.cl", 4.0),
    Repartidor("María", "+56 9 33334444", "maria@pizzeria.cl", 1.5),
    Repartidor("Luis", "+56 9 55556666", "luis@pizzeria.cl", 0.8, disponible = false)
)