# SoundFlow 4.1.1 · distribución en GitHub

[Visor local](index.html) · [Cambios](CAMBIOS.md) · [Validación](PRUEBAS.md) · [Compilación y Rust](INGENIERIA.md) · [Distribución](DISTRIBUCION.md) · [Identidad](../brand/README.md)

El [código de aplicación 1184f56](https://github.com/arleyjesus/SoundFlow/commit/1184f568a06f3561f3e9d342a4371923f2786927) identifica los binarios firmados del código 46. Los cambios posteriores de presentación y evidencia no alteran la aplicación. La rama de preparación es `release/4.1.1`. El APK y el AAB se firmaron con la identidad histórica mediante el asistente de Android Studio. [Publicación y licencias](https://github.com/arleyjesus/SoundFlow/releases/tag/v4.1.1).

| Control | Evidencia |
|---|---|
| Identidad | Cadencia aprobada, cuatro alias y [comparativa final](../brand/cadencia/definitiva.png) |
| Aplicación | Una línea de producto con Kotlin y Rust. Git conserva los antecedentes del piloto |
| Datos | Room 2 → 3. Actualizaciones aisladas desde 42 y 45 con comprobación de preferencias, historial, permisos y relaciones |
| Calidad | 176 pruebas JVM, 5 del núcleo y 88 instrumentadas en cada una de las API 24 y 35. [Registro verificable](validacion.json) |
| Distribución | Un APK universal, las huellas y los avisos de terceros. Bundle y Debug se conservan por separado |

### Recorrido

Abre `index.html` desde el repositorio local para recorrer capturas y comparar los ajustes de Prisma. En GitHub usa los documentos enlazados o el [README principal](../../README.md). Las imágenes muestran pantallas nativas capturadas con un catálogo sintético. Se redujo la resolución para distribución.

### Estado del entorno

Un solo proyecto activo. Las herramientas Rust y NDK están fuera del árbol versionado. Los directorios históricos de firma y el trabajo local con configuración privada se conservan separados. [Inventario y excepciones](ALMACENAMIENTO.md). No se publican binarios, perfiles privados, almacenes o mapas R8 en el árbol fuente.
