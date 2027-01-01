# SoundFlow 4.2.0 · Candidata privada de revisión

Base verificada en main y v4.1.3, 8caca06. Código 49 disponible al iniciar. Sin cambios al identificador, permisos de audio, certificado, canal público ni ABI de producción.

## Decisiones y pruebas por bloque

1. Comprobar las referencias, el APK público y la compilación con Rust obligatorio.
2. Ampliar Biblioteca inteligente. Reglas locales evaluadas fuera del hilo principal, revisión explícita de archivos y M3U sin acceso a la red. Probar orden, duplicados y cancelación.
3. Mantener Room v4 y el lector de respaldos antiguos. Verificar el sobre cifrado antes de resolver archivos por contenido. Probar cambio de ruta, ambigüedades y repetición.
4. Separar el ciclo de vida de vídeo del servicio musical. Solo documentos autorizados mediante SAF. Probar rotación, posición y formatos en el emulador.
5. Asociar estadísticas al consentimiento de historial existente. No atribuir fechas ni tiempo a las escuchas anteriores. Probar saltos y borrado.
6. Separar catálogo y reproducción de la interfaz del teléfono. No ampliar la superficie del servicio hasta validar clientes externos.
7. Medir sesión y estrés con respecto a 4.1.3, probar actualización sobre una instalación aislada y revisar Lint, JVM e instrumentación.
8. Verificar artefactos de Android Studio y preparar exclusivamente borradores. La decisión de publicación queda en manos del propietario.

## Catálogo y dispositivos

La cola del teléfono, sus ediciones y la restauración usan MediaCatalog.playable. Las filas para exploración externa se construyen por páginas de hasta 100 entradas. Solo el proceso de la aplicación convierte un ID numérico conocido en una fuente reproducible. Una ruta arbitraria nunca se interpreta como ID. Este contrato permite mantener una cola y una autoridad de transporte.

| Destino | Siguiente paso y prueba de aceptación |
|---|---|
| [Android Auto](https://developer.android.com/training/cars/media/create-media-browser) | Prioridad 1. Preparar MediaLibraryService y MediaLibrarySession con raíz, recientes, favoritas y playlists. Responder por páginas desde snapshots de Room. Validar cada controlador en onConnect y resolver la selección con el catálogo vigente. Probar búsqueda por voz, restricciones al volante, foco, desconexión, reanudación y denegación a clientes no autorizados con [DHU](https://developer.android.com/training/cars/testing/dhu) y un teléfono. El entorno local carece de esa combinación. Se conserva MediaSessionService y no se anuncia compatibilidad. |
| [TV y Google TV](https://developer.android.com/design/ui/tv/guides/styles/focus-system) | Navegación lateral, filas de portadas y ficha con acción principal. Foco inicial determinista, borde y escala con reserva de espacio. Guardar ID y desplazamiento por fila. Atrás vuelve al elemento original. Reproductor a diez pies, texto legible y transporte por mando. Probar teclas repetidas, retorno del sistema y ausencia de trampas de foco con D-pad físico. |
| [Tablets y plegables](https://developer.android.com/develop/adaptive-apps/guides/canonical-layouts) | Ventana compacta con una vista. En ancho suficiente, colección y detalle simultáneos, controles a la derecha. Probar cambio de bisagra y multiventana sin recrear la sesión. |
| [Cast](https://developers.google.com/cast/codelabs/cast-videos-android) | El receptor necesita acceso al contenido. Una URI SAF local no es transportable. Evaluar servidor privado autorizado o entrega temporal con consentimiento y expiración. Exigir sincronización de posición, pérdida de red y devolución al teléfono. |
| [Bluetooth](https://developer.android.com/media/media3/session/control-playback) y [Wear OS](https://developer.android.com/design/ui/wear/guides/patterns/media/controls) | Primero controles del sistema sobre MediaSession. Validar AVRCP, pérdida de foco, desconexión y acciones desde reloj antes de crear un cliente propio. |
| [Samsung Tizen](https://developer.samsung.com/smarttv/develop/getting-started/quick-start-guide.html) y [LG webOS](https://webostv.developer.lge.com/develop/specifications/web-api-and-web-engine) | Clientes web de TV separados del APK, sobre catálogo remoto autorizado. Verificar por modelo el navegador, mando, formatos y políticas de tienda. Posponer hasta contar con un servidor y equipos de prueba. |

## Fuentes, privacidad y rendimiento

* La inspección por contenido compara SHA-256 de todos los bytes. Una etiqueta diferente puede dar dos archivos distintos de la misma grabación. Las sugerencias de Smart DJ por título, artista y duración siguen separadas. Los archivos inaccesibles pueden haber cambiado de carpeta o perdido permiso. No se reubican de forma automática.
* La verificación lee cada fuente en bloques de 64 KiB, con cancelación cooperativa. No se reutiliza una huella antigua como prueba de igualdad. Los nombres M3U se resuelven dentro del catálogo, sin descargar enlaces ni seguir rutas. Los nombres repetidos se omiten y la primera aparición fija el orden.
* [SAF](https://developer.android.com/training/data-storage/shared/documents-files) concede acceso solo a documentos elegidos para vídeo. La actividad privada tiene su propio ciclo de vida, obtiene foco de audio mediante ExoPlayer y pausa al dejar de estar visible. La [ventana flotante](https://developer.android.com/develop/ui/compose/system/picture-in-picture) depende de la autorización del sistema. [Pistas Media3](https://developer.android.com/reference/androidx/media3/common/TrackSelectionOverride) para idioma y audio solo. Los analizadores SRT y VTT de Media3 generan la línea de tiempo local, consultada por posición para recuperar frases después de un salto. Miniaturas acotadas desde API 27. El audio de vídeo requiere que la pantalla de vídeo siga visible.
* Historial desactivado inicialmente. Cada reproducción se acredita una vez con 30 segundos de avance real o media pista corta, mínimo un segundo. Las muestras separadas más de 2,5 s se descartan. Después del umbral se consolidan intervalos de 15 s, pausa y transición. Un cierre abrupto puede perder la última fracción. Día local al guardar, hasta 3.650 días, 50.000 marcas de última escucha y los 2.000 contadores del modelo anterior. La racha cuenta días consecutivos con escuchas válidas hasta hoy. Los temas olvidados requieren una fecha verificable. Borrar invalida entregas pendientes.

## Decisiones para 4.3

| Función | Recomendación y límite |
|---|---|
| Ecualización paramétrica y DSP | Evaluar biquads según el [recetario W3C](https://www.w3.org/TR/audio-eq-cookbook/) sobre PCM con un [AudioProcessor Media3](https://developer.android.com/reference/androidx/media3/common/audio/AudioProcessor). Medir estabilidad, respuesta por frecuencia, cambios suavizados, latencia y clipping. Comparar Kotlin con Rust por bloques preasignados. Dejar efectos del sistema como ruta predeterminada. |
| ReplayGain | Leer ganancia y pico de pista y álbum, con margen anticlip y bypass. Para análisis opcional offline contrastar [ReplayGain 2](https://wiki.hydrogenaudio.org/index.php?title=ReplayGain_2.0_specification) y [EBU R128](https://tech.ebu.ch/loudness/). Conservar las etiquetas originales. |
| Continuidad y crossfade | Medir primero [transiciones de playlists](https://developer.android.com/media/media3/exoplayer/playlists) con pares sin silencio y muestras contiguas en PCM, AAC y MP3. El fundido requiere dos flujos, mezcla con margen de pico y pruebas de batería. Excluir álbumes continuos por defecto. |
| DAC y alta resolución | Consultar [capacidades del mezclador y ruta USB](https://developer.android.com/media/platform/improve-audio-playback) por dispositivo. Registrar archivo, PCM decodificado y salida efectiva por separado. Exigir medición externa para declarar salida bit-perfect. |
| Servidores y radio | Adaptador [OpenSubsonic](https://opensubsonic.github.io/docs/endpoints/stream/) por cuenta y TLS, caché separada y cierre de sesión. Radio mediante [HLS en Media3](https://developer.android.com/media/media3/exoplayer/hls) o flujo MP3 autorizado, con límite de reintentos, control de datos y consentimiento previo. |
| YouTube | Evaluar únicamente [reproductor oficial visible](https://developers.google.com/youtube/iframe_api_reference) con sus controles y [políticas](https://developers.google.com/youtube/terms/developer-policies-guide). Excluir descarga, separación de audio, mezcla con la cola local y reproducción oculta. |

El inspector Rust FFT continúa en las cuatro ABI. Para deduplicación exacta se usa MessageDigest sobre flujos del proveedor. Trasladar la lectura de documentos o el índice de Room a Rust añadiría conversiones y gestión de permisos. Reservar comparativas para huellas acústicas, envolventes de onda y lotes de muestras ya decodificadas. Seguir las [recomendaciones JNI](https://developer.android.com/ndk/guides/jni-tips) y comprobar [páginas de 16 KiB](https://developer.android.com/guide/practices/page-sizes) al empaquetar.

## Migración portable SFP2

En Android 8 o superior la ruta de producción cifra SFP2 con el sobre SFE1 existente. Usa AES-GCM, sal y nonce aleatorios, PBKDF2-HMAC-SHA256 con 600.000 iteraciones. La frase se introduce en memoria y no se persiste. Al guardar, se relee el documento, se autentica y se compara con los bytes generados. Al abrir, se valida antes de descomprimir. Se conserva la lectura del formato anterior del mismo catálogo. Android 7 conserva SFC local y no pretende transportar el historial en claro.

La carga comprimida contiene una tabla de canciones con índices propios, SHA-256 del contenido, título, artista, álbum, fecha de alta conocida, favoritos, contador y última escucha. Las listas guardan secuencias de índices. Luego se guardan apariencia, orden, perfiles A/B y activo, reglas y actividad diaria. El máximo es 5 MiB de carga cifrable, 24 MiB descomprimidos, 50.000 pistas, 5.000 listas, 250.000 vínculos y 100 reglas. Si se exceden los límites hay que revisar el catálogo antes de exportar. No se incluyen URI privadas, sesión automática, secretos, permisos ni opciones de red. Los fondos, portadas externas, icono del launcher y catálogo de vídeo son locales al dispositivo.

Las rutas, duración, tamaño, fecha de modificación e ID de Room no identifican por sí solos una canción en otro teléfono. Un cambio de etiquetas **dentro del archivo** altera la huella. Una edición en Room conserva la correspondencia. Solo se acepta una coincidencia por contenido en ambos lados. Archivos ausentes o repetidos quedan pendientes de resolver en las carpetas y se puede repetir la vista previa. Las estadísticas diarias son globales e incluyen temas que quizá no se puedan vincular.

Antes de confirmar se recalculan las huellas vinculadas y se coteja la instantánea de Room. Una transacción reúne favoritos, alta más antigua, etiquetas opcionales y listas. Los vínculos existentes conservan el orden y los nuevos se agregan en orden de origen. Las listas homónimas se emparejan por aparición. Los datos adicionales se aplican por etapas idempotentes. Un error posterior al commit de Room requiere reabrir la copia y repetir la importación. No existe una transacción global entre Room, DataStore y SharedPreferences. Para evitar duplicar escuchas se conserva el máximo por registro, lo que puede subestimar la actividad de dos teléfonos usados en paralelo. El consentimiento local de historial permanece independiente. Los efectos solo se deben aplicar en hardware compatible.

No se empaqueta música. Una opción futura requeriría consentimiento explícito por carpeta, estimación previa de espacio, transferencia reanudable por bloques, verificación por archivo y comprobación de derechos de copia. Añadir audio a este contenedor pequeño elevaría el consumo y el riesgo de interrupción.
