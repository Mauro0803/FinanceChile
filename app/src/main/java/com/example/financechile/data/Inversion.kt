package com.example.financechile.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Define el modelo de datos para una Inversión.
 * Esta es la "tabla" (Entity) que Room usará en la base de datos.
 *
 * @param id ID único autogenerado por Room.
 * @param entidad El Símbolo/Ticker de la acción (Ej: "SQM-B").
 * @param fechaCompra Fecha de la compra (Ej: "12-11-2025").
 * @param montoInvertido Monto en CLP (Ej: 500000.0).
 * @param comision Costo de la operación en CLP.
 * @param montoTotal La suma de montoInvertido + comision.
 * @param cantidadComprada El número de acciones (Ej: 10).
 * @param valorPorAccion El costo unitario al momento de la compra.
 * @param valorActual El valor de mercado actual (actualizado manualmente o por IA).
 */
@Entity(tableName = "inversiones")
data class Inversion(
    @PrimaryKey(autoGenerate = true)
    val id: Int? = null,
    val entidad: String,
    val fechaCompra: String,
    val montoInvertido: Double,
    val comision: Double,
    val montoTotal: Double,
    val cantidadComprada: Int,
    val valorPorAccion: Double,
    val valorActual: Double
)

/**
 * Lista de datos de ejemplo.
 * Room usará esto para poblar la base de datos *solo la primera vez*
 * que la app se instale, para que el usuario no vea una lista vacía.
 */
val listaEjemploInversiones = listOf(
    Inversion(
        id = 1,
        entidad = "SQM-B", // Usamos Tickers reales
        fechaCompra = "10-05-2024",
        montoInvertido = 500000.0,
        comision = 1500.0,
        montoTotal = 501500.0,
        cantidadComprada = 10,
        valorPorAccion = 50000.0,
        valorActual = 49300.0
    ),
    Inversion(
        id = 2,
        entidad = "BCI", // Usamos Tickers reales
        fechaCompra = "01-04-2024",
        montoInvertido = 1200000.0,
        comision = 3000.0,
        montoTotal = 1203000.0,
        cantidadComprada = 45,
        valorPorAccion = 26666.0,
        valorActual = 27100.0
    )
)