# Por qué reaparecía el marcador de portada

[Comparación con 4.2.0](resultados.md) · [Audio Lab](../dsp-foundation/README.md)

En 4.2.0 la fila se desmontaba al salir de la ventana de la lista. Al volver, CoverImage empezaba sin modelo y esperaba **105 ms** en las filas sin transición, incluso teniendo la imagen decodificada. La intención era evitar abrir archivos atravesados durante un desplazamiento rápido. La demora también afectaba a las portadas conocidas. Además, el acierto en disco comprobaba las dimensiones y cambiaba la fecha del JPEG. Coil 2.7.0 usa por defecto esa fecha en la clave de archivo. Un acierto podía convertirse en una nueva decodificación.

La caché anterior ya serializaba las extracciones y limitaba las imágenes, pero la clave basada en el ID de la fila duplicaba fuentes repetidas. La poda recorría el directorio en cada escritura con un máximo de 500 MiB. No se detectó un motivo para conservar ese coste en cada acceso ni para crear una segunda caché de píxeles.

## Ruta implementada

1. **Visibles y recientes.** Una fila nueva consulta una LRU de 768 referencias a File. La clave de revisión usa URI de portada o contenido, ruta o ID de reserva, longitud y fecha de modificación. Compose conserva el resultado por revisión. La ruta conocida puede entregar el modelo en la primera composición. Se retira la espera fija y se evita animar el desplazamiento de filas. No se consulta Room ni SAF durante la composición.
2. **Píxeles.** El ImageLoader compartido de [Coil](https://coil-kt.github.io/coil/image_loaders/) mantiene la RAM. Inspección de sus fuentes locales 2.7.0, incluida la política FileKeyer, el cálculo del tamaño y RealImageLoader. Los valores por defecto son 20 % del heap o 15 % en dispositivos de poca memoria. Es un presupuesto y no una reserva. Atiende los avisos de memoria de Android. La petición de CoverImage usa 256 px y clave explícita thumb más el nombre de archivo. Puede haber otra representación legítima en el reproductor o un mosaico.
3. **Disco regenerable.** El nombre contiene SHA-256 de la identidad, sin la URI en claro. Un archivo conocido se reutiliza sin tocar su fecha. En un proceso nuevo se comprueba la cabecera antes de reutilizarlo. Una expulsión o error permite un reintento. El directorio cacheDir puede ser vaciado por Android. Los JPEG de 4.2 se mantienen como candidatos a poda y no se asume que su ID corresponda a la nueva URI.
4. **Original.** Solo ante falta de miniatura válida se intenta extraer la imagen incrustada. Se vuelve a consultar bajo exclusión de escritores en IO. Se comprueba cancelación, se libera MediaMetadataRetriever y se guarda JPEG 85 con AtomicFile. La carencia confirmada se recuerda 60 s para hasta 256 claves. Una llamada de proveedor ya iniciada puede tardar antes de devolver el control. El fallback a otra URI de portada sigue pasando por Coil.
5. **Límites.** Presupuesto de miniaturas de hasta 128 MiB o 1/16 del espacio libre, el menor. Se exige margen de 1 MiB. Se recalcula al comenzar a escribir, tras 128 escrituras o al acercarse al límite. Bajo presión se intenta bajar a cuatro quintos del presupuesto, priorizando archivos antiguos fuera del conjunto reciente. Solo se consideran nombres propios. Lint UsableSpace quedó visible porque la política utiliza el espacio ya disponible sin solicitar al sistema desalojar otros datos.

[Android LruCache](https://developer.android.com/reference/android/util/LruCache) y [recomendaciones para Compose](https://developer.android.com/develop/ui/compose/performance/bestpractices) orientan la separación de la identidad de la fila y la revisión del recurso. Se conserva la composición diferida y su anticipación de vecinos. No se lanza precarga general sobre SAF. La navegación o rotación puede recrear un composable sin invalidar la miniatura. Sin una nueva revisión informada por el proveedor, dos archivos de igual tamaño y fecha bajo la misma URI pueden conservar una portada obsoleta. La limpieza manual ofrece una salida.

## Tamaños y controles

| Superficie | Elección |
|---|---|
| Filas, búsqueda, cola, biblioteca inteligente, minirreproductor y detalle de listas | Modelo de 256 px para vistas pequeñas. La fila de 74 dp ocupa unos 231 px a 500 dpi. |
| Álbumes, mosaicos de listas, recientes y selector | Compartir archivo submuestreado hasta 320 px. Las variantes de Coil se ajustan según el componente. Evitar descargar o decodificar el original para cada celda. |
| Artistas | Mantener la política separada de 32 MiB y 2 MiB por descarga, con portada local o inicial como alternativa. |
| Reproductor completo | Mantener PlayerArtwork hasta 1024 px con fondo reducido y color dominante. El trabajo de carátulas de sesión Media3 sigue separado del desplazamiento. |
| Vídeo | VideoStore conserva su límite de concurrencia y caché propia. Fotograma escalado 360 × 240 a partir de API 27. |
| Otras densidades, tablet y TV | Medir píxeles físicos antes de introducir otra variante. No se añaden plataformas en este bloque. |

En **Perfil → Ajustes → Caché de portadas** se muestran miniaturas, imágenes de artistas y el total del directorio temporal. No hay una cuota independiente de letras que pueda informarse con precisión. Limpiar miniaturas descarta los archivos de portada administrados y libera la memoria de Coil, sin tocar archivos originales, listas, base de datos, perfil, respaldos ni descargas de artistas.

## Comparación pública

| Referencia | Evidencia y consecuencia |
|---|---|
| [Poweramp](https://forum.powerampapp.com/kb/en_us/faq/how-album-art-for-a-track-is-selected-r15/) | Documenta selección y [almacenamiento de imágenes](https://forum.powerampapp.com/kb/en_us/guides/where-does-poweramp-store-downloaded-cover-artwork-files-for-albums-artists-etc-r40/). Distinguir origen, revisión y archivo temporal. |
| [Musicolet](https://play.google.com/store/apps/details?id=in.krosbits.musicolet) y [Oto Music](https://play.google.com/store/apps/details?id=com.piyush.music) | Sus fichas muestran usos de biblioteca local, etiquetas y carátulas. Son referencias de experiencia al volver a las colecciones. No publican en esas fichas una política LRU medible. |
| [AIMP para Android](https://aimp.ru/?do=features&os=android) | Referencia de biblioteca y reproducción local. Su [historial](https://aimp.ru/?do=changelog&os=android&ver=200) no permite asignar un presupuesto actual de RAM por portada. |
| [VLC Android](https://github.com/videolan/vlc-android/blob/master/application/vlc-android/src/org/videolan/vlc/util/ThumbnailsProvider.kt) | El código abierto permite seguir la resolución de miniaturas por clase de medio. En SoundFlow conservar vídeo separado evita tratar una película como una etiqueta musical. |
| [Spotify](https://support.spotify.com/ws/article/storage-information/) | Distingue caché y descargas. Usar una acción con alcance explícito. |
| [Apple Music](https://support.apple.com/en-ie/102344) y [YouTube Music](https://support.google.com/youtubemusic/answer/6313535) | Sus flujos diferencian contenido disponible sin conexión de la biblioteca. La limpieza de recursos regenerables no debe borrar medios del usuario. |

No se midieron productos de terceros. Las decisiones de precarga, GC y retención descritas arriba corresponden a SoundFlow. No se encontró una ventaja medida para pasar la caché a Rust. El trabajo costoso observado proviene de identidad, esperas, IO y decodificación. La implementación de plataforma conserva la cooperación con Compose y Coil y deja la ruta PCM sin dependencia de la caché.
