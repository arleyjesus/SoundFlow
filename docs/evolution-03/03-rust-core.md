# SoundFlow Rust Core · arquitectura de audio

**Decisión para 4.1.0.** En el reproductor, abrir Opciones → Información del archivo → Analizar fragmento. En Studio también se llega desde Inspector. Es una lectura local bajo demanda. La vista desaparece al salir del diálogo. El archivo se vuelve a abrir por su URI autorizada. No hace falta acceso al micrófono ni permisos de grabación. Media3 conserva reproducción, foco y sesión.

## El recorrido de los datos

1. Kotlin y Android controlan el permiso SAF, MediaExtractor y MediaCodec. Se elige la primera pista de audio y se acepta PCM16. Se toma el primer canal intercalado para evitar cancelaciones de fase. Un Mutex limita el trabajo a una decodificación concurrente. El bucle comprueba cancelación y tiempo cada vuelta. Los 5 segundos de bucle excluyen la apertura de un proveedor lento. No hay garantía de interrumpir una llamada bloqueante del sistema.
2. SignalCore comprueba 8.000–384.000 Hz y entre una y dieciséis ventanas completas. Pasa un ShortArray de 4–64 KiB y recibe 35 Float. La aplicación no transmite rutas, títulos ni referencias persistentes a Rust. El controlador de reproducción sigue siendo independiente de la carga.
3. Java_sf_SignalCore_measure comprueba punteros, longitudes, excepciones de la VM y el tamaño destino. GetShortArrayRegion y SetFloatArrayRegion evitan mantener referencias globales o bloquear la memoria del recolector. El contrato unsafe presupone referencias de tipo y vida válidos proporcionadas por la VM. El código matemático es Rust seguro. El límite de pánico controla unwind. No protege de una ABI incorrecta, un aborto del proceso ni una falta de memoria. Hay que validar tamaños antes de reservar y comprobar cada binario.
4. RustFFT utiliza un plan y coeficientes de Hann periódicos compartidos por proceso con OnceLock. Cada llamada posee su memoria de trabajo. Ventanas de 2.048 muestras sin solapar, energía acumulada por bin, magnitud RMS entre ventanas y corrección de ganancia de la ventana. Se excluye DC al buscar el máximo espectral. Se agrupan máximos en 32 bandas logarítmicas hasta Nyquist. Resolución Fs/2048. A 44,1 kHz equivale a 21,53 Hz por bin. La cifra dominante es una aproximación. El pico y RMS de amplitud se calculan antes del ventaneo. Silencio digital equivale a cero y se muestra sin dB finitos.
5. El inspector informa intervalo y canal. El gráfico del ecualizador interpola **ajustes confirmados**, mientras el inspector mide **PCM decodificado**. Ninguna vista certifica el DAC ni la calidad audible. Las barras de la pista activa indican reproducción. Se retiró la animación decorativa que podía confundirse con un espectro en Flow.

## Decisiones de implementación

|Alternativa|Decisión y coste|
|---|---|
|JNI con dos matrices primitivas|Un cruce acotado por consulta. Se puede auditar en un archivo. Liberar toda referencia al volver. Validar también en R8.|
|ByteBuffer directo y memoria compartida|Una copia menos. Introduce alineación, endianidad, vida útil y sincronización del propietario. Reservar para flujo sostenido medido.|
|UniFFI|Adecuado para API con muchos tipos y consumidores multiplataforma. Generación y runtime innecesarios para la única operación actual.|
|NDK y cargo-ndk|El NDK aporta LLVM y enlace de Android. Se invoca Cargo bloqueado con un adaptador Gradle/Python de cuatro destinos. cargo-ndk simplificaría la matriz si crece.|
|Búsqueda|Literal inmediata en Kotlin. La opción aproximada también funciona con Kotlin. Solo el piloto de depuración habilita la alternativa JNI. Los lotes de 512 términos siguen copiando tokens y puntuaciones. La comparación requiere separar preparación y recorrido.|
|Visualización durante la reproducción|Posponer un AudioProcessor de Media3 hasta validar passthrough, offload y consumo. Ensayar un anillo acotado sin bloquear el hilo de audio, omitir ventanas atrasadas, 10 y 20 Hz solo con pantalla visible, parar en pausa, silencio o segundo plano y medir con Perfetto. La entrega no mantiene un analizador continuo.|

## Ecosistema revisado

Las versiones, fechas publicadas, repositorios y licencias declaradas se conservan en [ecosistema.csv](evidencia/ecosistema.csv). La fecha de publicación es una señal de actividad. Las descargas no evalúan seguridad ni compatibilidad Android. Se consultó la [API de crates.io](https://crates.io/data-access) y se verificaron manifiestos y archivos de licencia de los paquetes bloqueados. La prueba de compilación se limita al árbol adoptado. No se certifican alternativas sin compilar ni se declara ausencia de vulnerabilidades.

|Proyecto|Uso, madurez y decisión|
|---|---|
|[RustFFT](https://docs.rs/rustfft/6.4.1/rustfft/)|Biblioteca FFT 6.x, planificación reutilizable, licencia permisiva. Integrada sin features por defecto para limitar tamaño y supuestos SIMD. Verificar espectros contra referencia y ejecutar ARM antes de publicar.|
|[RealFFT](https://docs.rs/realfft/)|FFT de entrada real sobre RustFFT. Candidato para reducir trabajo y memoria. Exige probar Nyquist, escalas y latencia en ARM.|
|[Symphonia](https://docs.rs/symphonia/)|Demultiplexación y decodificación de familias MP3, AAC, FLAC, Vorbis, PCM e ISO MP4 por features. MPL 2.0. Evaluar ficheros que no abre el teléfono, cobertura, límites y distribución de fuentes antes de sumar otro decodificador.|
|[Lofty](https://docs.rs/lofty/)|Etiquetas ID3, Vorbis Comments, MP4 ilst y APE. Candidato a extracción enriquecida de solo lectura con límites para fotos y tags corruptos. Medir bytes y descriptores SAF no posicionables. Se evita añadir un parser de archivos arbitrarios al área nativa en esta entrega.|
|[metaflac](https://docs.rs/metaflac/) y [lewton](https://docs.rs/lewton/)|Especializados en FLAC y Vorbis respectivamente. Cobertura parcial y otra superficie de entrada. No resuelven por sí solos la lectura unificada de letras.|
|[Rubato](https://docs.rs/rubato/) y [DASP](https://docs.rs/dasp/)|Remuestreo y abstracciones de señal. Usar si una huella requiere una tasa común. DASP requiere revisar su cadencia y features por separado. Hoy se usa la tasa de la pista.|
|[ebur128](https://docs.rs/ebur128/)|Medición de sonoridad integrada y pico verdadero. Un fragmento no da LUFS de programa. Para ReplayGain, leer primero tags existentes, estudiar pista y álbum completos y admitir cancelación de escaneo.|
|[biquad](https://docs.rs/biquad/) y [FunDSP](https://docs.rs/fundsp/)|Filtros IIR y grafos DSP. Evaluar estabilidad de coeficientes, clipping, reserva de ganancia, bypass y cambios de ruta antes de tocar la salida. Se mantienen efectos Android.|
|[jni](https://docs.rs/jni/) y [jni-sys](https://docs.rs/jni-sys/)|La capa mínima fijada en Cargo.lock usa jni-sys 0.3.0. La versión más reciente del catálogo puede diferir. Migrar a envoltorios comprobados al crecer el contrato.|
|[UniFFI](https://mozilla.github.io/uniffi-rs/) y [cargo-ndk](https://github.com/bbqsrc/cargo-ndk)|Enlaces generados y automatización de compilación. Evaluados como herramientas. Sin dependencia de ejecución adicional.|

## Garantías y comprobaciones

La tabla [Cargo](evidencia/rust-release.csv) incluye componentes de build como autocfg y las sumas bloqueadas. Los textos se conservan en [avisos](avisos/). Para reproducir, en soundflow-core ejecutar cargo fmt --check, cargo clippy --locked --all-targets -- -D warnings y cargo test --locked. Ejecutar soundflow-core/check.py sobre cada archivo final, además de zipalign -c -P 16 4 sobre APK. El script lee program headers ELF, distingue 32 y 64 bits, exige cuatro ABI, símbolo JNI y ausencia del piloto. El plan de ampliación exige auditoría de dependencias al publicar y comparación física de estabilidad térmica y memoria.

Referencias de Android · [MediaCodec](https://developer.android.com/reference/android/media/MediaCodec), [JNI](https://developer.android.com/training/articles/perf-jni), [páginas de 16 KiB](https://developer.android.com/guide/practices/page-sizes) y [AudioProcessor](https://developer.android.com/reference/androidx/media3/common/audio/AudioProcessor).
