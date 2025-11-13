📈 FinanceChile - App de Seguimiento de Inversiones



FinanceChile es una aplicación de Android nativa, construida 100% en Kotlin con Jetpack Compose, diseñada para el seguimiento de una cartera de inversiones.



La característica única de esta app es su solución híbrida (manual y asistida por IA) para la actualización de precios. Dado que las APIs de finanzas gratuitas (como Alpha Vantage o Finnhub) no ofrecen cobertura para tickers de la Bolsa de Santiago (ej: .SN o .SAN), esta app implementa un flujo de trabajo manual-automático para resolver el problema.



✨ Flujo de Usuario y Características Clave



La aplicación se divide en tres pantallas principales:



Pantalla de Visualización (PantallaWeb):



Al iniciar, la app abre un WebView (navegador interno) que carga directamente la página de bancoestado.finmarketslive.cl.



El usuario puede ver la tabla de "Constituyentes" (la fuente de la verdad) y tomar una captura de pantalla de los precios actuales.



Pantalla de Análisis de IA (PantallaAnalisisIA):



Al presionar el botón "Analizar Captura con IA", la app navega a la pantalla de IA y abre automáticamente la galería del usuario.



El usuario selecciona la captura de pantalla que acaba de tomar.



La app envía la imagen a la API de Google Gemini (gemini-1.5-flash).



Se utiliza un prompt de ingeniería para forzar a la IA a devolver un JSON estructurado ({"instrumentos": \[{"nombre": "...", "precio": "..."}]}) con los datos extraídos de la tabla.



Pantalla de Portafolio (AppInversiones):



Tras un análisis exitoso, la app actualiza automáticamente la base de datos Room con los nuevos precios extraídos del JSON.



El usuario es redirigido a su portafolio, donde ve todos sus "Valores Actuales" y "Ganancias/Pérdidas" actualizados al instante.



🛠️ Características Técnicas



100% Kotlin \& Jetpack Compose: UI moderna y reactiva.



Arquitectura MVVM: ViewModel (InversionViewModel) maneja la lógica de negocio.



Persistencia de Datos: Base de datos Room (AppDatabase) para guardar las inversiones de forma permanente.



Navegación: Navigation-Compose para manejar el flujo entre las 3 pantallas.



Asistencia de IA: Integración con la API de Google Gemini (Vision) para análisis de imágenes y extracción de datos a JSON (kotlinx.serialization).



WebView: Accompanist-WebView para mostrar la página de la corredora.



Utilidades: Coil para cargar imágenes en la UI.



🚀 Configuración e Instalación



Este proyecto utiliza una API Key de Google Gemini, la cual NO está incluida en el repositorio por razones de seguridad.



Para compilar y ejecutar el proyecto, sigue estos pasos:



1\. Obtén tu API Key de Gemini



Ve a Google AI Studio (aistudio.google.com).



Inicia sesión y crea un nuevo proyecto.



Haz clic en "Get API key" y genera una nueva clave. Cópiala.



2\. Configura tu Clave Secreta



Este proyecto está configurado para leer la API Key desde un archivo secrets.properties, que es ignorado por Git.



En la carpeta raíz de tu proyecto (al mismo nivel que app y gradle), crea un nuevo archivo llamado:

secrets.properties



Abre ese archivo y pega tu API Key de Gemini con el siguiente formato:



GEMINI\_API\_KEY=AQUÍ\_VA\_TU\_API\_KEY\_DE\_GEMINI





¡Eso es todo! El archivo app/build.gradle.kts ya está configurado para leer esta clave de forma segura e inyectarla en el BuildConfig.

