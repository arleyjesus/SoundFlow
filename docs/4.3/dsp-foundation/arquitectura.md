# De la pista al altavoz

## Decisión del bloque A

En 4.2.0, el servicio de música entregaba a ExoPlayer la URI del medio. El extractor separaba las pistas y el decodificador disponible producía las muestras. Audio Lab controlaba efectos de Android asociados a la sesión. Rust intervenía en búsqueda y análisis, fuera del flujo PCM de escucha. En 4.3.0 el servicio también inyecta MusicRenderers en el mismo reproductor. El cambio afecta exclusivamente a la música.

```mermaid
flowchart LR
  A[Archivo local o SAF] --> B[Extractor y decodificador Media3]
  B --> C{Ruta PCM compatible}
  C -->|Sí| D[MusicProcessor]
  D -->|Activo o rampa| E[Rust por JNI]
  D -->|Bypass estable| G[Salida de Media3]
  E --> G
  C -->|Otra ruta| G
  G --> H[AudioTrack]
  H --> I[Mezclador y ruta de Android]
  I --> J[Altavoz, USB o Bluetooth]
  K[Audio Lab] -->|Solicitud inmutable| D
  K -->|Alternativa excluyente| L[Efectos de sesión]
  L -.-> H
```

El inspector describe el archivo comprimido o sin comprimir. La tarjeta DSP informa el **último formato PCM recibido por el procesador**, tras las conversiones de Media3. Los cálculos de ganancia usan f32 y la salida conserva formato, número de canales, cantidad de cuadros y frecuencia. Android puede volver a muestrear o aplicar volumen, efectos del fabricante y codificación Bluetooth. No medimos la salida eléctrica ni podemos garantizar identidad de bits en el dispositivo.

## Elección de ruta

- [AudioProcessor](https://developer.android.com/reference/androidx/media3/common/audio/AudioProcessor) y [DefaultAudioSink.Builder](https://developer.android.com/reference/androidx/media3/exoplayer/audio/DefaultAudioSink.Builder) permiten procesar sin reemplazar el transporte. El proyecto mantiene Media3 1.5.1. El procesador se inserta en la cadena PCM normal. La salida flotante directa de Media3, offload, passthrough y reproducción remota pueden eludir la cadena. No se fuerzan. El contrato admite float, pero la prueba de float inyecta muestras. La ruta musical observada es PCM16.
- [AudioTrack](https://developer.android.com/reference/android/media/AudioTrack) sigue a cargo del sink. Escribir directamente allí implicaría reconstruir drenado, reloj, sincronización, cambios de dispositivo y gestión de errores. [Oboe y AAudio](https://developer.android.com/games/sdk/oboe) merecen evaluación para futuros requisitos de baja latencia cuando exista una medición física que justifique asumir esas responsabilidades.
- [Poweramp](https://powerampapp.com/) ilustra la separación entre ajustes de procesamiento y salidas. [Neutron](https://www.neutroncode.com/feature_resampling) expone decisiones de remuestreo. [AIMP](https://aimp.ru/?do=features&os=android) combina efectos y biblioteca local. [USB Audio Player PRO](https://www.extreamsd.com/index.php/products/usb-audio-player-pro) distingue la salida USB especializada. Son referencias de capacidades publicadas. No se infiere el diseño interno ni se equipara nuestra ruta de sistema con un controlador USB dedicado.
- Se conservan los controles de MediaSession y sus restricciones por UID. ExoPlayer gestiona el foco musical y la desconexión ruidosa. El servicio escucha cambios de sesión y vuelve a asociar el perfil al identificador válido. SessionJournal conserva el progreso y la cola. PlaybackHandoff coordina con el reproductor de vídeo independiente. La selección DSP dura lo que dura el servicio, sin reactivar una amplificación al crear otro.

## Contrato del procesador

| Momento | Comportamiento |
|---|---|
| Inicio | Una instancia por servicio, ganancia unitaria, apagado. Carga del núcleo obligatorio y comprobación de disponibilidad. |
| configure | Mono o estéreo, 8–384 kHz, PCM16 o float32. El formato no admitido se devuelve como NOT_SET y continúa la reproducción convencional. |
| flush y seek | Media3 confirma el formato. Se termina la rampa anterior y se limpian marcas de actividad y recorte. Sin cola de muestras propias. |
| queueInput | Bloque intercalado de hasta 65 536 bytes, orden nativo little endian. Cada cuadro comparte la misma ganancia entre canales. La salida directa de BaseAudioProcessor se reutiliza y puede crecer si llega un bloque mayor. |
| Parámetros | La interfaz publica una solicitud inmutable y volátil. El renderizador lee una por bloque. Ganancia lineal 10^(dB/20) entre −18 y +6 dB. La rampa dura 20 ms de muestras desde el valor alcanzado. |
| Desactivar o bypass | Se vuelve gradualmente a 1 y después se omite JNI. Permanece una copia de paso al búfer de salida para respetar la propiedad de los datos de Media3. Bypass conserva el ajuste para comparar. |
| Efectos | Reserva mutuamente excluyente entre perfil Android y DSP, incluido el retorno a unidad. Los comandos de efectos se serializan fuera del renderizador. La reserva no controla efectos ajenos del sistema. |
| Error | Ante un bloque inválido o fallo nativo se deja de invocar Rust y se usan los bytes originales. Se comunica la indisponibilidad. Sin reintentos por muestra. |
| Fin y liberación | No hay muestras diferidas al final. reset limpia actividad y estado, el servicio libera reproductor, sesión y referencias. Los biquad disponen de reset por canal. |

La interfaz exige reproducción y un bloque nativo en los últimos 800 ms para indicar proceso, y restringe la alerta de saturación a dos segundos. Una pausa o un tramo prerrellenado puede dejar el indicador en espera. El indicador de recorte describe la operación digital, sin medir presión sonora.

## Seguridad y coste

[Recomendaciones JNI de Android](https://developer.android.com/ndk/guides/jni-tips). SignalCore valida los ByteBuffer directos. El único préstamo de PCM en pcm_jni.rs dura una llamada. Se valida capacidad, desplazamiento, ancho, cuadros completos, alineación y ausencia de solapamiento antes de formar las vistas. No quedan punteros persistentes. El destino pertenece al procesador. Los fallos de validación devuelven un código negativo. catch_unwind contiene pánicos desenrollables, sin cubrir abortos del proceso ni fallos del controlador.

No hay JNI por muestra, colas sin límite, mutex, preferencias, red, imágenes, base de datos o disco en el bucle de audio. Una lectura y una escritura por muestra en la ruta nativa. La telemetría detallada usa arreglos de tamaño fijo solo en ensayos. El contador del callback de underrun es distinto de exceder el tiempo de un bloque. No se atribuye al DSP todo el coste del proceso Android.

## Continuidad propuesta

| Bloque posterior | Reutilización y condición |
|---|---|
| B | Encadenar estados biquad independientes por canal, preparar coeficientes fuera de la reproducción y comparar rampas con cambios de banco. Reservar margen antes de mezclar ganancias. |
| C | Reutilizar la ganancia para ReplayGain. Un crossfade requiere dos fuentes sincronizadas. Limitador y compresor requieren envolventes, pruebas de ataque y latencia explícita. |
| D | Copiar muestras diezmadas a una cola acotada con descarte para espectro y formas de onda. Evaluar [RustFFT](https://docs.rs/rustfft/latest/rustfft/) fuera del hilo de reproducción. |
| E | Consolidar perfiles por dispositivo, mensajes de ruta y accesibilidad tras ensayos físicos. |
| TV y 5.0 | Reutilizar Block, Biquad, señales de referencia y contratos sin Android. Mantener transporte, foco, perfiles y JNI como adaptadores. Evaluar SIMD por ABI con muestras reales y paridad numérica antes de añadir código específico. |

Solo está activa la primera etapa de ganancia. Los filtros están construidos y ensayados de forma independiente. El diseño sigue las ecuaciones del [Audio EQ Cookbook](https://www.w3.org/TR/audio-eq-cookbook/). La alternativa [biquad](https://docs.rs/biquad/latest/biquad/) ofrece estructuras reutilizables. Aquí bastan tres formas y estado fijo sin otra dependencia.
