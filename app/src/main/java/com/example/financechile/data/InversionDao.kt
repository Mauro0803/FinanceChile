package com.example.financechile.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * DAO (Data Access Object) para la tabla 'inversiones'.
 * Define las operaciones de base de datos permitidas.
 * Room implementará automáticamente el código para estas funciones.
 */
@Dao
interface InversionDao {

    /**
     * Inserta una nueva inversión en la base de datos.
     * La palabra clave 'suspend' indica que debe llamarse desde una Coroutine.
     */
    @Insert
    suspend fun insertarInversion(inversion: Inversion)

    /**
     * Actualiza una inversión existente.
     * Room usa la PrimaryKey (id) del objeto para encontrar la fila a actualizar.
     */
    @Update
    suspend fun actualizarInversion(inversion: Inversion)

    /**
     * Elimina una inversión de la base de datos.
     * Room usa la PrimaryKey (id) del objeto para encontrar la fila a eliminar.
     */
    @Delete
    suspend fun eliminarInversion(inversion: Inversion)

    /**
     * Obtiene todas las inversiones ordenadas por ID (de más nueva a más antigua).
     * Retorna un 'Flow', lo que significa que la UI se actualizará automáticamente
     * si los datos cambian (Insert, Update o Delete). Esta es la magia de Room + Flow.
     */
    @Query("SELECT * FROM inversiones ORDER BY id DESC")
    fun obtenerTodasLasInversiones(): Flow<List<Inversion>>

    /**
     * Cuenta cuántas inversiones hay en la tabla.
     * Lo usamos para decidir si poblamos la base de datos con datos de ejemplo
     * la primera vez que se abre la app.
     */
    @Query("SELECT COUNT(*) FROM inversiones")
    suspend fun contarInversiones(): Int
}