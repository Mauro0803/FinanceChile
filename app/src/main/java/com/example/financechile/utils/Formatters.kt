package com.example.financechile.utils

import java.text.NumberFormat
import java.util.Locale

/**
 * Formateador de moneda para valores ENTEROS (sin decimales).
 * Se usará para totales, ganancias, comisiones, etc.
 * Ejemplo: 123456.78 -> $ 123.457
 */
val clpFormatInteger: NumberFormat = NumberFormat.getCurrencyInstance(Locale("es", "CL"))
    .apply {
        maximumFractionDigits = 0 // No muestra decimales
        minimumFractionDigits = 0 // No fuerza decimales
    }

/**
 * Formateador de moneda para valores CON decimales.
 * Se usará para el "Valor por Acción" y "Valor Actual".
 * Ejemplo: 50000.0 -> $ 50.000,00
 */
val clpFormatDecimal: NumberFormat = NumberFormat.getCurrencyInstance(Locale("es", "CL"))
    .apply {
        maximumFractionDigits = 2 // Muestra 2 decimales
        minimumFractionDigits = 2 // Fuerza 2 decimales (para que 500 se vea 500,00)
    }