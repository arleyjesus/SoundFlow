# Fidelidad de señal y arquitectura de SF-43-B

El usuario comunicó una evaluación general positiva de **SF-43-A** en su POCO X7 Pro. Esa aceptación corresponde al bloque anterior. No se atribuyen mediciones específicas de fidelidad, consumo o latencia. La evaluación física de B queda abierta.

## Qué puede mejorar un algoritmo

La referencia es la señal decodificada. Un ajuste puede atenuar una resonancia conocida o compensar un desequilibrio medido en un auricular. Por ejemplo, ante un exceso localizado, conviene atenuarlo con una campana moderada, volver a medir y comparar a volumen igualado. Sin datos del transductor y del oído, el resultado es personalización. El volumen mayor puede sesgar una comparación de escucha.

El DSP no reconstruye información perdida en MP3. La resolución del archivo tampoco determina la salida del mezclador, el códec Bluetooth, el DAC ni la acústica. El indicador PCM identifica el tramo observado en Media3. La igualdad local de bytes no demuestra salida bit-perfect del dispositivo.

## Una sola cadena para música

1. [MusicRenderers](../../../app/src/main/java/com/example/comarleyaetheraudio/data/player/MusicDsp.kt) instala un procesador en el sink musical. Conserva la selección de salida flotante de Media3. La ruta de vídeo sigue independiente.
2. MusicDsp arbitra la exclusión de los efectos de sesión Android. Una reserva del servicio impide activar Rust y viceversa. También espera a que termine la vuelta a señal seca. Los efectos externos y los del fabricante quedan fuera de este arbitraje.
3. PCM16 o Float32 mono y estéreo entran intercalados a su frecuencia. Un formato incompatible deja el procesador inactivo. No se fuerzan conversiones, cambio de dispositivo, mezcla de canales extra ni remuestreo. La interfaz distingue espera, formato incompatible, ausencia de PCM reciente, transición, bypass y motor activo.
4. Un canal confluente despierta al trabajador de Dispatchers.Default. Filtra bandas inactivas o fuera de rango, prepara coeficientes, estimación y gráfica en Rust y comprueba la vigencia de la petición y la frecuencia antes de publicar. La última configuración compatible sigue disponible durante el cálculo. El procesador nunca utiliza coeficientes de otra frecuencia. El preamp aislado se prepara directamente al editar.
5. [JNI](../../../soundflow-core/src/eq_jni.rs) opera por bloques de hasta 64 KiB. Valida capacidad, alineación, solapamiento, formato y estabilidad. Las referencias se limitan a la llamada. El estado de 1280 bytes es exclusivo del procesador. El plan usa 42 palabras de 8 bytes y la respuesta comparte su búfer. La ruta estable de render reutiliza la salida de Media3 y evita disco, preferencias, red, Room y cerrojos de interfaz. Un error de JNI suspende el DSP y conserva el audio convencional.
6. [Cadena](../../../soundflow-core/src/equalizer.rs) en precisión doble con preamplificación, hasta ocho secciones de segundo orden en forma directa II transpuesta por canal, pico, recorte de seguridad y conversión al formato de entrada. A unidad sin secciones hay copia exacta. PCM16 usa redondeo y saturación al rango de 16 bits. Float procesado queda entre −1 y +1, con entradas no finitas contabilizadas y sustituidas por cero. Después siguen AudioTrack y la ruta Android.

### Ajustes y estabilidad

Los seis tipos usan [biquads de SF-43-A](../../../soundflow-core/src/dsp.rs) ampliados siguiendo el [Audio EQ Cookbook de W3C](https://www.w3.org/TR/audio-eq-cookbook/). El estante usa Q. Los denominadores se normalizan con a0 y cada sección exige |a2| < 1 y |a1| < 1 + a2. El editor admite de 20 Hz al menor de 20 kHz y 0,49 Fs. Las bandas que superan el límite al cambiar de formato se omiten y recuperan sus ajustes al volver a una frecuencia compatible. Las campanas y los estantes permiten ±12 dB por banda. Q abarca 0,25 a 10, o hasta 1 para estantes. Pasaaltos, pasabajos y muesca carecen de ganancia independiente. La frecuencia de 8 a 384 kHz es el intervalo de cálculo sujeto al decodificador.

Un salto de coeficientes puede introducir un transitorio. Interpolar coeficientes directamente obliga a controlar polos y estados intermedios. SoundFlow ejecuta dos bancos estables con mezcla lineal durante 20 ms. Un cambio adicional espera al límite de la transición y se conserva la última petición. El coste durante el fundido puede aproximarse al doble del estable. Al cambiar solo el preamp se escala el estado anterior. Un seek o cambio de formato limpia las memorias de los filtros mediante flush según el [contrato de AudioProcessor](https://developer.android.com/reference/androidx/media3/common/audio/AudioProcessor). Los bancos nuevos arrancan con estado cero. En filtros de Q alta puede quedar un transitorio y la ausencia de clics audibles requiere escucha.

### Margen, gráfica y picos

La respuesta compleja total es la ganancia lineal por el producto de las secciones evaluadas sobre el círculo unidad, como en [sosfreqz](https://docs.scipy.org/doc/scipy-1.14.1/reference/generated/scipy.signal.sosfreqz.html). Para el margen se excluye primero el preamp y se toma el máximo positivo en 4097 frecuencias logarítmicas entre 1 Hz y Nyquist, además de DC y centros. Dos campanas coincidentes de +6 dB requieren 12 dB de margen. El nivel manual abarca −18 a +6 dB. Con compensación explícita se usa el menor entre el nivel manual y el negativo del máximo positivo. Así se respeta una atenuación manual mayor. Nunca se sube el volumen para compensar cortes.

La gráfica toma 257 puntos logarítmicos del mismo plan, incluido el preamp. Es una vista del objetivo en régimen estable. La pantalla acota la escala a ±36 dB y puede subrepresentar muescas estrechas o máximos entre puntos. Una línea plana en bypass señala el objetivo de unidad. El pico corresponde al máximo absoluto previo al recorte en el bloque consultado cada 250 ms. El contador conserva excesos hasta el siguiente flush, incluso entre lecturas de pantalla. La respuesta estacionaria estimada no limita los transitorios ni los picos entre muestras. No hay compresión, limitador dinámico ni normalización implícita.

## Perfiles y compatibilidad

Gráfico y Paramétrico editan las mismas bandas. Sus nombres evitan confusión con los estilos visuales. Los ajustes A/B viven en el servicio. Los perfiles guardados a petición del usuario usan un espacio privado separado, sf_eq_v1. El formato incluye versión, preamp, compensación y por banda tipo estable, frecuencia, ganancia, Q y activación. Los registros incompatibles se conservan y no se aplican. La nueva sesión arranca con el DSP propio apagado. Los perfiles anteriores en audio_profiles conservan su motor Android y su compatibilidad. Traducir topologías y anchos de banda desconocidos arriesgaría cambiar el sonido. Se mantienen ambas familias accesibles sin reescribir datos legados. Las copias portables anteriores no se amplían aquí.

## Contratos reservados

| Bloque pendiente | Entrada y salida | Invariante |
| --- | --- | --- |
| C | Metadatos de ganancia y pico opcionales, ruta y perfil voluntario hacia un único presupuesto de nivel previo a EQ. Eventos de fin, salto y formato para continuidad entre pistas. | Una única decisión de ganancia. No activar ReplayGain, fundidos entre temas ni dinámica sin control explícito. |
| D | Ventanas PCM con formato, canal, posición y punto de toma antes o después del DSP. Consumidor asíncrono de capacidad acotada. | Descartar ventanas de análisis ante retrasos, conservar los bloques musicales. Distinguir pico de muestra, RMS, sonoridad y espectro. |
| E | Estado del plan, disponibilidad, versión de perfil, telemetría y semántica de controles. | Mantener accesibilidad, pruebas de regresión, autorización de publicación y separación entre estilos y señal. |

Estos contratos describen trabajo futuro. El alcance de B termina en la ecualización musical y sus verificaciones.
