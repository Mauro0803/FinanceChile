package com.example.financechile

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.WebView // Import para el WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome // Icono de IA
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
// Imports para la transformación de fecha
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.core.text.isDigitsOnly
// Imports para Navegación y WebView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
// Importamos NavHostController (devuelto por rememberNavController)
import androidx.navigation.NavHostController
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.financechile.data.Inversion
// Imports de nuestros formateadores
import com.example.financechile.utils.clpFormatDecimal
import com.example.financechile.utils.clpFormatInteger
import com.example.financechile.ui.theme.FinanceChileTheme
// Imports de Accompanist (WebView)
import com.google.accompanist.web.AccompanistWebViewClient
import com.google.accompanist.web.WebView
import com.google.accompanist.web.rememberWebViewState
import kotlinx.coroutines.launch
// (java.text.NumberFormat ha sido eliminado, ya no es necesario)

/**
 * Actividad Principal: El punto de entrada de la aplicación.
 * Define el tema, la superficie y, lo más importante, el
 * 'NavHost' (Controlador de Navegación) que maneja las 3 pantallas de la app.
 */
class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            FinanceChileTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {

                    // 1. Inicializa el NavController (controla el flujo entre pantallas)
                    val navController = rememberNavController()

                    // 2. Inicializa el ViewModel (lo compartiremos entre las 3 pantallas)
                    val appViewModel: InversionViewModel = viewModel()

                    // 3. Define el "Host" de navegación
                    NavHost(
                        navController = navController,
                        startDestination = "web_loader" // Inicia en la pantalla del WebView
                    ) {

                        // Pantalla 1: WebView (Solo para ver)
                        composable(route = "web_loader") {
                            PantallaWeb(navController = navController)
                        }

                        // Pantalla 2: Portafolio (Lista de Inversiones)
                        composable(route = "main_app") {
                            AppInversiones(
                                viewModel = appViewModel,
                                navController = navController
                            )
                        }

                        // Pantalla 3: Analizador de IA (Gemini)
                        composable(
                            route = "image_analyzer?autoLaunch={autoLaunch}",
                            arguments = listOf(navArgument("autoLaunch") { defaultValue = "false" })
                        ) { backStackEntry ->
                            val autoLaunch = backStackEntry.arguments?.getString("autoLaunch")?.toBoolean() ?: false
                            PantallaAnalisisIA(
                                navController = navController,
                                autoLaunch = autoLaunch,
                                viewModel = appViewModel // Le pasamos el ViewModel
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * PANTALLA 1: WebView de Finmarkets (Pantalla de Inicio).
 * Muestra la página web del banco y un botón grande para ir a la pantalla de IA.
 * Esta es la solución manual para ver los precios.
 */
@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaWeb(navController: NavController) {

    // --- Lógica del WebView ---
    val url = "https://bancoestado.finmarketslive.cl/www/index.html"
    val state = rememberWebViewState(url = url)
    val webViewClient = remember {
        object : AccompanistWebViewClient() {} // Cliente vacío
    }

    Scaffold(
        // Botón inferior
        bottomBar = {
            BottomAppBar(
                modifier = Modifier
                    .fillMaxWidth()
                    // 1. Hacemos la BARRA (padre) más alta
                    .height(250.dp),
                // 2. Añadimos padding a la barra
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 24.dp)
            ) {
                Button(
                    onClick = {
                        // Navega a la pantalla de IA y le dice que abra la galería
                        navController.navigate("image_analyzer?autoLaunch=true")
                    },
                    modifier = Modifier
                        // 3. El BOTÓN (hijo) llena la barra
                        .fillMaxSize()
                ) {
                    Text(
                        "Analizar Captura con IA",
                        // 4. Texto más grande
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
        }
    ) { paddingValues ->

        // --- LAYOUT DE PANTALLA COMPLETA ---
        // Solo el WebView
        WebView(
            state = state,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues), // Aplica el padding del Scaffold
            client = webViewClient,
            onCreated = { webview ->
                // Habilitamos JavaScript (necesario para que la página cargue los precios)
                webview.settings.javaScriptEnabled = true
            }
        )
    }
}


/**
 * PANTALLA 2: Portafolio Principal.
 * Muestra la lista de 'InversionCard' y el botón '+' para agregar nuevas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppInversiones(
    viewModel: InversionViewModel,
    navController: NavController // Usamos NavController para consistencia
) {
    val listaInversiones by viewModel.inversiones.collectAsState()

    var isSheetOpen by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("FinanceChile - Mis Inversiones") },
                actions = {
                    // Botón para ir a la pantalla de IA
                    IconButton(onClick = {
                        // Le decimos que autolance la galería
                        navController.navigate("image_analyzer?autoLaunch=true")
                    }) {
                        Icon(
                            Icons.Default.AutoAwesome, // Icono de IA
                            contentDescription = "Analizar Imagen con IA"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            // Botón '+' para abrir el formulario de registro
            FloatingActionButton(onClick = {
                isSheetOpen = true
            }) {
                Icon(Icons.Default.Add, contentDescription = "Agregar Inversión")
            }
        }
    ) { paddingValues ->
        // Lista 'Lazy' (eficiente) de tarjetas de inversión
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp)
        ) {
            items(listaInversiones) { inversion ->
                InversionCard(
                    inversion = inversion,
                    onEliminar = { viewModel.eliminarInversion(inversion) }
                    // El 'onRefrescar' se eliminó porque el botón ya no existe
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // Hoja Modal (BottomSheet) para el formulario de registro
        if (isSheetOpen) {
            ModalBottomSheet(
                sheetState = sheetState,
                onDismissRequest = { isSheetOpen = false }
            ) {
                FormularioRegistro(
                    viewModel = viewModel,
                    onClose = {
                        // Lógica para cerrar la hoja modal
                        scope.launch {
                            sheetState.hide()
                        }.invokeOnCompletion {
                            if (!sheetState.isVisible) {
                                isSheetOpen = false
                            }
                        }
                    }
                )
            }
        }
    }
}

/**
 * Formulario de Registro de Inversión (el que se muestra en el Modal).
 */
@Composable
fun FormularioRegistro(
    viewModel: InversionViewModel,
    onClose: () -> Unit
) {
    // Estados para cada campo del formulario
    var entidad by remember { mutableStateOf("") }
    var fechaCompra by remember { mutableStateOf("") }
    var montoInvertido by remember { mutableStateOf("") }
    var comision by remember { mutableStateOf("") }
    var cantidadComprada by remember { mutableStateOf("") }
    var valorPorAccion by remember { mutableStateOf("") }

    var errorMensaje by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .padding(16.dp)
            .verticalScroll(rememberScrollState()) // Permite scroll
    ) {
        Text("Registrar Nueva Compra", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 16.dp))

        // Ticker
        OutlinedTextField(
            value = entidad,
            onValueChange = { entidad = it },
            label = { Text("Símbolo Ticker (Ej: SQM-B o BCI)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))

        // Fecha de Compra (Formato DDMMAA)
        OutlinedTextField(
            value = fechaCompra,
            onValueChange = { newValue ->
                // Solo dígitos, máximo 6
                if (newValue.isDigitsOnly() && newValue.length <= 6) {
                    fechaCompra = newValue
                }
            },
            label = { Text("Fecha Compra (DDMMAA)") },
            placeholder = { Text("121125") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            visualTransformation = DateVisualTransformation() // Formato visual DD-MM-AA
        )
        Spacer(Modifier.height(8.dp))

        // Monto Invertido (Decimal)
        OutlinedTextField(
            value = montoInvertido,
            onValueChange = { montoInvertido = it },
            label = { Text("Monto Invertido (CLP)") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )
        Spacer(Modifier.height(8.dp))

        // Comisión (Decimal)
        OutlinedTextField(
            value = comision,
            onValueChange = { comision = it },
            label = { Text("Comisión (CLP)") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )
        Spacer(Modifier.height(8.dp))

        // Cantidad Comprada (Entero)
        OutlinedTextField(
            value = cantidadComprada,
            onValueChange = { cantidadComprada = it },
            label = { Text("Cantidad Comprada (Unidades)") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.height(8.dp))

        // Valor por Acción (Decimal)
        OutlinedTextField(
            value = valorPorAccion,
            onValueChange = { valorPorAccion = it },
            label = { Text("Valor por Acción (CLP)") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )
        Spacer(Modifier.height(16.dp))

        // Muestra de error (si existe)
        if (errorMensaje != null) {
            Text(errorMensaje!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp))
        }

        // Botón Guardar
        Button(
            onClick = {
                // Validación de datos (Acepta comas y puntos)
                val monto = montoInvertido.replace(',', '.').toDoubleOrNull()
                val com = comision.replace(',', '.').toDoubleOrNull() ?: 0.0
                val cant = cantidadComprada.toIntOrNull()
                val valAccion = valorPorAccion.replace(',', '.').toDoubleOrNull()

                // Validación de Fecha (DDMMAA)
                var formattedDate: String? = null
                if (fechaCompra.length == 6) {
                    val day = fechaCompra.substring(0, 2)
                    val month = fechaCompra.substring(2, 4)
                    val year = fechaCompra.substring(4, 6)
                    formattedDate = "$day-$month-20$year" // Asume "20xx"
                }

                // Si algo falta, muestra error
                if (entidad.isBlank() || formattedDate == null || monto == null || cant == null || valAccion == null) {
                    errorMensaje = "Error: Revisa los campos (la fecha debe tener 6 dígitos: DDMMAA)."
                } else {
                    // Si todo está OK, crea la Inversion y la guarda
                    errorMensaje = null
                    val nuevaInversion = Inversion(
                        entidad = entidad.uppercase(),
                        fechaCompra = formattedDate,
                        montoInvertido = monto,
                        comision = com,
                        montoTotal = monto + com,
                        cantidadComprada = cant,
                        valorPorAccion = valAccion,
                        valorActual = valAccion // Valor actual se pone igual al de compra
                    )

                    viewModel.agregarNuevaInversion(nuevaInversion)
                    onClose() // Cierra el formulario
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Guardar Inversión")
        }
        Spacer(Modifier.height(24.dp)) // Espacio al fondo
    }
}

/**
 * Card (Tarjeta) que muestra una Inversión individual
 * (Usa los formateadores Integer y Decimal)
 */
@Composable
fun InversionCard(
    inversion: Inversion,
    onEliminar: () -> Unit
    // El parámetro 'onRefrescar' ha sido eliminado
) {
    // --- Cálculos ---
    val valorActual = inversion.valorActual
    val valorTotalActual = valorActual * inversion.cantidadComprada
    val gananciaTotal = valorTotalActual - inversion.montoTotal

    // Define los colores (Verde/Rojo)
    val colorGanancia = if (gananciaTotal > 0) Color(0xFF4CAF50)
    else if (gananciaTotal < 0) Color(0xFFF44336)
    else MaterialTheme.colorScheme.onSurface

    val colorValorActual = if (valorActual > inversion.valorPorAccion) Color(0xFF4CAF50)
    else if (valorActual < inversion.valorPorAccion) Color(0xFFF44336)
    else MaterialTheme.colorScheme.onSurface

    // Estado para el diálogo de confirmación de borrado
    var mostrarDialogo by remember { mutableStateOf(false) }

    if (mostrarDialogo) {
        AlertDialog(
            onDismissRequest = { mostrarDialogo = false },
            title = { Text("Confirmar Eliminación") },
            text = { Text("¿Estás seguro de que deseas eliminar la inversión en '${inversion.entidad}'?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEliminar()
                        mostrarDialogo = false
                    }
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogo = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // --- Fila Superior: Ticker y Botón Eliminar ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = inversion.entidad, // Muestra el Ticker
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                // (Botón de Refresh eliminado)

                // --- Botón de Eliminar ---
                IconButton(
                    onClick = { mostrarDialogo = true }
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Eliminar Inversión",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // --- Fila 2: Datos de Compra ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Fecha Compra", style = MaterialTheme.typography.labelSmall)
                    Text(inversion.fechaCompra, style = MaterialTheme.typography.bodyMedium)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text("Invertido", style = MaterialTheme.typography.labelSmall)
                    // Formato Entero
                    Text(clpFormatInteger.format(inversion.montoInvertido), style = MaterialTheme.typography.bodyMedium)
                }
            }

            // --- Fila 3: Comisión y Total ---
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Comisión", style = MaterialTheme.typography.labelSmall)
                    // Formato Entero
                    Text(clpFormatInteger.format(inversion.comision), style = MaterialTheme.typography.bodyMedium)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text("Monto Total", style = MaterialTheme.typography.labelSmall)
                    // Formato Entero
                    Text(
                        clpFormatInteger.format(inversion.montoTotal),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Divider(modifier = Modifier.padding(vertical = 10.dp))

            // --- Fila 4: Métricas de Acciones ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Cantidad", style = MaterialTheme.typography.labelSmall)
                    Text(inversion.cantidadComprada.toString(), style = MaterialTheme.typography.headlineSmall)
                }
                Column(Modifier.weight(1.5f), horizontalAlignment = Alignment.End) {
                    Text("Valor Compra/Acción", style = MaterialTheme.typography.labelSmall)
                    // Formato Decimal (Como pediste)
                    Text(clpFormatDecimal.format(inversion.valorPorAccion), style = MaterialTheme.typography.bodyMedium)
                }

                Column(Modifier.weight(1.5f), horizontalAlignment = Alignment.End) {
                    Text("Valor ACTUAL", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    // Formato Decimal (Como pediste)
                    Text(
                        clpFormatDecimal.format(valorActual),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = colorValorActual
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // --- Fila 5: Ganancia Total ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Ganancia / Pérdida Total", style = MaterialTheme.typography.labelMedium)
                    // Formato Entero
                    Text(
                        clpFormatInteger.format(gananciaTotal),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorGanancia
                    )
                }
            }
        }
    }
}

/**
 * Clase de Transformación Visual para el campo de Fecha (DDMMYY -> DD-MM-AA).
 * Incluye la corrección del bug de "crash" (Paso 24).
 */
private class DateVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val inputText = text.text

        val formattedText = buildString {
            inputText.forEachIndexed { index, char ->
                append(char)
                if (index == 1 && inputText.length > 2) {
                    append('-')
                } else if (index == 3 && inputText.length > 4) {
                    append('-')
                }
            }
        }

        // Lógica de mapeo del cursor (corregida)
        val offsetMapping = object : OffsetMapping {

            override fun originalToTransformed(offset: Int): Int {
                // offset = posición del cursor en el texto original (ej: "1211")
                return when {
                    offset <= 1 -> offset
                    offset <= 3 -> offset + 1
                    offset <= 6 -> offset + 2
                    else -> 8
                }.coerceAtMost(formattedText.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                // offset = posición del cursor en el texto formateado (ej: "12-11")
                return when {
                    offset <= 2 -> offset
                    offset <= 5 -> offset - 1
                    offset <= 8 -> offset - 2
                    else -> 6
                }.coerceAtMost(inputText.length)
            }
        }

        return TransformedText(
            text = AnnotatedString(formattedText),
            offsetMapping = offsetMapping
        )
    }
}