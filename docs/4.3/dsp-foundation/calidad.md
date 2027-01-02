# Calidad de señal y tiempos de bloque

![Respuesta medida de los tres biquad](response.svg)

## Verificación digital

Se puede reproducir en la raíz con Rust 1.101 y Python 3. La prueba adicional se compila en una ruta temporal.

```powershell
cargo test --locked --manifest-path soundflow-core/Cargo.toml
python docs/4.3/dsp-foundation/response.py
rustc --edition=2021 docs/4.3/dsp-foundation/mezcla.rs -o "$env:TEMP/sf-mezcla.exe"
& "$env:TEMP/sf-mezcla.exe"
```

El [generador](../../../soundflow-core/examples/response.rs) aplica un impulso de 4096 muestras a cada filtro real y calcula su transformada discreta en 182 frecuencias por filtro. El [verificador independiente](response.py) usa el prototipo analógico con transformación bilineal. A 48 kHz, Q = 1/√2 y frecuencia central de 1 kHz, el mayor error de magnitud fue de **0,000268 dB** frente al límite de 0,01 dB. El pico entrega +6 dB en el centro. El [CSV](response.csv) contiene filas de filtro, Hz y dB seguidas por filas gain, amplitud, dB, recortes, error RMS en unidades PCM16 y porcentaje armónico.

| Caso | Resultado |
|---|---|
| 65.536 valores PCM16 a unidad | Reproducción digital exacta de todas las palabras. También se comparan −18, −6, +3 y +6 dB contra doble precisión con tolerancia de una unidad y conteo de recortes. |
| Seno de 1 kHz a amplitud 0,5 y −6 dB | Cero recortes, error RMS 0,304749 unidades y 0,002359 % de armónicos 2 a 10. |
| Amplitud 0,9999 y +6 dB | 3000 muestras limitadas de 4800 y 23,457426 % de armónicos. Es un caso de sobrecarga deliberada. La saturación aritmética evita el desbordamiento, pero no conserva el sonido. Usar 0 dB o atenuación como punto de partida. |
| Mezcla float 233 y 3101 Hz × 1,5 | 388.100 cuadros, bloques de 257, error máximo 2,981 × 10⁻⁸. Canal derecho a cero sin contaminación. |
| Rampa y bypass | 960 cuadros a 48 kHz en divisiones desiguales. Misma rampa en ambos canales. Tras volver a unidad, igualdad de bytes y contador JNI estable. |
| Robustez | Frecuencias de 8, 44,1, 48, 96 y 192 kHz, Q de 0,1 a 24. El ensayo de estabilidad intercala impulso, barrido, silencio y ruido blanco y rosa aproximado. Se rechazan parámetros inválidos y se neutralizan muestras no finitas. |

La serie de armónicos mide la salida cuantizada, incluida la distorsión previa del propio seno entero. No equivale a un ensayo THD+N de la cadena de escucha. La comprobación de estabilidad usa señales intercaladas. La respuesta espectral se midió por separado. Los coeficientes se calculan en f64, con ganancia de pico ±24 dB, frecuencia desde 1 Hz e inferior a Nyquist y validación de polos antes de usar la sección. Cada canal requiere su propio estado.

## Coste en Android 15 x86_64

MusicDspTest ejecuta 1000 calentamientos y 4000 iteraciones cronometradas por caso con PCM16 estéreo a −6 dB y búferes directos reutilizados. Esta tabla corresponde a la pasada completa Debug. Los tiempos están en microsegundos. El presupuesto supone 48 kHz.

| Método | Cuadros | P50 | P95 | P99 | Máximo | Presupuesto |
|---|---:|---:|---:|---:|---:|---:|
| JNI y Rust | 1 | 33,8 | 58 | 144,6 | 820 | 20,8 |
| Kotlin | 1 | 25,1 | 45,8 | 133,3 | 1087,9 | 20,8 |
| JNI y Rust | 240 | 35,1 | 66,4 | 123,9 | 903,4 | 5000 |
| Kotlin | 240 | 120,1 | 164,8 | 332,1 | 1223,7 | 5000 |
| JNI y Rust | 1024 | 70,3 | 104,8 | 183,7 | 2286,2 | 21.333 |
| Kotlin | 1024 | 467,8 | 616,2 | 1074,1 | 6431,3 | 21.333 |

Una llamada por cuadro excede el presupuesto en ambos casos. La primera fila aproxima el coste fijo incluyendo validaciones y trabajo mínimo. No mide la transición JNI aislada. Kotlin realiza la misma ganancia fija con redondeo de empates diferente. En una pasada específica previa, el peor bloque nativo de 240 llegó a **4337,9 µs** frente a 5000. Ese máximo se conserva como riesgo de colas largas en el emulador. La variación de bytes asignados de ART para las seis ventanas de la pasada completa fue cero. En la anterior aparecieron 32.864 bytes para Kotlin a 1024. Es un contador de proceso y no descarta asignaciones del sistema o del heap nativo.

**Reproducción por ExoPlayer.** El ensayo genera un WAV PCM16 estéreo de 48 kHz y 4 s, volumen de salida cero, +6 dB para provocar recorte verificable y un salto de posición. Incluye las clases de renderizado de la app. Se monitorizan los bloques recibidos durante el ensayo, sin esperar el archivo entero.

| Ejecución | Bloques | Fuera de plazo | P50 | P95 | P99 y máximo |
|---|---:|---:|---:|---:|---:|
| Focalizada | 30 | 0 | 273,9 µs | 525,1 µs | 764,3 µs |
| Suite | 30 | 0 | 289,9 µs | 440,8 µs | 444,6 µs |

Se compara cada duración con sus propios cuadros divididos por 48.000. El reloj empieza tras obtener el búfer de salida. No incluye el crecimiento de ese búfer, la decodificación, el mezclador ni la latencia de transporte. Estas muestras breves no certifican escucha prolongada ni ausencia global de underruns.

[Resultados por ejecución](mediciones.txt) · [Pruebas de señal](../../../soundflow-core/tests/signal.rs) · [Instrumentación](../../../app/src/androidTest/java/com/example/comarleyaetheraudio/data/MusicDspTest.kt)
