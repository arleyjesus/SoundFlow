# Pruebas de SoundFlow 4.1.1

[Datos reproducibles de contraste](validacion.json) · [Guía de distribución](DISTRIBUCION.md)

## Qué se probó

| Ensayo | Resultado | Alcance |
|---|---|---|
| JVM | 176 aprobadas, 0 errores, 0 fallos, 0 omitidas | XML de testDebugUnitTest |
| Rust | 5 aprobadas en el núcleo, formato y Clippy correctos | Silencio, límites, escala completa, calibración y concurrencia. Otras cuatro pruebas corresponden al laboratorio histórico |
| [Android 7 · API 24](https://github.com/arleyjesus/SoundFlow/actions/runs/53041743529) | 88 aprobadas | Emulador x86 de CI, Debug |
| [Android 15 · API 35](https://github.com/arleyjesus/SoundFlow/actions/runs/53041743576) | 88 aprobadas | Emulador de CI sobre el mismo commit, Debug. Incluye el selector final |
| Android 35 local | Actualizaciones detalladas por compilación | APK oficial completo sobre las versiones públicas o firmadas, sin borrar datos |
| Android 37 local | Instalación 45 → 46, reinicio, reproducción e inspector | Referencia ac651ef en emulador x86_64 con páginas de 16.384 bytes |
| Lint local | 0 errores y 39 avisos por variante | Misma cifra en Debug y Release, sin deshabilitar reglas |

El corte anterior de 84 instrumentadas precede al selector. El corte de 85 incluye el selector. El de 88 añade tres comprobaciones de permisos de Media3. Los recuentos se indican por versión de Android, sin sumar las repeticiones de CI. La suite incluye permisos de carpeta, historial de colecciones, favoritos, listas, migración, búsqueda, controles, efectos, inspector, recuperación y accesibilidad. Los resultados instrumentados no equivalen a una ejecución de cada prueba sobre Release.

**Lectura de Lint.** Hay 24 avisos de catálogo TOML, 6 sobre extensiones KTX, 3 sobre versiones, 3 sobre el trazado extenso del icono histórico, uno sobre escritura de preferencias, uno de API objetivo y uno de servicio exportado. La [política del servicio](INGENIERIA.md#control-de-la-sesión) se comprueba en onConnect. Lint sigue señalando que el servicio está exportado. La persistencia de sesión escribe fuera de la interfaz. Revisar el objetivo SDK antes de proponer Google Play. No simplificar el vector histórico de forma que altere la referencia aprobada.

## APK definitivo · 1184f56

El único cambio en el código principal desde ac651ef afecta a la autorización de controladores de Media3. Se volvió a firmar el producto con el mismo certificado y se repitieron los controles que dependen de los bytes o de la sesión. Las cuatro bibliotecas nativas mantienen sus huellas.

En Android 15 (API 35), la instalación sobre 4.1.0 mantuvo el UID y la fecha inicial, la concesión SAF, seis pistas y el favorito de prueba. SQLite informó integridad correcta al pasar de esquema 2 a 3. Se retomó la sesión de seis pistas en pausa en 10.557 ms. Con el reproductor en segundo plano se verificaron reproducción, pausa, reanudación, siguiente y anterior mediante teclas de Android y MediaSession. La secuencia fue Umbral → Bruma → Umbral. PSS al pausar de 85.411 KiB. Sin eventos de ANR ni cierre de SoundFlow en ese corte.

## Evidencia previa conservada · ac651ef

Las pruebas siguientes corresponden a la candidata anterior a la restricción de Media3. Documentan el mismo código de migración, identidad, interfaz e inspector. No equivalen a repetir todas las rutas con el binario definitivo.

Se usaron copias aisladas de dispositivos virtuales con archivos sintéticos. Se instaló el APK mediante actualización del paquete existente. Se compararon aplicación instalada, fecha inicial, identidad de usuario Android, integridad SQLite, tablas, contenido de archivos y acceso SAF. La versión 2 de Room se amplió a 3. Se verificaron por separado los vínculos y el orden, porque la fila ahora incluye sortIndex.

| Ruta | Conservación acreditada |
|---|---|
| 4.0.1 (42) → 4.1.1 (46), API 35 | Seis pistas, dos favoritos, una lista de tres pistas, una carpeta, archivos, historial y fechas. Paleta Cool. Orden de identificadores 6, 4, 3 |
| 4.1.0 (45) → 4.1.1 (46), API 35 | Mismas cantidades en un segundo catálogo. Orden 6, 5, 3. Tema claro, seguimiento de sistema y preferencia de letras. Sesión de tres pistas recuperada en pausa a 8.428 ms |
| 4.1.0 (45) → 4.1.1 (46), API 37 | Mismo UID, instante de instalación, seis huellas de audio, permiso y fecha de concesión SAF. Hash del APK instalado verificado. Tras reiniciar se ven seis canciones y un favorito. Sin eventos de ANR o caída registrados en los cortes. El dispositivo no expuso la base privada para la misma comparación SQL |

En ambas pruebas SQL coincidieron las huellas de canciones, carpetas, favoritos y playlists, las preferencias privadas de escucha y las fechas de biblioteca. La única diferencia en las claves de ajustes fue el código de la versión cuyo aviso se había mostrado. Las colas y los efectos que 4.0.1 nunca guardó no podían migrarse.

| Playlist en 4.0.1 | Tras migrar | Tras bajar la primera canción |
|---|---|---|
| ![Mosaico previo](capturas/horizonte401.webp) | ![Mosaico nuevo](capturas/horizonte411.webp) | ![Orden nuevo](capturas/playlist411.webp) |

Tras mover la pista, el orden quedó en **4, 6, 3**. Después del reinicio coincidieron el orden, las seis tablas completas y el permiso SAF. El selector pasó de Cadencia a Cadencia A2. Al cerrar el proceso y tras reiniciar siguió activo únicamente el alias Original. La prueba LauncherIconTest cambia las cuatro opciones y exige exactamente un destino MAIN/LAUNCHER con MainActivity como objetivo.

| Cola tras reiniciar | Perfil A tras reiniciar | Sesión creada en 4.1.0 |
|---|---|---|
| ![Umbral en pausa](capturas/restaurado411.webp) | ![Perfil aplicado](capturas/eqReinicio411.webp) | ![Sesión anterior](capturas/recuperada45.webp) |

Se guardaron seis identificadores en orden 6 a 1, aleatorio, repetición de toda la cola y posición 40.029 ms. Android informó pausa a 40.032 ms tras reiniciar. Después de pulsar reproducir y volver al escritorio, MediaSession informó reproducción a 42.954 ms y respondió al control multimedia de pausa. Audio Lab recuperó el perfil A con +4 dB en 60 Hz y −3 dB en 230 Hz. El cambio se confirmó en el motor del emulador.

## Aspecto y señal

Se recorrieron Flow, Hi-Fi, Studio y Original con la misma pista, el panel de datos y los accesos desde el minirreproductor. Se alternaron cristal y superficies sólidas, claro, oscuro y OLED. Se comprobó el [selector al 200 %](capturas/icon200.webp). La galería conserva las pantallas capturadas, sin simular la interfaz.

| Mitad del archivo · Android 35 | Inicio · Android 37 |
|---|---|
| ![Medición de Umbral](capturas/rust411.webp) | ![Medición de Ladera sur](capturas/inspector37.webp) |

Rust midió aproximadamente 366 Hz en Umbral desde 62,56 s y 322 Hz en Ladera sur desde 0,04 s. Ambas ventanas abarcaron 743 ms del primer canal. El segundo ensayo ejecutó la biblioteca en el sistema de páginas de 16 KiB.

**Mediciones puntuales.** Android 35 registró un arranque frío de 1.335 ms tras actualizar desde 4.0.1 y 280 ms en una vuelta en caliente. PSS de 69.718 KiB en Inicio y 104.910 KiB tras abrir el inspector. Android 37 con renderizado por software informó 3.971 ms al abrir tras la actualización. Son muestras de laboratorio y no percentiles ni una comparación fiable entre teléfonos.

**Reservas.** No se acreditan en este corte ARM físico, Bluetooth real, batería, TalkBack manual, todos los tamaños y orientaciones, catálogos masivos en el APK firmado ni ausencia general de ANR. El evento gráfico anterior sigue bajo observación. Las muestras no acreditan calidad audible ni salida bit-perfect. Los datos disponibles de otros ciclos se conservan en [Evolución 03](../evolution-03/05-validacion.md).
