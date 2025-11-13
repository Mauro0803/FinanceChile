package com.example.financechile

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.financechile.data.AppDatabase
import com.example.financechile.data.Inversion
import com.example.financechile.data.InversionDao
// ¡Ya no se importan APIs de red!
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel que gestionará los datos y la lógica de negocio (el "cerebro" de la app).
 *
 * Hereda de 'AndroidViewModel' en lugar de 'ViewModel' para poder
 * acceder al 'Application Context', necesario para inicializar la base de datos Room.
 */
class InversionViewModel(application: Application) : AndroidViewModel(application) {

    /**
     * Instancia privada del DAO (Data Access Object).
     * Es nuestro "control remoto" para hablar con la base de datos Room.
     */
    private val dao: InversionDao = AppDatabase.getInstance(application).inversionDao()

    /**
     * Flujo de Datos Reactivo (StateFlow) que expone la lista de inversiones a la UI.
     *
     * La UI (Compose) "observa" este StateFlow.
     * Cuando 'dao.obtenerTodasLasInversiones()' detecta un cambio en la base de datos
     * (un Insert, Update o Delete), automáticamente "empuja" la nueva lista a la UI,
     * que se redibuja sola. Esta es la magia de Room + Flow + StateFlow.
     */
    val inversiones: StateFlow<List<Inversion>> = dao.obtenerTodasLasInversiones()
        .stateIn(
            scope = viewModelScope, // El scope de vida del ViewModel
            started = SharingStarted.WhileSubscribed(5000L), // Inicia solo si la UI está visible
            initialValue = emptyList() // Valor inicial mientras carga la DB
        )

    // (Esta variable ya no se usa activamente, pero la guardamos por si la necesitamos en el futuro)
    private var ultimoRefreshManualMs: Long = 0L

    /**
     * Bloque de inicialización: Se ejecuta una vez cuando el ViewModel se crea.
     */
    init {
        // Inicia el bucle "dormido" de sincronización
        sincronizarPrecios()
    }

    /**
     * Sincronización de precios (Automática)
     * --- ¡DESACTIVADA PERMANENTEMENTE! ---
     *
     * Esta función existía para llamar a las APIs (AlphaVantage, Finnhub, Finmarkets).
     * Como todas las APIs gratuitas fallaron (límites de cuota, falta de datos, errores 404),
     * la dejamos "dormida" para que no cause errores de red.
     * Ahora la app es 100% manual (vía WebView o IA).
     */
    private fun sincronizarPrecios() {
        viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                Log.d("FinanceViewModel", "Sincronización automática de API deshabilitada.")
                // Duerme por 1 hora para no hacer nada y no consumir recursos.
                delay(3600000L) // 1 hora
            }
        }
    }

    /**
     * Refresca una sola inversión manualmente
     * --- ¡DESACTIVADO PERMANENTEMENTE! ---
     *
     * Este era el botón (🔄) en la InversionCard.
     * Como la API está desactivada, esta función ya no hace nada
     * (y el botón fue eliminado/desactivado en la UI).
     */
    fun refrescarInversionManualmente(inversion: Inversion) {
        Log.w("FinanceViewModel", "[MANUAL] Sincronización de API deshabilitada.")
        // (No hace nada)
    }

    /**
     * Función CLAVE para la actualización manual (Paso 23 y 28).
     *
     * Recibe un "mapa" de precios (ID de Inversión -> Nuevo Precio) desde la UI
     * (ya sea desde la 'PantallaWeb' o la 'PantallaAnalisisIA')
     * y actualiza la base de datos.
     *
     * @param nuevosPrecios Un Map donde la Key es el 'id' de la Inversion y
     * el Value es el 'valorActual' (Double) nuevo.
     */
    fun actualizarPreciosManualmente(nuevosPrecios: Map<Int, Double>) {
        // Se ejecuta en un hilo secundario (IO) para no bloquear la UI
        viewModelScope.launch(Dispatchers.IO) {
            Log.d("FinanceViewModel", "Actualizando ${nuevosPrecios.size} precios manualmente...")

            val misInversiones = inversiones.value

            for (inversion in misInversiones) {
                // Busca si esta inversión tiene un precio nuevo en el mapa
                val nuevoPrecio = nuevosPrecios[inversion.id] // Busca por ID

                if (nuevoPrecio != null && nuevoPrecio != 0.0 && nuevoPrecio != inversion.valorActual) {
                    // Si encontramos un precio nuevo y es diferente, lo actualizamos
                    val inversionActualizada = inversion.copy(valorActual = nuevoPrecio)
                    dao.actualizarInversion(inversionActualizada)
                    Log.i("FinanceViewModel", "Precio manual actualizado para ${inversion.entidad}: $nuevoPrecio")
                }
            }
            Log.d("FinanceViewModel", "Actualización manual completada.")
        }
    }

    /**
     * Función pública llamada desde el 'FormularioRegistro' para guardar una nueva inversión.
     */
    fun agregarNuevaInversion(nuevaInversion: Inversion) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertarInversion(nuevaInversion)
        }
        // No necesitamos hacer nada más. El Flow de 'inversiones'
        // detectará esta nueva fila y la UI se actualizará sola.
    }

    /**
     * Función pública llamada desde la 'InversionCard' para eliminar una inversión.
     */
    fun eliminarInversion(inversion: Inversion) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.eliminarInversion(inversion)
        }
        // El Flow también detectará esta eliminación y actualizará la UI.
    }
}