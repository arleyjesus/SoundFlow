# 04 · Búsqueda híbrida y mediciones

**Decisión para 4.1.** Mantener literal Kotlin por defecto, aproximada Kotlin a elección y Rust como piloto. La coincidencia ordenada fue idéntica en el conjunto de prueba. La mediana de la aproximada nativa no superó a Kotlin en ninguno de los tres tamaños del teléfono. La rapidez aislada del algoritmo no compensa necesariamente el transporte, la construcción y el recorrido de filas.

## Contrato

Buscar → botón Literal → Aproximada o Rust · JNI. Esta última opción se compila solo en debug con `-PsfRust=true`. Para salir, elegir Literal o Aproximada. La aplicación Kotlin no contiene libsflab. El modo elegido se guarda con el estado de la pantalla. No cambia el almacenamiento ni el reproductor.

La vía literal visible conserva la coincidencia de subcadena sin distinguir mayúsculas y recorre directamente la lista, priorizando igualdad. La vía aproximada construye un índice fuera del hilo de UI. Normaliza en Kotlin con Locale.ROOT, NFD y eliminación de marcas. Todas las ABI reciben los mismos puntos de código. Se ordenan igualdades, subcadenas y después distancia de edición 1 o 2, manteniendo el orden del catálogo en empates. Título, artista y álbum son campos independientes. En álbumes se agrupa por artista y álbum.

Las consultas aproximadas de una palabra de 3 a 32 puntos de código admiten un cambio, o dos desde siete caracteres. Las demás conservan coincidencia textual normalizada. La parte aproximada limita los candidatos a 96 palabras de 2 a 32 puntos por campo. El texto completo se conserva para subcadena. Eliminar marcas puede confluir lenguas distintas, por ejemplo n y ñ. Falta evaluar colación por idioma y grafemas formados por varias secuencias. Al cambiar el catálogo se reconstruye una nueva revisión. Se cancela cada 64 registros y antes de cada lote de hasta 512 términos. Las agrupaciones finales de Compose todavía son una pasada completa.

## ART en teléfono físico

Sesión USB ARM64, API 37, páginas de 4 KiB. Se usó dalvikvm con el código del índice de la app y biblioteca compilada, bajo un directorio temporal único, sin instalar APK ni leer la colección personal. [Datos de la ejecución](evidencia/arm.csv). Diez consultas en orden fijo por modo, una vuelta de calentamiento y tres medidas. p50 y p95 en milisegundos por rango más próximo. Se comparan posiciones completas, no solo el hash final. Mezcla de tildes, palabra errónea, campo artista, álbum, título largo, coincidencia frecuente y ausente. El conjunto sintético contiene texto repetido y favorece la reutilización de vocabulario.

|Filas|Índice ms|Δ heap KiB|Literal del índice p50 / p95|Kotlin aprox. p50 / p95|Rust JNI p50 / p95|
|---:|---:|---:|---:|---:|---:|
|1.000|136,97|1.248|0,16 / 0,56|0,25 / 0,76|0,39 / 0,45|
|10.000|567,56|3.796|1,00 / 1,64|1,62 / 2,23|1,79 / 2,65|
|50.000|2.517,36|19.152|5,72 / 8,31|8,05 / 10,95|9,22 / 20,65|

El Δ de heap administrado obtenido tras solicitar GC solo estima memoria retenida. No incluye el pico nativo, el decodificador ni toda la UI. La columna literal del arnés consulta campos ya normalizados. La pantalla definitiva usa una ruta literal directa que evita el coste inicial del índice. Estos datos no miden gestos ni repintado.

## Compose en Android 35

[36 muestras](evidencia/ui35.csv) en x86_64, resolución de 900 × 1950. SearchFlowTest alimenta SearchScreen, introduce el texto mediante semántica, espera la fila que tiene título y artista y comprueba visibilidad. Después pulsa y comprueba ID 0. Los tiempos incluyen sincronización de prueba, actualización de Compose, render y espera de la aserción. No miden el intervalo físico entre pulsar una tecla y emitir fotones. La primera ejecución se descartó porque el texto también estaba en la entrada editable. El selector corregido identifica inequívocamente la fila pulsable.

|Filas|Literal primera / mediana de 3|Kotlin primera / mediana de 3|Rust primera / mediana de 3|
|---:|---:|---:|---:|
|1.000|819 / 319 ms|555 / 283 ms|635 / 234 ms|
|10.000|373 / 266 ms|1.575 / 211 ms|305 / 240 ms|
|50.000|396 / 313 ms|6.979 / 302 ms|477 / 250 ms|

La creación arranca al seleccionar modo. La primera entrada Kotlin espera buena parte del índice y Rust reutiliza el ya creado. No comparar esos dos primeros tiempos como aceleración. Las tres repeticiones posteriores son exploratorias. La muestra procede del piloto previo al ajuste final de contraste y ordenación. SF03 debería alternar el orden de modos, instrumentar cuadros físicos, registrar PSS y energía por dispositivo y comprobar accesibilidad durante construcción. La espera inicial es suficientemente larga para desaconsejar el uso automático.

## Cómo interpretar la diferencia entre teléfono y emulador

El móvil midió la consulta sobre un índice en memoria en ART ARM64. El emulador x86_64 midió desde una acción de prueba hasta la aparición de la fila, con Compose y esperas de sincronización. No se puede atribuir la diferencia a la arquitectura del procesador. También varían las consultas, el calentamiento, la carga del equipo anfitrión, los temporizadores y la cantidad de muestras. La mediana observada de 250 ms frente a 302 ms en la UI para 50.000 pistas se obtuvo de tres repeticiones y con un índice compartido. No prueba que el motor JNI sea más rápido.

En ARM, la diferencia observada entre medianas de la consulta aproximada fue de +1,17 ms para JNI a 50.000 filas. Esa diferencia incluye más trabajo que el cruce de lenguaje. SearchIndex empaqueta largos y puntos de código en un IntArray nuevo por lote. La llamada cruza JNI, Rust copia y valida los marcos, calcula distancias y devuelve puntuaciones. Kotlin comprueba rangos y vuelve a recorrer las filas para ordenarlas. No se cronometró por separado el puente. El efecto de esas copias es una hipótesis comprobable, no una causa medida.

Para SF03, medir por separado preparación, ida y vuelta con identidad, cálculo, clasificación y primer fotograma visible. Usar las mismas consultas en ambos equipos y alternar aleatoriamente el orden. Comparar lotes de 64, 256 y 512 con reutilización de búferes, revisiones incrementales y cancelación sin compartir memoria mutable entre búsquedas. Conservar la consulta literal mientras se prepara el índice. Registrar también memoria residente y pausas de GC. El coste inicial de 2.517 ms en el núcleo físico y la primera espera de 6.979 ms en Compose aconsejan priorizar la indexación antes de optimizar milisegundos de distancia de edición.

## Frontera JNI y reproducción de resultados

El código [Rust](../../experiments/sf01/src/lib.rs) contiene un único punto de entrada unsafe JNI. Comprueba punteros nulos y disponibilidad de funciones, tamaño y reserva, excepciones tras copia, modo, longitudes, puntos Unicode y sobrantes. Se copian arrays de enteros locales. No se retienen referencias VM, cadenas, URI ni punteros entre invocaciones. El núcleo usa una fila de 33 posiciones. Un error de carga o enlace conduce a Kotlin. Resultado negativo o puntuación fuera de rango vuelven al kernel Kotlin. Los fallos fatales nativos y OOM de la VM no pueden recuperarse con un catch. La compilación release de Rust aborta ante panic. Mantener el piloto separado y considerar fuzzing de marcos con sanitizadores antes de ampliar.

Se ejecutaron pruebas de edición, escalares Unicode, marcos incompletos e inválidos y picos saturados. El arnés ART invoca también una entrada con valor negativo. El test JVM de fallback se ejecuta sin biblioteca JNI. No se inyectó una caída real dentro del proceso del teléfono.

- En Windows, compilar el piloto según [la guía de instalación](08-instalacion.md). En el entorno de desarrollo con Kotlin 2.2.10 en caché, ejecutar `./experiments/sf02/benchmark.ps1 -Device SERIAL_DE_PRUEBA`. Verificar la selección previamente. El arnés limpia sus dos archivos temporales al salir.
- Para UI, instalar piloto y su APK de pruebas solo en entorno aislado. Ejecutar `adb -s SERIAL_DE_PRUEBA shell am instrument -w -e sf02Large true -e class com.example.comarleyaetheraudio.presentation.SearchFlowTest com.example.comarleyaetheraudio.test/androidx.test.runner.AndroidJUnitRunner`. Leer `adb -s SERIAL_DE_PRUEBA logcat -d -s SF02BENCH:I`.
- El piloto añade 1.132.577 bytes al debug, cerca de 4,29 %. Se verificó el símbolo, LOAD ELF con alineación mínima de 16 KiB y ZIP APK con zipalign -P 16. Se ejecutó JNI en ARM64 de 4 KiB y en x86_64. ARM de 16 KiB, armeabi-v7a y x86 reales siguen pendientes. [Guía de Android](https://developer.android.com/guide/practices/page-sizes).
