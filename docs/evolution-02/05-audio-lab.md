# 05 · SoundFlow Audio Research Lab

**Dictamen.** Conservar Media3, el servicio de sesión y la salida de Android. Separar la investigación offline de cualquier operación de tiempo real. Antes de decidir lenguaje, medir la misma entrada, resultado, tasa de cuadros perdidos, temperatura y consumo en la misma ruta. Este laboratorio no modifica el audio del APK.

## Ensayo ejecutado en Rust

La [prueba de referencia](audio-lab/radix.rs) usa FFT radix 2 compleja y calcula pico de muestra, RMS y factor de cresta. Ejecutar `rustc --edition=2021 -O audio-lab/radix.rs -o measure` desde esta carpeta y abrir el binario. No lee audio privado. Con 1.024 muestras a 48 kHz, tono de 1.500 Hz, amplitud 0,5 y ventana rectangular con número entero de períodos, el máximo cae en el bin 32, magnitud sin normalizar 256. Se obtuvieron RMS 0,353553 y factor de cresta 3,0103 dB. También verifica silencio, entrada vacía y valor no finito. [Salida de la corrida](audio-lab/medida.txt).

El paso espectral de este ejemplo es 46,875 Hz. Sirve como control matemático y asigna vectores en cada nivel. No tiene presupuesto de tiempo real ni estima sonoridad perceptual. El modo 2 del crate previo conserva el ensayo de picos por bloques de 256. Son dos medidas diferentes. No se ha demostrado ventaja de rendimiento sobre Kotlin.

|Área|Aplicación y frontera propuesta|Validación que falta antes de incorporar|
|---|---|---|
|FFT|Previsualizaciones offline con ventanas Hann, solapamiento y búfer preasignado. Comparar Kotlin con [RustFFT](https://docs.rs/rustfft/latest/rustfft/) y plan reutilizable.|Barrido fuera de bin, DC, silencio, escalado de ventana y error relativo en f32 frente a referencia f64.|
|DSP|Probar una derivación PCM de solo lectura desde [AudioProcessor de Media3](https://developer.android.com/reference/androidx/media3/common/audio/AudioProcessor). Evitar JNI por muestra. Mantener bypass.|Comparar bloque a bloque y comprobar discontinuidades, latencia, seek, formatos y [offload](https://developer.android.com/reference/androidx/media3/common/TrackSelectionParameters.AudioOffloadPreferences).|
|Huellas acústicas|Evaluar [Chromaprint](https://github.com/acoustid/chromaprint) y alternativas locales. Es un proyecto externo, con [licencia propia](https://github.com/acoustid/chromaprint/blob/master/LICENSE.md). Rust podría organizar lotes o calcular descriptores locales.|Archivo recodificado, recortado, directo y remasterización. No transmitir huellas ni consultar un catálogo externo sin consentimiento.|
|Duplicados|Kotlin para tamaño, duración y metadatos. Huella y comparación de contenido solo en candidatos. Mantener ID y vínculos separados.|Matriz de precisión y recuperación con versiones distintas, sin borrado automático.|
|Metadatos|SAF y permisos en Android, parser puro de [ID3](https://id3.org/id3v2.4.0-frames) en Kotlin. Comparar [Lofty](https://docs.rs/lofty/latest/lofty/) si aumenta cobertura.|Proveedor no seekable, bomba de portada, UTF-16 y archivos truncados. Revisar licencias de cada códec y dependencia.|
|Normalización|Medir fuera del hilo de reproducción siguiendo [ITU-R BS.1770](https://www.itu.int/rec/R-REC-BS.1770/en). Ganancia por pista o álbum y margen de pico con salida neutra por defecto.|Material de referencia, gating, pico verdadero, clipping y comparación independiente de unidades LUFS. RMS solo no basta.|
|ReplayGain|Kotlin lee metadatos de [ganancia y pico](https://wiki.hydrogenaudio.org/index.php?title=ReplayGain_2.0_specification). Aplicar una sola ganancia, comprobar prioridad del álbum y no reescribir archivos.|Campo ausente, ganancia positiva extrema, transición, headroom y evitar doble procesamiento.|
|EQ paramétrica|Primero comprobar [DynamicsProcessing](https://developer.android.com/reference/android/media/audiofx/DynamicsProcessing) y efectos realmente disponibles. Sus bandas no equivalen a filtros paramétricos arbitrarios. Ensayar biquads con parámetros validados y rampas en Rust solo si hace falta.|Respuesta al impulso, estabilidad, denormales, cambios de frecuencia de muestreo y coste de batería.|
|Visualización|El APK conserva una onda decorativa de movimiento. Para señal real, productor PCM con búfer acotado, descarte de cuadros viejos y Canvas Compose a menor frecuencia.|En silencio debe caer a cero. Pausar en segundo plano, etiquetar ruta no disponible y comprobar sincronía audiovisual.|
|Amplitud y dinámica|Picos y RMS medidos. Kotlin o Rust por bloques sin retener PCM, guardar solo resumen local por revisión del archivo.|Estéreo en contrafase, canales múltiples, saturación, cola parcial y silencio. Comparar unidades y costes en ARM.|

## Secuencia propuesta

1. Construir un corpus propio de señales de calibración y archivos dañados, sin letras ni grabaciones de terceros.
2. Medir primero el procesamiento fuera de línea, memoria residente y energía por minuto con los dos lenguajes. Cancelar sin guardar resultados parciales.
3. Solo si pasa el ensayo, probar visualización pasiva en una variante independiente. A 48 kHz un bloque de 256 muestras dura 5,33 ms. Nunca esperar al consumidor gráfico desde el productor de audio.
4. Dejar ecualización paramétrica y normalización activa para una versión con pruebas de señal, bypass y evaluación humana. Ningún resultado de esta investigación certifica bit-perfect ni calidad audible.
