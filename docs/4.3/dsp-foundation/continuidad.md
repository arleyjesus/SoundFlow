# Compatibilidad de 16 KiB y continuidad

La firma Release y el APK Debug se comprobaron por separado en una máquina virtual creada para este ensayo. La imagen de Google Play para x86_64 se identifica como android-37.1, API 37. Se comprobó **getconf PAGE_SIZE = 16384** dentro del sistema. [Guía de Android sobre páginas de 16 KiB](https://developer.android.com/guide/practices/page-sizes).

El primer intento con GPU del host se detuvo sin que ADB llegara a estar disponible. El segundo usó SwiftShader, sin Vulkan, cuatro núcleos y 4096 MiB de RAM de invitado. El Release instalado mostró 4.3.0, código 50, ABI x86_64 y abrió Cadencia sin eventos de caída en esa comprobación. [Captura del arranque](capturas/arranque16.webp).

El ensayo utilizó Emulator 37.1.11, paquete system-images;android-37.1;google_apis_playstore_ps16k;x86_64, AVD aislado de 720 × 1440, 320 dpi y argumentos `-no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader -feature -Vulkan -cores 4`. Comprobar que sys.boot_completed sea 1 y getconf PAGE_SIZE sea 16384 antes de instalar. Usar instalaciones limpias separadas para Release y Debug. La imagen de sistema no se distribuye con el proyecto.

## Incidentes conservados

En los dos primeros arranques de instrumentación, AndroidJUnitRunner informó que el proceso había muerto antes de presentar resultados. No se cuentan como pasadas. El servicio lowmemorykiller del invitado registró dos terminaciones del UID de la app con prioridad 700 por umbral mínimo de memoria. Los PID 3690 y 6578 terminaron por señal 9. El segundo todavía figuraba como preinicializado y su ApplicationExitInfo dio LOW_MEMORY con 101 MB RSS. En el primer incidente el host también disponía de menos de 1 GiB de memoria física libre al inspeccionarlo. No hay evidencia suficiente para atribuir las dos muertes a un fallo JNI.

Tras liberar procesos en caché del emulador desechable y dejar terminar el arranque del sistema, las mismas clases completaron **12 de 12 pruebas** en 18,728 s, sin modificar binarios ni aserciones. Se incluyen MusicDspTest (4), SignalCoreTest (3) y ArtworkCacheTest (5). Es cobertura focalizada adicional. No reemplaza los ensayos de Android 7 y 15.

En la prueba de ExoPlayer de 30 bloques, cero fuera de plazo, el P95 fue de 2,2001 ms y el máximo de 4,7351 ms. La microprueba de 240 cuadros a 48 kHz sí excedió su presupuesto de 5 ms en el extremo. Máximo de 17,6894 ms para Rust y 45,6247 ms para Kotlin, con P99 respectivos de 1,1871 y 2,9389 ms. A 1024 cuadros los máximos fueron de 5,9218 y 6,5378 ms dentro de los 21,33 ms. Ver los [registros](mediciones.txt). Estas colas impiden prometer tiempo real estricto en bloques pequeños.

## Ensayo de cinco minutos

[ContinuidadTest.kt](ContinuidadTest.kt) genera un WAV estéreo local de 8 s a 48 kHz. ExoPlayer usa MusicRenderers y hace bucle con volumen de salida cero. Después de tres segundos iniciales, mantiene el mismo reproductor durante cinco ventanas. Al cambiar el modo puede terminar una rampa previa. Los tiempos de ejecución por bloque se miden después de obtener el búfer de salida y se comparan con la duración de las muestras de ese bloque. El contador de interrupciones procede del callback onAudioUnderrun de Media3. La CPU y PSS incluyen el proceso de instrumentación. El reloj del sistema invitado puede diferir del reloj físico.

Para reproducirlo, copiar esta prueba de forma temporal a app/src/androidTest/java/com/example/comarleyaetheraudio/data, compilar assembleDebugAndroidTest, instalar Debug y el APK de pruebas en un emulador vacío y seleccionar la clase completa com.example.comarleyaetheraudio.data.ContinuidadTest con AndroidJUnitRunner. Leer la etiqueta SF43Long. La sonda no está compilada en la aplicación. No instalar Debug en el teléfono con la versión estable.


| Modo | CPU ms | PSS KiB | Transiciones | Rust / bloques | P50 / P95 / P99 / máx. ms | Tardíos | Underruns |
|---|---:|---:|---:|---:|---:|---:|---:|
| off | 8567 | 201578 | 7 | 0 / 600 | 0,0620 / 0,2946 / 1,1782 / 4,6995 | 0 | 0 |
| active | 7470 | 201989 | 8 | 600 / 600 | 0,2515 / 0,8626 / 2,7131 / 6,2592 | 0 | 0 |
| bypass | 5929 | 203552 | 7 | 1 / 600 | 0,0485 / 0,1663 / 0,5991 / 0,7824 | 0 | 0 |
| active | 5561 | 201962 | 8 | 600 / 600 | 0,2318 / 0,7467 / 3,7197 / 15,4107 | 0 | 0 |
| off | 4633 | 203532 | 7 | 1 / 600 | 0,0439 / 0,1269 / 0,4460 / 1,7914 | 0 | 0 |

**Resultado.** Pasó la aserción de continuidad. En 300.018 ms de ventanas se observaron 3000 bloques y 37 transiciones, sin bloques tardíos ni underruns de Media3 en esta ejecución. Se contaron 1200 llamadas nativas en las ventanas activas y una adicional por cada rampa al volver a unidad. El peor bloque activo, 15,4107 ms, quedó dentro del presupuesto de su bloque. La CPU cayó también entre ambas ventanas apagadas. El orden y el calentamiento impiden estimar un porcentaje de ahorro. La PSS observada osciló entre 201.578 y 203.552 KiB. No sustituye un ensayo de horas ni descarta fugas lentas.

[Salida de la prueba](sostenida.txt) · [Estrés con controles y vídeo](reproduccion.md)
