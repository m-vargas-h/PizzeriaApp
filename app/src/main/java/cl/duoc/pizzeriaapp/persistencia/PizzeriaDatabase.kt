package cl.duoc.pizzeriaapp.persistencia

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// Base de datos local de la app; en el avance 3 se agrega la tabla del historial de pedidos
@Database(entities = [UsuarioEntity::class], version = 1, exportSchema = false)
abstract class PizzeriaDatabase : RoomDatabase() {

    abstract fun usuarioDao(): UsuarioDao

    companion object {
        private const val NOMBRE = "pizzeria.db"

        // Una sola instancia (la crea AppContainer)
        // fallbackToDestructiveMigration: en desarrollo, al subir la versión se recrea la base
        fun crear(context: Context): PizzeriaDatabase =
            Room.databaseBuilder(context.applicationContext, PizzeriaDatabase::class.java, NOMBRE)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
