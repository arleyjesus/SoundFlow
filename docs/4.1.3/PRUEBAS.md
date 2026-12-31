# Validación de SoundFlow 4.1.3 · código 48

## Biblioteca y fechas

En 4.1.2 la consulta sin caché esperaba lecturas individuales de documentos. En la prueba de 10.000 filas la [pantalla seguía cargando a los 90 s](capturas/cold90v47.webp). Con la consulta de Room y la recuperación en segundo plano de 4.1.3, la [muestra de 10 s](capturas/t10v48.webp) ya permitía ver canciones, recuento y duración. La diferencia de las ventanas observadas supera 80 s. Son cotas de capturas, sin cronómetro de primer fotograma.

Se usaron seis audios de ensayo y 9.994 filas sintéticas. En frío, URI diferenciadas mediante fragmentos. En caliente, referencias a los seis documentos ya conocidos. La verificación SQL dio 10.000 filas, cero altas inventadas, seis modificaciones recuperadas y seis referencias heredadas. El plan recorre el índice de incorporación, referencia e ID. Esta carga mide apertura de un catálogo persistido, no la lectura inicial de 10.000 archivos independientes.

| Desplazamiento con caché, 12 gestos | Tardíos / total | P95 | PSS |
|---|---:|---:|---:|
| 4.1.2 | 55/174 (31,6 %) | 69 ms | 85,8 MiB |
| 4.1.3 antes de la adaptación horizontal | 2/279 (0,7 %) | 28 ms | 108,8 MiB |
| [4.1.3 firmada](capturas/gridHot.webp) | 4/276 (1,45 %) | 18 ms | 106,5 MiB |

En el APK firmado el P95 bajó 51 ms y la proporción de tardíos se redujo en 30,2 puntos porcentuales frente a 4.1.2. La memoria PSS aumentó 20,7 MiB. Se trata de un recorrido por versión, sin estimación de variabilidad.

La segunda muestra procede de `f0d4836`. El motor de fechas y consulta permanece en la entrega. La lista pasó a una cuadrícula adaptable. En el APK firmado, la [captura de control en frío](capturas/gridCold.webp) volvió a mostrar las 10.000 filas, 499 h y 54 min. La captura empezó 9,12 s después de que volviera el comando de lanzamiento y terminó a los 9,84 s. Estas marcas incluyen el cierre del aviso y la entrada en Biblioteca. Las cifras históricas de 578/2.871 y 76/114 con P95 de 300 ms corresponden a otros recorridos y no son denominadores de esta comparación.

## Reproducción bajo carga

Mismo AVD de laboratorio, API 35 x86_64, 1220 × 2712, 500 dpi, seis pistas de 125 s. Cada ráfaga alterna anterior y siguiente en el centro de sus botones en Flow. La expectativa es volver al punto de partida. Se consultó MediaSession al inicio, al terminar la inyección, a los dos segundos y a los cinco segundos. Los tiempos de entrada incluyen la instrumentación ADB. CPU de proceso por diferencia de ticks de usuario y sistema a 100 Hz sobre tiempo de actividad, donde 100 % equivale a un núcleo. PSS posterior a la ventana en MiB. Fotogramas por gfxinfo con reinicio de contadores antes de cada serie.

| Versión y toques | Inicio → final | Inyección (s) | CPU | PSS | Tardíos | P95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| 4.1.2 · 80 | Espiral → Ladera sur | 7,66 | 90,1 % | 106,9 | 204/748 (27,3 %) | 117 |
| 4.1.2 · 100 A | Ladera sur → Bruma | 8,81 | 88,6 % | 106,2 | 220/819 (26,9 %) | 125 |
| 4.1.2 · 100 B | Bruma → Espiral | 9,16 | 89,5 % | 94,1 | 238/816 (29,2 %) | 109 |
| 4.1.3 · 80 | Espiral → Espiral | 7,92 | 78,0 % | 107,1 | 270/706 (38,2 %) | 109 |
| 4.1.3 · 100 A | Espiral → Espiral | 9,44 | 72,5 % | 122,1 | 312/815 (38,3 %) | 101 |
| 4.1.3 · 100 B | Espiral → Espiral | 9,42 | 74,1 % | 109,4 | 326/822 (39,7 %) | 97 |
| 4.1.3 · 100 pausa/reanudar | Espiral → Espiral | 8,50 | 60,4 % | 103,9 | 320/796 (40,2 %) | 109 |
| 4.1.3 · 102 siguiente, mini | Espiral → Espiral | 7,50 | 78,8 % | 134,4 | 78/682 (11,4 %) | 69 |

En una referencia anterior de 4.1.2 hubo 287/507 tardíos (56,6 %), P95 de 150 ms. La referencia nueva dio menos tardíos que la candidata. Aunque bajaron CPU y P95, en ambas repeticiones de 100 saltos subieron PSS y proporción de tardíos. Queda margen de mejora en fluidez. Las series no se sincronizaron a un mismo número de eventos por segundo y la carga del anfitrión varía.

El cliente anterior terminó fuera del destino previsto en las tres series. También falló una de las ráfagas de una candidata intermedia. En la entrega se enlazan los destinos solicitados antes de que responda el decodificador y el aviso de preparación se coloca en la cabecera para que los controles permanezcan fijos. Las tres series firmadas alcanzaron el destino correcto a los dos segundos y continuaron avanzando. Al soltar todavía podía aparecer un título transitorio. Es una comprobación de convergencia y posición, sin medir la latencia acústica.

Se activaron aleatorio y repetición de lista, se desactivó aleatorio y se comprobó el orden al [bajar la primera canción](capturas/qMoved.webp) y [deshacer](capturas/qUndo.webp). La prueba de [102 siguientes](capturas/mini102.webp) recorrió 17 vueltas de seis títulos mientras cambiaba de pestañas. La [portada final](capturas/wide100B.webp) coincide con Espiral. Las pulsaciones son órdenes, no arranques completos del decodificador.

## Construcción y regresión

Se mantiene el actualizador público de 4.1.2 y la restricción del servicio Media3. Git no registra diferencias respecto a la base en el servicio, la política de paquetes ni el núcleo nativo. El cambio parte de [4.1.2](https://github.com/arleyjesus/SoundFlow/releases/tag/v4.1.2), código 47. Fuentes de la entrega en [f096e96](https://github.com/arleyjesus/SoundFlow/commit/f096e96dbe40f801603f3406f9b8d228fb0f5b1d). La documentación posterior no forma parte de los binarios.

- 178 pruebas JVM locales, sin omisiones ni fallos. Lint Debug local con 0 errores y 39 advertencias.
- [Foundation](https://github.com/arleyjesus/SoundFlow/actions/runs/53056319610) validó Kotlin, JVM, esquemas, Lint Debug y Release, reducción R8, empaquetado nativo y 100 pruebas instrumentadas en API 35. Rust superó formato, Clippy y las suites de 4 y 5 pruebas.
- [Android 7](https://github.com/arleyjesus/SoundFlow/actions/runs/53056383668) validó los mismos 100 casos en API 24. En una ejecución previa falló la resolución de un plugin de Gradle. En otra, el inicio de audio sin actividad visible agotó la espera en API 35. Al reproducir el contexto de primer plano se mantuvo el plazo de 15 s y se añadió una comprobación explícita de error.
- Se verificaron el identificador de aplicación, el código 48, la versión 4.1.3 y la ausencia del indicador de depuración en Release. Se compararon APK y AAB con apksigner, aapt2, jarsigner, bundletool y el verificador de SoundFlow Core. Coinciden certificado, DEX, bibliotecas Rust y mapa R8. Se verificaron los cuatro ELF y la alineación de 16 KiB del APK. El mapa queda fuera del repositorio.
- Huella SHA-256 pública del certificado histórico de producción, comprobada en ambos artefactos. `31cbd14903f1fb7fe086efe8650d2465fbf7cfb6b9ffeaeef7adf01e1d91419b`.

| Archivo local | Bytes | SHA-256 |
|---|---:|---|
| SoundFlow-4.1.3.apk | 5634656 | `8d65a1c82e202cd8807edbc6f39bfe7a71427a3670751ff2ddebea43dcbdccbf` |
| AVISOS-4.1.3.txt | 186135 | `b8405c8351dda6466022d47089913712e77dff370542ddec2563b7136a8033e2` |
| SoundFlow-4.1.3.aab | 8584996 | `776b0c2a53158db33d2e2f4aebd3ff92095ca7f7dc329cd3416bb0b236fd22e3` |
| SoundFlow-4.1.3-debug.apk | 28769917 | `50054af070e847dc856dac87c7b107337169f2eebec6623868085e270addb741` |

## Letras, rotación y navegación

Se probaron seis MP3 sintéticos en un directorio SAF autorizado, con un LRC de ensayo, un bloque ID3v2.3 USLT de texto propio y una entrada de prueba con el título *The Raven* y el autor Edgar Allan Poe para la consulta pública. El nombre de esa entrada se cambió exclusivamente en la base de pruebas después del control de integridad de la actualización.

| Interacción | Resultado de la candidata |
|---|---|
| Sin conexión | El [LRC de Umbral](capturas/vLetra.webp) resaltó la línea elegida al saltar a los cinco segundos. Bruma mostró el [USLT sin sincronizar](capturas/vEmbedded.webp). |
| Pérdida y vuelta de red | La consulta de red mostró un [error recuperable](capturas/vNetworkError.webp). Tras restablecer la red, Reintentar trajo [texto sincronizado de LRCLIB](capturas/vPoe.webp). |
| Consulta sin coincidencias | [Mensaje específico](capturas/vMissing.webp), distinto del error de conexión. La prueba de transporte automatizada distingue 404 de 503. |
| Tres saltos rápidos atrás con las letras abiertas | Volvió a la [letra local de Umbral](capturas/vLastJump.webp) sin texto anterior tras cuatro segundos de espera. |
| Seis ciclos de ida y vuelta con la letra abierta | En 13 muestras de MediaSession se mantuvieron PID, título y estado PLAYING. Los informes de posición avanzaron de 14.005 a 32.147 ms sin retrocesos. El [resaltado final](capturas/vAfterRotation.webp) corresponde al tramo de 30 s y se mantuvo [la cola de seis canciones](capturas/vQueueAfter.webp). |
| Navegación y teclado | Se mantuvieron la pantalla de Apariencia, los controles y la posición pausada al girar en los cuatro estilos. La búsqueda con teclado conservó Domo y las dos coincidencias. Inspector y ecualizador se comprobaron en ambas orientaciones. [Comparación de pantallas](PANTALLAS.md). |

No se registraron ANR ni cierres de SoundFlow en la sesión de estrés. Se observaron dos ANR del sistema al arrancar el emulador, identificados por el registro de eventos como com.android.launcher3 y com.android.systemui. Se separan de los fallos de la aplicación. El muestreo de posición no descarta microcortes acústicos ni detecta cada fotograma de una transición.

## Migración, cambios de archivo y reinicio

Se actualizó el APK 47 al 48 en una capa desechable de SFSign35 mediante instalación sobre la versión anterior. Se conservaron el UID y la primera instalación. Antes de introducir archivos de prueba, coincidieron las columnas originales de las seis canciones, el favorito, la playlist, los tres vínculos y su orden, la carpeta, los permisos y las huellas de los MP3. La base pasó de Room 3 a 4 con integridad correcta. Cambió el almacén de fechas por la migración. La única preferencia general que cambió fue el aviso de versión instalada.

Para los reescaneos se usó la acción de actualizar en Perfil. La tabla indica marcas Unix en milisegundos obtenidas directamente de Room.

| Pista | Incorporación | Modificación al importar | Tras editar y reescanear |
|---|---:|---:|---:|
| Seis filas de 4.1.2 | desconocida | fechas SAF recuperadas | ninguna alta artificial |
| Prueba nueva | 1798760869591 | 1605086820000 | 1798640100000 |
| Segundo ingreso | 1798760889865 | 1528186200000 | 1528186200000 |

El segundo archivo se añadió después aunque su modificación era anterior. Se sustituyó la etiqueta de título del primer documento de ensayo y se cambió su fecha de archivo. El escáner preservó el título guardado, el ID y el alta. Otro escaneo devolvió cero canciones nuevas y ocho ya registradas. Los ocho conjuntos de ID, título y fechas coincidieron al [reiniciar el proceso](capturas/vReinicio.webp). Se comprobó [el orden visual](PANTALLAS.md) en ambos sentidos y por modificación. La rejilla conserva el desplazamiento y puede requerir volver al principio para ver la primera fila tras reordenar.

## Segundo plano y controles

Once muestras durante 181,1 s de actividad del emulador compartieron proceso y mostraron reproducción activa. Con la pantalla apagada se registró el paso automático de Umbral a Bruma. Los controles del sistema siguiente, anterior, pausa y reproducción se enviaron mediante media_session con la pantalla apagada y se confirmaron los títulos y estados en la sesión. Tras reabrir la aplicación, la cola recuperó Bruma en pausa. El último punto guardado fue 72,7 s frente a 84,1 s del último informe antes de forzar el cierre. El [registro de sesión](../../app/src/main/java/com/example/comarleyaetheraudio/data/player/SessionJournal.kt) guarda un punto cada 15 segundos. Si se fuerza el cierre, puede quedar sin guardar el último tramo.

El único dispositivo conectado fue un emulador x86_64 sin salida de audio. Los estados de error adicionales en dumpsys pertenecían a com.android.bluetooth. No se probó con un accesorio Bluetooth, dispositivo ARM físico, TalkBack ni medidor de batería. No se cuantificaron autonomía, suspensión profunda, sesiones de varias horas ni calidad de salida en el POCO. Los resultados son de laboratorio.
