# SoundFlow 4.1.2 · Experiencia y refinamiento visual

[Guía de uso](CAMBIOS.md) · [Validación y comparativas](PRUEBAS.md) · [Avisos de terceros](AVISOS-4.1.2.txt) · [Descarga](https://github.com/arleyjesus/SoundFlow/releases/tag/v4.1.2)

## Base técnica

La revisión parte de [v4.1.1](https://github.com/arleyjesus/SoundFlow/tree/v4.1.1) en main. Mantiene el paquete com.example.comarleyaetheraudio, la base de datos, los permisos de carpetas, el acceso restringido a órdenes de Media3 y la política de descarga. Los cambios se concentran en Compose. El selector de estilos usa una petición Coil de 400 píxeles para las cuatro vistas y dibuja las formas con componentes nativos. No crea sesiones ni reproductores adicionales.

El sistema de diseño favorece acciones directas y opciones avanzadas bajo demanda. SoundFlowDialog aplica los márgenes de Android y comparte presentación, desplazamiento y acciones entre formularios, confirmaciones y cuadros de información. KeyboardViewport reserva una altura finita para listas virtualizadas en horizontal con el teclado visible. Los paneles de listas, carpetas, artista y acciones se abren expandidos. Los filtros conservan la línea de controles separada del recuento. Las animaciones de selección respetan las preferencias de movimiento.

## Compilación y distribución

La [guía de ingeniería](../4.1.1/INGENIERIA.md) y la [descripción del canal](../4.1.1/DISTRIBUCION.md) documentan la cadena compartida. Para esta revisión utiliza el código 47 y la etiqueta v4.1.2. Mantén las salidas de cada versión separadas. Ejecuta las tareas locales de Gradle, el APK de Android Studio y el bundle de Android Studio en secuencia sobre el mismo árbol limpio. Las compilaciones concurrentes pueden reemplazar recursos intermedios de R8.

- Distribuye únicamente SoundFlow-4.1.2.apk junto a SHA256SUMS.txt y los avisos. El AAB, la compilación Debug y el mapa de desofuscación quedan fuera del canal.
- En una instalación existente, abre Perfil → Ajustes → Buscar actualización ahora. Confirma «Actualizar» cuando Android lo solicite. Evita desinstalar o borrar datos. Si Android rechaza la firma, conserva la instalación y verifica el origen del archivo.
- SoundFlow Core mantiene los límites de análisis, el contrato JNI y los binarios para armeabi-v7a, arm64-v8a, x86 y x86_64. Consulta [el código y el verificador](../../soundflow-core). El inspector analiza fragmentos del archivo local. Las mediciones de salida del dispositivo requieren hardware.
