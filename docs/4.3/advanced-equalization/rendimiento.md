# Rendimiento del ecualizador

## Ocho minutos en el reproductor de Media3

El ensayo [BenchEq.kt](BenchEq.kt) usa el mismo WAV estéreo PCM16 sintético de 48 kHz en bucle que [el protocolo de A](../dsp-foundation/ContinuidadTest.kt). El reproductor ExoPlayer usa MusicRenderers, con volumen de salida silenciado. AVD Android 15 x86_64, página de 4096 bytes, GPU host, tres núcleos, sin altavoces, con corriente. Se observaron 600 bloques de 100 ms por minuto y 60 cambios de bucle. Son datos de instrumentación Debug y de la ruta de cálculo de B, previos al ajuste final de controles finos y a la omisión de peticiones idénticas. Esos cambios no alteran el cálculo por bloque. Se usaron cambios distintos en la serie dinámica. [CSV completo con tiempos en ns](bloques.csv).

| Estado | P50 ms | P95 ms | P99 ms | Máx. ms | CPU proceso ms | PSS MiB | GC | Tardíos / underruns |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Apagado | 0.0488 | 0.0797 | 0.2833 | 0.5867 | 4646 | 192.4 | 1 | 0 / 0 |
| Preamp −6 dB | 0.2873 | 0.6506 | 0.7771 | 0.9272 | 4197 | 193.7 | 0 | 0 / 0 |
| Bypass | 0.0490 | 0.0815 | 0.3385 | 0.6632 | 3998 | 195.2 | 0 | 0 / 0 |
| Plano activo | 0.1134 | 0.1778 | 0.4187 | 0.7260 | 3849 | 196.7 | 0 | 0 / 0 |
| Una banda | 0.3218 | 0.5592 | 0.7157 | 0.9941 | 4104 | 198.8 | 0 | 0 / 0 |
| Cuatro | 0.3889 | 0.6643 | 0.8459 | 1.0536 | 3963 | 200.3 | 0 | 0 / 0 |
| Ocho | 0.4869 | 0.7679 | 0.8846 | 24.0876 | 4066 | 193.0 | 1 | 0 / 0 |
| Ocho en edición | 0.5245 | 0.8724 | 1.0323 | 1.1880 | 6801 | 197.6 | 1 | 0 / 0 |

**Interpretación.** B mantuvo 4800 plazos. La edición cada 30 ms produjo 1903 solicitudes y elevó el consumo de CPU del proceso a 6801 ms por minuto. El mayor tiempo aislado fue 24,0876 ms con ocho bandas. Hubo un GC en ese minuto, sin correlación temporal suficiente para atribuirle el máximo. Se mantiene el límite de ocho por el P95 bajo carga, la ausencia de infracciones en este protocolo y las pruebas de estabilidad en los extremos. No se extrapola el pico de 24 ms a bloques menores, equipos ARM o frecuencias extremas. El mayor coste se paga con el DSP activado. El editor no mide el tiempo de llegada al altavoz.

**Comparación con A.** El P95 en los dos minutos con solo preamp de A fue 0,2928 y 0,2852 ms. En B subió a 0,6506 ms. Es una diferencia desfavorable de unos 0,36 ms. B incluye validación del estado de dos bancos, lectura de pico y preparación para cambios de cadena. Esta comparación no aísla cada coste ni controla la carga del anfitrión entre sesiones. Bypass estable mantuvo 0,0815 ms frente a 0,0843 ms. En apagado fueron 0,0797 frente a 0,0861 y 0,0908 ms. En B, el ensayo de 4000 llamadas con un único frame y ambos búferes directos midió 29,3 / 66 / 226,8 / 806,6 µs para P50, P95, P99 y máximo. Incluye JNI, validaciones y una copia con medición de pico, de modo que no representa solo el salto JNI.

**Caché.** Repetición focalizada de [ArtworkProbe.scroll](../cache-performance/ArtworkProbe.kt) sobre seis archivos sintéticos, con 18 solicitudes. Las tres fases de ambos bloques dieron 12/18/12 aciertos RAM y 6/0/6 decodificaciones en frío, caliente y tras expulsar RAM. Se conservaron seis JPG. En B hubo cero GC durante esas fases. Los P50 y máximos de carga en ms fueron 24,056 y 756,156 en frío, 16,838 y 25,109 en caliente y 16,446 y 49,042 tras expulsión. En A fueron 30,821 y 624,033, 24,248 y 31,678, 22,079 y 49,886. Se conserva el peor máximo en frío. No se observó crecimiento del número de recargas.

**Reproducción de la prueba.** En un AVD desechable, incluir temporalmente BenchEq.kt en app/src/androidTest/java/com/example/comarleyaetheraudio/data. Ensamblar Debug y DebugAndroidTest, instalar ambos y ejecutar la clase com.example.comarleyaetheraudio.data.BenchEq con AndroidJUnitRunner. Filtrar logcat por SF43BenchB. No ejecutar Lint o compilaciones durante la medición. El emulador previo se cerró durante ejecuciones simultáneas de Gradle y con poca memoria libre en Windows. Se cerraron los daemons inactivos y se inició una sesión aislada para esta serie. La causa exacta del cierre no está acreditada.

## Biblioteca y renderizado

Se aplicó el [protocolo de desplazamiento de A](../cache-performance/laboratorio.py) al APK Release con el DSP apagado. Misma alimentación de red, emulador API 35 en modo temporal, GPU host, 1220 × 2712 a 500 dpi, tres CPU virtuales. Cinco gestos de subida y cinco de bajada por ventana. El conjunto es sintético y reutiliza seis archivos y carátulas. Los ensayos previos en cada sesión pueden variar el estado de caché. Se miden ventanas de desplazamiento y no el escaneo inicial de 50 000 archivos únicos.

| Registros | P95 A, ms | P95 B, ms | Tardíos A | Tardíos B |
| ---: | ---: | ---: | ---: | ---: |
| 100 | 27 / 18 / 28 | 21 / 18 / 21 | 7 / 5 / 7 | 10 / 7 / 5 |
| 1000 | 26 / 24 / 30 | 32 / 23 / 24 | 6 / 6 / 7 | 11 / 6 / 6 |
| 10000 | 31 / 18 / 26 | 20 / 19 / 26 | 13 / 10 / 8 | 4 / 5 / 8 |
| 50000 | 31 / 19 / 31 | 28 / 32 / 26 | 9 / 8 / 7 | 9 / 11 / 10 |

Cada celda sigue el orden frío, caliente y reapertura. Los doce recorridos dan 93 tardíos de 3849 en A y 92 de 3802 en B, aproximadamente 2,42 % en ambos. La sesión de música sin gestos produjo 32/32 fotogramas marcados como tardíos en ambos bloques por gfxinfo, P95 42 y 18 ms respectivamente. Es una actualización de baja cadencia en reposo, separada de las mediciones de desplazamiento. No se descartan los registros adversos.

Se investigó el salto de P95 de 19 a 32 ms en caliente para 50 000 filas. Las dos pasadas adicionales en B dieron 32 y 25 ms. Con música en curso y el perfil de ocho bandas, hubo 8/318 tardíos y P95 de 26 ms. La sesión mantuvo reproducción y seis elementos de cola antes y después de las maniobras. Para contrastar la influencia del entorno se instalaron por turno A y B sobre la misma base de 50 000 filas en el emulador temporal. Ambos son APK firmados de código 50. El orden fue fijo y se ejecutaron tres recorridos tras cada instalación.

| Misma sesión | P95, ms | Tardíos | CPU del proceso, % | Llamadas de lectura |
| --- | --- | --- | --- | --- |
| A | 26 / 25 / 23 | 11 / 7 / 9 | 54.4 / 50.4 / 51.8 | 42017 / 45678 / 50051 |
| B | 25 / 27 / 18 | 8 / 7 / 8 | 55.0 / 45.8 / 52.0 | 42406 / 36571 / 50557 |

La mediana de los tres P95 fue 25 ms en ambos bloques. El aumento de llamadas de lectura respecto a la sesión histórica de A también aparece al reinstalar A en esta sesión. El contador syscr incluye llamadas de proceso y no equivale a recargar carátulas. La prueba controlada de miniaturas conservó las decodificaciones iniciales y los aciertos. En estas ventanas no se reproduce una degradación sostenida atribuible al ecualizador. La duración, la caché y el orden fijo no permiten descartar diferencias menores ni predecir la fluidez en hardware.

[CSV de 35 ventanas](biblioteca.csv) con CPU del proceso, PSS en KiB, llamadas de lectura, fotogramas, P50, P95 y P99 en ms. Las dos filas music corresponden al reposo visual con música. Las filas paired corresponden al contraste adicional en la misma sesión.
