# 04 · Rust detrás de un contrato pequeño

**Decisión propuesta, sin integrar.** Solo merece un piloto adicional la búsqueda aproximada de palabras por lotes. Kotlin conservaría la búsqueda literal, la normalización de texto, el orden por relevancia, la cancelación y el acceso a Room. La segunda prueba, los picos de PCM, fue una buena razón para conservar Kotlin. No hay biblioteca experimental dentro de la aplicación.

## Qué se midió

En [el laboratorio](../../experiments/sf01/) hay dos algoritmos utilizables, con referencia Kotlin y comprobación de todos los resultados. El primero calcula distancia de Levenshtein, con cero, una o dos ediciones o un descarte de valor tres. Compara palabras de 1 a 32 puntos de código con rechazo por longitud y mínimo de fila. No compara grafemas. El contrato requiere normalización previa común. El segundo calcula el pico absoluto saturado por cada 256 muestras mono enteras, incluyendo la última ventana parcial. Es una envolvente de navegación, sin FFT ni decodificación. Ninguno escribe tags ni observa el micrófono.

Entradas sintéticas iguales en ambas rutas. Consulta *esmeralda* y ciclo determinista de catorce palabras con tildes, errores, exactas y un carácter suplementario. PCM de 16 bits expandido a Int, pseudoaleatorio con semilla 43. La generación y el empaquetado inicial están fuera del intervalo cronometrado. 300 lotes aleatorios de paridad con 24 comparaciones cada uno y rechazo de trama malformada antes de medir. Quince calentamientos, 31 pares alternando el orden, p50 y p95 por rango más cercano. Cada vuelta comprueba igualdad elemento por elemento. Kotlin reutiliza la salida igual que el llamador JNI. Se miden separadamente el núcleo Rust, llamada completa y una operación de transporte que copia entrada y devuelve ceros. El transporte incluye reserva, reloj y copia, por lo que no equivale al coste de solo saltar a JNI.

### Medianas en milisegundos

|Carga|JVM 21 Win K / JNI|ART 35 K / JNI|ART 37 K / JNI|Núcleo Rust 37|Transporte 37|p95 K / JNI 37|
|---|---:|---:|---:|---:|---:|---:|
|1 palabra|0,0009 / 0,0005|0,024 / 0,071|0,015 / 0,044|0,015|0,044|0,038 / 0,148|
|1.000|0,228 / 0,096|0,318 / 0,216|0,237 / 0,138|0,105|0,047|0,396 / 0,481|
|10.000|2,262 / 0,954|3,167 / 2,008|2,551 / 1,388|0,940|0,468|3,076 / 1,822|
|50.000|11,334 / 5,208|15,630 / 9,907|12,472 / 7,676|5,087|2,600|13,399 / 8,350|
|PCM 48.000|0,175 / 0,048|0,134 / 0,315|0,081 / 0,257|0,034|0,255|0,399 / 0,335|
|PCM 480.000|0,340 / 0,880|1,111 / 2,809|0,585 / 2,544|0,204|2,234|0,975 / 3,053|
|PCM 1.440.000|1,061 / 2,717|3,537 / 8,757|1,812 / 7,669|0,584|6,995|2,182 / 8,460|

En 50.000 palabras Android 37 ahorra 4,796 ms en mediana, aproximadamente 38 %. En PCM largo, cruzar JNI multiplica por 4,23 el tiempo. En 1.000 palabras la mediana mejora, el p95 empeora. El ensayo previo bajo carga dio 20,300 / 12,266 ms en 50.000 palabras. Conservar ambos. Las columnas no se restan directamente porque las medianas proceden de mediciones distintas. El conjunto repetitivo favorece la predicción de ramas. Esta prueba compara una nueva función en igualdad de condiciones, **no demuestra que la búsqueda literal actual sea lenta**. No incluye teclado, asignación de IDs, memoria de índice, carga desde disco ni render.

La memoria de entrada y salida empaquetadas ocupa 2.085.764 B en 50.000 palabras. JNI añade otros 2.085.764 B de vectores temporales por llamada más la fila de hasta 132 B. En PCM largo son otros 5.782.500 B. En ART 37 VmHWM del proceso compartido pasó de 112.504 a 119.868 KiB al llegar a 50k y a 131.332 KiB al final. Heap usado en esos dos últimos puntos, 6.307.840 y 14.434.304 B. Son observaciones acumuladas del proceso mixto. No permiten atribuir todo el pico a un lenguaje. Hace falta aislar los procesos, registrar asignaciones, GC y energía real en ARM. Ver [ART 37](evidencia/android37.csv), [repetición bajo carga inicial](evidencia/android37-inicial.csv), [ART 35](evidencia/android35.csv), [host](evidencia/jvm-rust.csv) y [ABI](evidencia/abi.txt).

Rust 1.101.0, jni-sys 0.3.0, NDK r30, objetivo Android 24, LTO y símbolos retirados. SO en bytes sin empaquetar, 206.952 armeabi-v7a, 279.416 arm64-v8a, 302.008 x86 y 302.512 x86_64. Total bruto universal 1.090.888 B. Se verificaron símbolos y segmentos LOAD en las cuatro, y carga desde DEX con dalvikvm en x86_64. Falta medir tamaño firmado con empaquetado y alineación ZIP, instalar las ABI ARM y ejecutar en hardware. En el APK de referencia el incremento por Rust es cero.

## Evaluación de doce candidatos

Las proyecciones restantes son hipótesis. C/M significa complejidad y mantenimiento, de bajos a altos. Energía respecto del trabajo actual y tamaño adicional tras compartir el puente, sin promesa cuantitativa. S indica núcleo seguro con frontera JNI revisable. A indica nueva superficie de análisis de archivos o punteros. La licencia refiere al plan de dependencias, no a una auditoría jurídica.

|Candidato y beneficio|Hoy y potencial|Memoria, C/M|Interfaz y Android|Energía / tamaño|Prueba, riesgo y licencia|Decisión|
|---|---|---|---|---|---|---|
|Etiquetas legibles por SAF|Retriever y File. Prima IO|A, alta/alta|Descriptor, proveedores sin seek|Incierta / medio|Corpus truncado, pérdida de tags. Auditar parser y LGPL actual|Kotlin y solo lectura|
|Inspector de archivos|Extractor y STREAMINFO acotado ya bastan|A, media/alta|Descriptor a demanda API 24+|Neutra / medio|FLAC corrupto, no inferir salida. Parser por evaluar|Solo ante hueco reproducido|
|Indexación|Consultas por documento. Bajar viajes a proveedor primero|S, alta/alta|ContentResolver sigue en Kotlin|Peor al copiar / bajo|SIM de árbol revocado y 10k, IDs. Sin nueva dependencia|Kotlin|
|Duplicados|URI y grupos. Firma opcional de contenido con permisos|A, media/media|Lotes o descriptor|Alto por lectura / medio|Falsos positivos y archivos enormes. Licencia de huella pendiente|Posponer, sin borrado|
|DSP de tiempo real|AudioFX disponible. Posible EQ paramétrica|A, alta/alta|AudioProcessor y búfer directo, offload condicional|Mayor / medio|Clipping, XRuns y foco. Revisar bibliotecas DSP|No migrar|
|Análisis espectral|Hoy animación. FFT solo visible|S, media/media|Ventana PCM sin captura global|Mayor / medio|Senos e impulsos, batería, licencia FFT pendiente|Explorar después|
|Visualización por picos|Kotlin ganó al incluir copia|S, baja/media|JNI por bloque grande|Copia adicional / bajo|Extremos y cola parcial. MIT + puente|Mantener Kotlin|
|Búsqueda tolerante|Literal lineal, alternativa medida|S, media/media|Lotes de enteros API 24+, fallback|Incierta / bajo|Paridad, Unicode, índices obsoletos. MIT + puente|Piloto ARM|
|Caché de imágenes|Coil y disco. Rust duplicaría gestión|A, alta/alta|Bitmap y providers Android|Más copias / medio|OOM e invalidación. Coil existente|Mantener|
|Agregación masiva|Listas en RAM. Probar SQL e índices|S, media/media|Room y proyecciones|Depende de lote / bajo|Comparar 100k, presión RAM. SQL existente|Optimizar consulta|
|Recomendación local|Comparador normaliza repetidamente|S, media/media|IDs y campos ya normalizados|Evitar ordenación repetida / bajo|Diversidad, sesgo y privacidad. Sin modelo externo|Precalcular en Kotlin|
|Decodificación|Media3 usa plataforma. Posible ampliar formatos|A, alta/alta|Extensión por ABI, ruta y dispositivo|Mayor / alto|Canales, gapless, licencias de códec y patentes por revisar|Descartar reemplazo|

## Contrato y salida

Compose → ViewModel → interfaz SearchEngine → literal Kotlin, tolerante Kotlin o tolerante JNI. Room sigue siendo autoridad. Capturar una revisión inmutable del índice, conservar el mapeo posición a ID en Kotlin, coincidencias literales primero. Ampliar solo consultas sin suficientes resultados. Fragmentar lotes y cancelar entre fragmentos, descartar revisiones antiguas y nunca llamar desde UI ni desde el hilo de audio. Para el piloto validar longitud de cada palabra y tamaño, probar límite de cuatro millones de enteros, errores y caracteres combinados. La función experimental copia por región para no inmovilizar el GC, trata el búfer como privado y no retiene referencias. El límite por palabra no debe ocultar títulos largos, que seguirán por la ruta literal. Si falla la carga de la SO o devuelve estado negativo, usar Kotlin. Una terminación nativa no se recupera con try/catch. Bloquear la integración hasta revisar unsafe, fuzz de tramas y reglas R8 de nombres JNI.

[JNI](https://developer.android.com/ndk/guides/jni-tips) es adecuado para dos funciones de lote. [UniFFI](https://mozilla.github.io/uniffi-rs/next/) simplificaría múltiples consumidores y contratos complejos, con generación y dependencias adicionales por evaluar. El [NDK](https://developer.android.com/ndk/downloads) aporta el toolchain, no reemplaza la interfaz. Se usó Cargo con enlace Clang explícito para poder inspeccionarlo. [cargo-ndk](https://github.com/bbqsrc/cargo-ndk) sería una opción de automatización si se fija su versión y se revisa la cadena de suministro. Consultar [targets oficiales](https://doc.rust-lang.org/rustc/platform-support/android.html), [páginas de 16 KB](https://developer.android.com/guide/practices/page-sizes) y [formatos de Media3](https://developer.android.com/media/media3/exoplayer/supported-formats).

Puerta propuesta para producción en dos ARM físicos, tres tamaños y consultas no repetitivas. Paridad completa, mejora de al menos 20 % del p95 de extremo a extremo en 10k y 50k, sin empeorar lotes pequeños por selección de ruta, incremento medido de RSS menor de 8 MiB y energía dentro del ruido frente a Kotlin. Si no se cumple, retirar la variante nativa y mantener la cobertura de pruebas. Ningún umbral está aprobado todavía.
