plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp) // Plugin de KSP (para Room)
    alias(libs.plugins.kotlin.serialization) // Plugin para JSON
}

// --- ¡CORRECCIÓN! ---
// Añadimos el import para la clase 'Properties'
import java.util.Properties

// --- ¡NUEVO (Paso de Seguridad)! ---
// 1. Cargar el archivo 'secrets.properties' (que está en .gitignore)
val secretsProperties = Properties() // Ahora podemos acortarlo
val secretsFile = rootProject.file("secrets.properties")
if (secretsFile.exists()) {
    try {
        secretsFile.inputStream().use { secretsProperties.load(it) }
    } catch (e: Exception) {
        println("No se pudo cargar secrets.properties: ${e.message}")
    }
}
// --- Fin del nuevo bloque ---

android {
    namespace = "com.example.financechile"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.financechile"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // --- ¡CAMBIO DE SEGURIDAD! ---
        // 2. Lee la clave del archivo properties y la inyecta en BuildConfig
        val geminiApiKey = secretsProperties.getProperty("GEMINI_API_KEY", "")
        buildConfigField("String", "GEMINI_API_KEY", "\"$geminiApiKey\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        // Alinear a Java 17
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        // Alinear a Java 17
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true // Habilita la generación de BuildConfig (para la API Key)
    }
}

dependencies {
    // --- AndroidX Core ---
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // --- Compose (BOM y UI) ---
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material.icons.extended) // Para iconos (AutoAwesome)

    // --- Lifecycle & ViewModel ---
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // --- Room (Base de Datos) ---
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler) // KSP para el compilador de Room

    // --- Navegación y WebView ---
    implementation(libs.androidx.navigation.compose) // Para el NavHost
    implementation(libs.accompanist.webview) // Para el WebView en Compose

    // --- IA, JSON y Carga de Imágenes ---
    implementation(libs.google.generativeai) // SDK de Gemini
    implementation(libs.coil.compose)        // Para mostrar la imagen
    implementation(libs.kotlinx.serialization.json) // Para parsear el JSON de la IA

    // --- Testing ---
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}