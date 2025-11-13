package com.example.financechile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect // Para el auto-lanzamiento
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage // Librería para mostrar imágenes
import com.google.ai.client.generativeai.GenerativeModel
// Imports simplificados (sin Tool, Schema, etc.)
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable // Imports para JSON
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString

// --- Configuración del Modelo de IA (Gemini) ---

/**
 * Define la estructura del JSON que esperamos que la IA
 * extraiga de la imagen.
 */
@Serializable
data class InstrumentoIA(
    val nombre: String, // Ej: "SQM-B"
    val precio: String  // Ej: "49.319,00"
)
@Serializable
data class ListaInstrumentosIA(
    val instrumentos: List<InstrumentoIA>
)

/**
 * Inicializa el modelo generativo de Gemini.
 * Usamos el modelo 'flash' (rápido) y le pasamos nuestra API Key
 * (que está guardada de forma segura en el BuildConfig).
 */
val generativeModel = GenerativeModel(
    modelName = "gemini-2.5-flash", // Modelo multimodal (corregido por ti)
    apiKey = BuildConfig.GEMINI_API_KEY,
)

/**
 * PANTALLA 3: Análisis de IA (Gemini).
 * Esta pantalla permite al usuario seleccionar una imagen de su galería,
 * enviarla a la IA de Gemini para análisis, y luego usar el JSON resultante
 * para actualizar el portafolio.
 *
 * @param navController Controlador de navegación para volver atrás.
 * @param autoLaunch Si es 'true', abre la galería de fotos automáticamente.
 * @param viewModel El ViewModel principal (compartido) para actualizar la DB.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaAnalisisIA(
    navController: NavController,
    autoLaunch: Boolean = false,
    viewModel: InversionViewModel // Recibe el ViewModel
) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // --- Estados ---
    var imagenUri by remember { mutableStateOf<Uri?>(null) }

    // El prompt (instrucción) que le daremos a la IA
    val promptUsuario by remember {
        mutableStateOf(
            "Analiza esta imagen, es una tabla de acciones. " +
                    "Extrae los campos 'Nombre' y 'Precio' de la tabla. " +
                    "Quiero que tu respuesta sea *únicamente* un objeto JSON, sin ningún texto introductorio como 'Claro, aquí tienes el JSON:'. " +
                    "El formato debe ser exactamente: {\"instrumentos\": [{\"nombre\": \"NOMBRE_ACCION\", \"precio\": \"PRECIO_ACCION\"}, ...]}"
        )
    }
    var respuestaIA by remember { mutableStateOf("") } // Contendrá el JSON (como texto) o el error
    var estaCargando by remember { mutableStateOf(false) }

    /**
     * Función principal que se llama para analizar la imagen.
     * Es 'suspend' (se llama desde una Coroutine) y es automática.
     * @param uriDeImagen La Uri de la imagen seleccionada por el usuario.
     */
    fun analizarImagen(uriDeImagen: Uri) {

        scope.launch {
            estaCargando = true
            respuestaIA = ""
            try {
                // 1. Convertir la Uri de la imagen en un Bitmap
                val bitmap = uriToBitmap(context, uriDeImagen)

                // 2. Crear el "prompt"
                val inputContent = content {
                    image(bitmap)
                    text(promptUsuario)
                }

                // 3. Llamar a la API de Gemini
                val response = generativeModel.generateContent(inputContent)

                val jsonResponse = response.text

                if (jsonResponse != null) {
                    Log.d("AnalisisIA", "Respuesta de IA (texto): $jsonResponse")

                    // Limpiamos el texto (por si la IA añade "```json")
                    val cleanedJson = jsonResponse
                        .replace("```json", "")
                        .replace("```", "")
                        .trim()

                    try {
                        // 4. Parsear el JSON
                        val parsedJson = Json.decodeFromString<ListaInstrumentosIA>(cleanedJson)

                        // --- ¡LÓGICA AUTOMÁTICA DE ACTUALIZACIÓN! ---

                        // 5. Obtener la lista de acciones del usuario (desde la DB)
                        val misInversiones = viewModel.inversiones.value

                        // 6. Crear un mapa de búsqueda del JSON de la IA (Nombre -> Precio)
                        val mapaPreciosIA = parsedJson.instrumentos
                            .mapNotNull { inst ->
                                // Limpiar el precio (ej: "49.319,00" -> 49319.0)
                                val precioLimpio = inst.precio
                                    .replace(".", "")    // Quita separador de miles
                                    .replace(',', '.')   // Cambia coma decimal
                                    .toDoubleOrNull()

                                if (precioLimpio != null) {
                                    inst.nombre to precioLimpio
                                } else {
                                    null
                                }
                            }.toMap()

                        // 7. Crear el mapa que el ViewModel necesita (ID de Inversión -> Precio Limpio)
                        val mapaParaViewModel = mutableMapOf<Int, Double>()
                        for (inversion in misInversiones) {
                            // Buscar el precio por el 'entidad' (ticker, ej: "SQM-B")
                            val nuevoPrecio = mapaPreciosIA.entries.find { (nombreIA, _) ->
                                nombreIA.equals(inversion.entidad, ignoreCase = true)
                            }?.value

                            if (nuevoPrecio != null && inversion.id != null) {
                                mapaParaViewModel[inversion.id!!] = nuevoPrecio
                            }
                        }

                        // 8. Llamar al ViewModel para actualizar la DB
                        if (mapaParaViewModel.isNotEmpty()) {
                            Log.d("AnalisisIA", "Enviando ${mapaParaViewModel.size} actualizaciones al ViewModel.")
                            viewModel.actualizarPreciosManualmente(mapaParaViewModel)
                        }

                        // 9. Volver al portafolio (¡Automáticamente!)
                        navController.navigate("main_app") {
                            popUpTo(navController.graph.startDestinationId) {
                                inclusive = true
                            }
                        }

                    } catch (e: Exception) {
                        // El 'try' falló: La IA no devolvió un JSON válido
                        Log.w("AnalisisIA", "La IA no devolvió un JSON válido. Respuesta: $cleanedJson")
                        respuestaIA = "Respuesta (no es JSON válido):\n$cleanedJson"
                        estaCargando = false // Detener la carga
                    }

                } else {
                    respuestaIA = "La IA no devolvió respuesta de texto."
                    estaCargando = false // Detener la carga
                }

            } catch (e: Exception) {
                Log.e("AnalisisIA", "Error al llamar a Gemini: ${e.message}", e)
                respuestaIA = "Error: ${e.message}"
                estaCargando = false // Detener la carga
            }
            // (El 'finally' se elimina para que 'estaCargando'
            // solo se ponga en 'false' si hay un error)
        }
    }

    // --- Lanzador del Selector de Imágenes (con auto-análisis) ---
    val selectorDeFotos = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            imagenUri = uri // Guarda la Uri para mostrarla en la UI
            respuestaIA = ""

            // ¡Llama a la función de análisis inmediatamente!
            analizarImagen(uri)

        } else {
            // Si el usuario cancela la selección (presiona "atrás")
            if (autoLaunch) {
                // Vuelve a la pantalla anterior (el WebView)
                navController.popBackStack()
            }
        }
    }

    // --- Lógica de Auto-Lanzamiento (para el botón del WebView) ---
    // Se ejecuta 1 sola vez cuando esta pantalla se compone
    LaunchedEffect(Unit) {
        if (autoLaunch) {
            // Si venimos del botón '✨', abre la galería inmediatamente
            selectorDeFotos.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    }


    // --- Interfaz de Usuario (UI) ---
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Análisis de IA (Gemini)") },
                navigationIcon = {
                    // Botón para volver manualmente
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()), // Permite scroll
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {

            // --- 1. Botón para seleccionar imagen (Manual) ---
            Button(onClick = {
                selectorDeFotos.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }) {
                Text("Seleccionar Imagen")
            }

            Spacer(Modifier.height(16.dp))

            // --- 2. Visor de la Imagen seleccionada ---
            if (imagenUri != null) {
                AsyncImage(
                    model = imagenUri,
                    contentDescription = "Imagen seleccionada",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp),
                    contentScale = ContentScale.Fit
                )
            } else {
                Text("Por favor, selecciona una imagen de tu galería.")
            }

            // --- 3. Campo de texto para el Prompt (¡Oculto!) ---
            // (Eliminado de la UI)

            Spacer(Modifier.height(16.dp)) // Espacio que reemplaza al prompt

            // --- 4. Botón para (Volver a) Analizar ---
            Button(
                onClick = {
                    if (imagenUri != null) {
                        analizarImagen(imagenUri!!)
                    }
                },
                enabled = !estaCargando && imagenUri != null
            ) {
                Text("Volver a Analizar")
            }

            Spacer(Modifier.height(24.dp))

            // --- 5. Respuesta de la IA (Carga o Error) ---
            if (estaCargando) {
                CircularProgressIndicator()
            } else if (respuestaIA.isNotEmpty()) {

                // Si llegamos aquí, significa que el 'try' falló (el JSON no fue válido).
                // Si el 'try' hubiera funcionado, ya habríamos navegado a la otra pantalla.

                // ERROR: La IA devolvió un texto, no un JSON válido
                Text(
                    text = respuestaIA, // Muestra el mensaje de error
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error, // Color rojo para el error
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}


/**
 * Función de Utilidad para convertir una Uri (de la galería) en un Bitmap (para la IA).
 */
private fun uriToBitmap(context: Context, uri: Uri): Bitmap {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        // Para Android 9 (P) y superior
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source)
    } else {
        // Para versiones antiguas de Android
        @Suppress("DEPRECATION")
        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
    }.copy(Bitmap.Config.ARGB_8888, true) // Asegura que sea mutable
}