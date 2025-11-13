package com.example.financechile.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Define la clase de la Base de Datos principal de la App.
 *
 * @Database le dice a Room que esta es una clase de base de datos.
 * entities = [Inversion::class] - Define qué tablas (Entidades) contendrá.
 * version = 1 - Es la versión de la base de datos. Si cambias la estructura (ej: añades una columna),
 * debes incrementar este número (y proveer una "migración").
 * exportSchema = false - Desactiva la exportación del esquema (para simplificar este proyecto).
 */
@Database(entities = [Inversion::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    // Room implementará esta función abstracta por nosotros y nos dará el DAO.
    abstract fun inversionDao(): InversionDao

    /**
     * 'companion object' nos permite crear métodos estáticos (accesibles desde
     * cualquier parte de la app) y crear un 'Singleton'.
     *
     * Un Singleton asegura que solo exista UNA instancia de la base de datos
     * en toda la aplicación, lo cual es crucial para el rendimiento y
     * evitar corrupción de datos.
     */
    companion object {

        // @Volatile asegura que el valor de INSTANCE esté siempre actualizado
        // y sea el mismo para todos los hilos (threads) de la app.
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Función pública para obtener la instancia única (Singleton) de la base de datos.
         * Es "thread-safe" (segura para hilos múltiples).
         */
        fun getInstance(context: Context): AppDatabase {
            // 'synchronized' asegura que solo un hilo a la vez pueda ejecutar
            // este bloque, previniendo que se creen dos instancias de la DB al mismo tiempo.
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "financechile_database" // Nombre del archivo de la base de datos
                )
                    // Añade el Callback para poblar datos solo la primera vez
                    .addCallback(AppDatabaseCallback())
                    .build()

                INSTANCE = instance
                instance
            }
        }
    }

    /**
     * Callback privado para poblar la base de datos la primera vez que se crea.
     */
    private class AppDatabaseCallback : RoomDatabase.Callback() {
        /**
         * Se llama solo cuando la base de datos es creada por primera vez
         * (es decir, el archivo 'financechile_database' no existía).
         */
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)

            // Obtenemos la instancia y lanzamos una Coroutine para insertar los datos
            // en un hilo secundario (Dispatchers.IO).
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    populateDatabase(database.inversionDao())
                }
            }
        }

        /**
         * Inserta los datos de ejemplo (definidos en Inversion.kt)
         * si la base de datos está vacía.
         */
        suspend fun populateDatabase(inversionDao: InversionDao) {
            // Usamos la función del DAO para contar
            if (inversionDao.contarInversiones() == 0) {
                // Si no hay datos, insertamos la lista de ejemplo
                listaEjemploInversiones.forEach { inversion ->
                    inversionDao.insertarInversion(inversion)
                }
            }
        }
    }
}