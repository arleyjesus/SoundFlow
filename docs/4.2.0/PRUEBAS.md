# SoundFlow 4.2.0 · Histórico de la primera candidata

**Consulta el [informe de estabilización vigente](ESTABILIZACION.md)** para el código fde54d4, los instaladores, las huellas definitivas y la comparación con alimentación externa. A continuación se conservan los resultados anteriores de e161051, incluidas las mediciones desfavorables previas a la estabilización. Las huellas de esta sección solo corresponden al primer ensayo.

[Guía de uso](CAMBIOS.md) · [Arquitectura y límites](ARQUITECTURA.md) · [Referencia 4.1.3](https://github.com/arleyjesus/SoundFlow/blob/v4.1.3/docs/4.1.3/PRUEBAS.md)

## Compilación y distribución

Código de la app en e161051 sobre 8caca06, código Android 49. Se mantienen el paquete, Room v4, Cadencia, Prisma, el actualizador, los perfiles y el control de acceso a Media3. Rama de revisión sin fusión. El APK Release es el único instalador previsto para el borrador. El AAB y el APK Debug se conservan localmente.

| Artefacto | Bytes | SHA-256 |
|---|---:|---|
| APK Release | 6.096.775 | `cf615a043aa16a23207b7c32319ca37720c27ed50c0af2dea53649fa6734b5ae` |
| AAB Release | 9.289.066 | `92a3330a9e02c6ccebd9a43aeca7d5fc79a24f04d509a219b473894bb67eaf74` |
| APK Debug | 29.250.437 | `e66fbdb66e64807c7ccd5b472d5138b3cf443b1b2a0c6fcdb9c31ec84c427483` |

Certificado Release SHA-256 `31cbd14903f1fb7fe086efe8650d2465fbf7cfb6b9ffeaeef7adf01e1d91419b`. Coincide con 4.1.3. Se verificaron apksigner, zipalign, jarsigner, bundletool, manifiestos, integridad ZIP y páginas de 16 KiB. Mismo DEX, mapa de optimización R8 y bibliotecas soundflow_core de arm64-v8a, armeabi-v7a, x86 y x86_64 en los dos Release. El APK creció 462.119 bytes, un 8,2 %. Se reutilizan las dependencias de 4.1.3.

## Comprobaciones automatizadas

| Entorno | Resultado |
|---|---|
| JVM local | 184 pruebas aprobadas, cero omitidas |
| Lint Debug | 0 errores, 49 advertencias. Persisten sugerencias de modernización KTX |
| [Android 7 · API 24](https://github.com/arleyjesus/SoundFlow/actions/runs/53163682424) | 108 pruebas instrumentadas aprobadas |
| [Foundation · API 35](https://github.com/arleyjesus/SoundFlow/actions/runs/53163682411) | 109 pruebas instrumentadas aprobadas. Compilación, JVM, esquema, Lint, R8, Rust, formato, Clippy y empaquetado nativo aprobados |

Los controles focalizados locales están incluidos en las suites correspondientes. La prueba portable cifrada requiere API 26 o posterior. Se comprobó el rechazo de una copia alterada, el cambio de ID y URI entre bases de ensayo, el orden, la segunda restauración, los archivos ausentes, la ambigüedad y el cambio de contenido tras la vista previa. Las bases son independientes dentro del emulador. Queda por comprobar la migración completa entre dos teléfonos.

## Actualización desde la versión pública

En una sesión desechable de Android 35 x86_64 se instaló el APK de 4.1.3 con SHA-256 `8d65a1c82e202cd8807edbc6f39bfe7a71427a3670751ff2ddebea43dcbdccbf`. Se activó el historial y acreditó una escucha de Umbral. Se instaló encima la candidata mediante instalación de reemplazo y se contrastaron dos lecturas, tras abrir y tras cerrar el proceso y reabrir. Se conservaron UID e instante original de instalación.

<img src="capturas/hist413.webp" width="29%" alt="Historial de Umbral en 4.1.3"> <img src="capturas/actualizacion.webp" width="29%" alt="Aviso de actualización 4.2.0"> <img src="capturas/hist420.webp" width="29%" alt="Historial conservado en 4.2.0">

Las seis tablas comparadas conservaron sus huellas, incluidas las fechas, seis canciones, una favorita, una carpeta, la playlist Horizonte y sus tres relaciones en orden 6, 4, 3. Integridad SQLite correcta. Se conservaron las huellas de los seis archivos, el permiso SAF, el historial, las preferencias de fechas y la sesión. En los ajustes generales solo cambió el aviso de versión instalada. El canal público queda en 4.1.3. No se puede probar una descarga pública de un borrador desde Ajustes.

## Recorrido de las funciones nuevas

Capturas de desarrollo en el mismo AVD con seis pistas de laboratorio. Algunas corresponden a pasos intermedios y muestran los textos previos a las correcciones de singular. Las capturas del apartado de actualización pertenecen a las compilaciones oficiales firmadas.

<img src="capturas/explorar.webp" width="23%" alt="Explorar canciones"> <img src="capturas/analisis.webp" width="23%" alt="Inspección completa de seis archivos"> <img src="capturas/lista.webp" width="23%" alt="Tres coincidencias M3U y una ausente"> <img src="capturas/creada.webp" width="23%" alt="Playlist Cadencia creada">

El recorrido detectó que al insertar el resultado de lectura M3U se perdía el formulario. Se le dio una identidad estable y se repitió la operación hasta crear Cadencia. El intercambio acepta UTF-8 y rutas relativas por nombre de archivo. Una URL no se reproduce ni descarga. La revisión diferenció archivos inaccesibles, portadas y contenido idéntico. Se probaron las reglas combinadas, los filtros temporales y los permisos de catálogo.

<img src="capturas/copias.webp" width="28%" alt="Copia portable"> <img src="capturas/pausa.webp" width="28%" alt="Contador local en pausa"> <img src="capturas/optin.webp" width="28%" alt="Vídeo habilitado en Perfil">

Insights acreditó una sola reproducción a los 30 s. Se observó el avance a 45 s y el guardado a 52 s al pausar. Las pruebas de preferencias cubren el consentimiento y el rechazo de una escritura tardía después del borrado.

<img src="capturas/video0.webp" width="23%" alt="Primer acceso a Vídeo"> <img src="capturas/guardado.webp" width="23%" alt="Vídeo con posición de 45 segundos"> <img src="capturas/letras420.webp" width="23%" alt="Subtítulos tras recuperar el vídeo"> <img src="capturas/pip2.webp" width="23%" alt="Ventana flotante sobre Perfil">

![Vídeo horizontal con subtítulo activo y opciones laterales](capturas/letrasH.webp)

En el vídeo sintético de 95 s con dos pistas se verificaron miniatura, duración, cambio de pista y velocidad, desactivación del vídeo, pantalla completa, ventana flotante y retorno. Se detectó una frase ausente al reanudar el SRT. Tras corregir la consulta temporal se comprobó el mismo texto al reabrir en 0:45 y al girar. No se certifica la salida acústica. Quedan por validar en hardware los gestos de brillo y volumen, otros códecs, WebVTT y la transición entre vídeos de una lista.

## Estrés y recuperación en la candidata firmada

Mismo AVD de referencia, 1220 × 2712, 500 dpi, GPU del anfitrión y seis archivos sintéticos de 125 segundos. Inyección de toques con ADB, contadores gfxinfo reiniciados por serie, PSS al final y comprobaciones de MediaSession inmediatamente, a dos y cinco segundos. Los tiempos de inyección incluyen el coste de instrumentación. Las lecturas de memoria no constituyen un perfil de asignaciones.

| Serie | Inyección (s) | PSS (MiB) | Tardíos | P95 (ms) |
|---|---:|---:|---:|---:|
| 4.1.3 histórica · 80 | 7,92 | 107,1 | 270/706 | 109 |
| 4.1.3 histórica · 100 A | 9,44 | 122,1 | 312/815 | 101 |
| 4.1.3 histórica · 100 B | 9,42 | 109,4 | 326/822 | 97 |
| 4.2.0 · 80 | 14,95 | 116,6 | 391/514 | 250 |
| 4.2.0 · 100 A | 18,24 | 85,8 | 472/621 | 200 |
| 4.2.0 · 100 B | 17,67 | 81,3 | 453/588 | 250 |
| 4.2.0 · 100 pausas y reanudaciones | 16,74 | 86,8 | 476/601 | 200 |
| 4.2.0 · 80 con Gradle detenido | 14,07 | 101,2 | 364/500 | 200 |
| 4.2.0 · 100 con Gradle detenido | 17,24 | 111,8 | 457/583 | 200 |
| 4.2.0 · 102 siguientes con repetición | 14,86 | 98,1 | 305/482 | 150 |

Todas las ráfagas alternadas volvieron a Espiral. Al soltar podía verse Ladera sur temporalmente. A los dos segundos ya coincidía el título y a los cinco se observaba avance. Con repetición desactivada se alcanzó el final de la cola en el minirreproductor. Con repetición de lista, 102 siguientes regresaron a Luz de páramo tras 17 vueltas. La fluidez bajo carga sigue siendo un riesgo. En el arranque del AVD durante la compilación hubo dos ANR del sistema, en SystemUI y Phone. El anfitrión llegó a unos 330 MiB libres. Al liberar el daemon inactivo de Gradle quedaron unos 4,2 GiB libres y el P95 siguió elevado. La diferencia en la propia velocidad de entrada obliga a comparar también la versión anterior en el entorno actual.

### Recuperación de sesión

En 4.1.3 el intervalo periódico era de 15 s. Ahora es de 5 s hasta 5.000 elementos y 10 s para colas mayores. Las ráfagas de eventos se agrupan con un mínimo de 300 ms entre escrituras y se descarta el estado repetido. El guardado sigue siendo opcional. En una interrupción forzada, la posición estimada por MediaSession era de 50,94 s frente a 48,326 s guardados. Al reabrir se recuperó la pista en pausa, con las seis referencias en el mismo orden. Desfase aproximado de 2,6 s en esta muestra frente a los 11 s de referencia. No es un máximo garantizado.

<img src="capturas/restCola.webp" width="26%" alt="Sesión retomada en pausa"> <img src="capturas/regreso420.webp" width="26%" alt="Flow después de girar">

![Mismo título en horizontal](capturas/giro420.webp)

En la prueba de continuidad hubo seis muestras de MediaSession separadas unos 24 s. Las seis indicaban reproducción activa. Se observó el paso de Luz de páramo a Umbral, cinco ciclos de giro y retorno a segundo plano. PSS de 83,6 a 93,4 MiB en ese tramo. Sin ANR ni cierre registrado para el paquete de SoundFlow en el búfer de eventos consultado. El AVD trabajó sin altavoz.

### Inspector y coste de JNI

En Debug x86_64, tras 12 calentamientos, mediana de 51 rondas. Un bloque de 32.768 muestras tardó 1,264 ms frente a 3,268 ms repartido en 16 llamadas de 2.048. Se incluyen análisis, conversiones y asignaciones. La ruta de rechazo por tamaño, invocada por reflexión en lotes de 100, midió 6,37 µs por llamada incluyendo reflexión y validación. No aísla el coste puro de JNI ni acredita ventaja de Rust en huellas, SAF o indexación.

### Alcance

Sin dispositivo ARM físico conectado. Siguen pendientes Bluetooth, TalkBack con usuario, consumo energético, suspensión prolongada, sesiones de horas, salida real, latencia acústica, Android Auto con DHU y dispositivos de TV, Cast o Wear. El emulador se ejecutó sin salida sonora física.

## Biblioteca de 10.000 filas

Se añadieron 9.994 filas sintéticas en una transacción limitada al AVD temporal. La prueba amplía el catálogo sobre seis archivos ya indexados. No mide el coste de leer 10.000 documentos distintos. Se comprobó integridad SQLite, 10.000 fechas de modificación disponibles y cero altas inventadas. El catálogo se abrió con 499 h y 54 min. Doce gestos de 350 ms desplazaron el primer título visible de 10.000 a 9.922.

<img src="capturas/grid420.webp" width="32%" alt="Biblioteca de 10.000 canciones en el APK Release">

En esa serie se registraron 62/275 fotogramas tardíos (22,55 %), P95 de 53 ms y 106,0 MiB PSS. La referencia histórica publicada de 4.1.3 era de 4/276, 18 ms y 106,5 MiB. Ambas lecturas usan documentos en caché y seis fuentes subyacentes.

### Estado de la comparación en la primera candidata

El segundo arranque para repetir la referencia 4.1.3 se interrumpió por batería baja del anfitrión durante la preparación del AVD. Las series históricas son las publicadas y las nuevas son mediciones independientes. No puede atribuirse el cambio de latencia únicamente al código. El contraste que quedó pendiente en esta etapa se trasladó al [informe de estabilización](ESTABILIZACION.md).
