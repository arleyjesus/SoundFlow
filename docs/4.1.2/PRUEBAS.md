# Validación de SoundFlow 4.1.2

[Aplicación](https://github.com/arleyjesus/SoundFlow/commit/0834552) · [Pruebas y CI](https://github.com/arleyjesus/SoundFlow/commit/4d81a16) · [Cambios](CAMBIOS.md)

## Dos recorridos

Se reprodujeron observaciones del POCO X7 Pro en un AVD Android 15 x86_64 con [resolución de referencia](https://www.mi.com/co/product/poco-x7-pro/specs/) de 1220 × 2712, 500 dpi simulados, gestos y teclado virtual. Para contrastar se usaron 720 × 1280, 360 dpi, rotación y texto al 200 %. Las imágenes de esta tabla proceden de la aplicación firmada. Los seis audios son tonos sintéticos de prueba.

| 4.1.1 | 4.1.2 | Interacción comprobada |
|---|---|---|
| ![Panel parcial](capturas/aSheet.webp) | ![Crear desde el panel](capturas/bCrear.webp) | El panel quedaba en la posición intermedia. Se abre expandido. Crear con el teclado, renombrar y confirmar la eliminación se probaron con una lista temporal. |
| ![Acción tapada](capturas/aAddIme.webp) | ![Guardar accesible](capturas/bAddIme.webp) | La búsqueda «Um» devuelve dos filas. Guardar mantuvo las tres seleccionadas, incluidas las ocultas. |
| ![Detalle anterior](capturas/aDetail3.webp) | ![Detalle actual](capturas/bDetail.webp) | Portada cuadrada, selección de imagen de prueba y retorno al mosaico, favoritos interactivos, orden temporal y manual. |
| ![Controles en dos líneas](capturas/aLibrary.webp) | ![Controles estables](capturas/bLibrary.webp) | El recuento empujaba el orden a otra fila. Se independizó y se comprobó el menú de orden y el formulario de filtros. El símbolo de colección usa el mismo trazo redondeado que sus vecinos. |
| ![Modos y categorías mezclados](capturas/aSearchIme.webp) | ![Cuatro categorías](capturas/bSearch.webp) | El modo de coincidencia desplazaba Álbumes. Se probó el campo, el cambio de modo, los resultados agrupados con carátula, la limpieza y el cierre del teclado. |
| ![Selector anterior](capturas/aStyles.webp) | ![Vista previa del reproductor](capturas/bGrid.webp) | Se seleccionaron y abrieron los cuatro reproductores con Umbral. Se comprobó el tema claro, oscuro, OLED y el cambio entre superficies sólidas y cristal. |

En el recorrido inicial también se observó una eliminación inmediata desde el menú, un singular incorrecto para grupos de una canción y un mensaje de sesión guardada que persistía al cambiar de acción en la cola. La confirmación protege la lista completa. El menú de cada pista conserva la acción directa de retirarla de la selección.

## Pruebas reproducibles

| Control | Resultado |
|---|---|
| JVM | 176 aprobadas, sin omisiones, fallos ni errores |
| Rust | 5 pruebas del núcleo de producción y 4 del laboratorio histórico, formato y Clippy correctos |
| [Android 7, API 24](https://github.com/arleyjesus/SoundFlow/actions/runs/53048454250) | 92 pruebas instrumentadas aprobadas |
| [Android 15, API 35](https://github.com/arleyjesus/SoundFlow/actions/runs/53048454174) | 92 aprobadas, esquema y controles nativos de CI correctos |
| Lint Debug y Release | 0 errores y 39 advertencias en cada variante. El primer intento local se interrumpió por compilaciones solapadas. Las verificaciones finales se ejecutaron por separado. |

Las pruebas instrumentadas usan Debug. Las cuatro pruebas nuevas de RefinementTest forman parte de las 92 de cada plataforma. El selector de motor en SearchFlowTest ahora localiza el control por su descripción accesible y conserva el ejercicio de la coincidencia y reproducción. El resto se comprobó mediante interacción con el APK Release.

## Actualización local sobre la versión pública

En una sesión temporal del emulador, Android aceptó la actualización directa de 46 a 47. Coincidieron la fecha de primera instalación, UID, esquema e integridad de Room, los datos de canciones, carpetas, relación y orden de la playlist Horizonte, favorito, archivos de audio, permisos persistentes y sesión. La comparación por clave de DataStore detectó únicamente el nuevo código del aviso de versión. El orden 6, 4, 3 pasó a 4, 6, 3 al bajar Umbral. Se verificó tras cerrar el proceso tanto en la base de datos como en pantalla.

El APK de producción pesa 5.601.864 bytes. El AAB local pesa 8.483.981 bytes. El certificado histórico validado en ambos tiene la huella SHA-256 `31cbd14903f1fb7fe086efe8650d2465fbf7cfb6b9ffeaeef7adf01e1d91419b`. Coinciden el DEX, los cuatro binarios del núcleo y el mapa de R8. Se verificaron CRC, manifiestos, firma, alineación ELF y empaquetado del APK para páginas de 16 KiB y estructura del bundle. [Huellas públicas](https://github.com/arleyjesus/SoundFlow/releases/download/v4.1.2/SHA256SUMS.txt).

## Alcance en dispositivo

Se comprobó Inicio, la recuperación en pausa, favoritos, artistas, álbumes, carpetas, el minirreproductor, la cola de seis canciones, el temporizador, el estado sin letras locales y sin consultas, la configuración de iconos, el ecualizador y el espectro con Rust. El sistema confirmó los ajustes de audio. La sesión continuó con la pantalla apagada. Android aceptó los comandos multimedia de siguiente y pausa mediante la sesión. La inyección directa de teclas con la pantalla apagada no permitió acreditar los botones físicos.

### Pantalla y rendimiento

| Dos tamaños | Catálogo sintético |
|---|---|
| ![Búsqueda al 200 %](capturas/bBig.webp) | ![Diez mil filas](capturas/bLarge.webp) |
| ![Categorías al desplazar con teclado](capturas/bWideScroll.webp) | ![Cambio de orden](capturas/bLOrdered.webp) |

En horizontal con el teclado abierto quedaba una franja de categorías recortada. La vista ahora permite deslizar el conjunto y cerrar el teclado con su acción de búsqueda. Las listas continúan virtualizadas. Con texto muy grande hay desplazamiento horizontal en las barras. Los cuadros cortos admiten desplazamiento hasta las acciones.

Los 10.000 registros de estrés se generaron en una capa temporal del emulador. Al probar identificadores sintéticos con fragmentos únicos sobre un mismo documento SAF, la resolución de fechas sin caché seguía en curso después de 90 segundos y se interrumpió. La consulta de fechas por URI precede al primer listado y se conserva de 4.1.1. Para aislar el diseño se reutilizaron los seis documentos con fechas disponibles, manteniendo 10.000 filas y sus claves independientes. La biblioteca mostró 499 h 54 min. Los controles siguieron disponibles tras desplazarse y reordenar. El caso de 50.000 del test de interfaz valida el texto del encabezado, no una carga completa.

Muestras de gfxinfo en emulador, con captura de pantalla, bajo cargas diferentes. Los recorridos de 4.1.1 y 4.1.2 registraron 1.085 de 3.716 y 578 de 2.871 fotogramas tardíos respectivamente. Ambos tuvieron un percentil 95 de 85 ms. La memoria PSS de 4.1.2 en ese corte fue de 116.441 KB. Con 10.000 filas hubo 76 de 114 fotogramas tardíos, percentil 95 de 300 ms y 95.305 KB de PSS. El arranque y el ordenamiento forman parte de la muestra corta. Se debe medir de nuevo en ARM antes de extraer conclusiones sobre velocidad o memoria. No se registraron eventos de ANR ni de cierre por error del paquete en los cortes consultados.

### Límites

No hubo teléfono ARM conectado. Quedan pendientes POCO físico, TalkBack con lectura efectiva, Bluetooth, botones externos, batería, suspensión profunda y rendimiento sostenido con una colección física grande. La semántica de Compose, el apagado de pantalla y las inspecciones del empaquetado cubren aspectos parciales. No se tramitó registro de desarrollador ni distribución en Google Play.

### Evidencias adicionales

[Teclado horizontal](capturas/bWide.webp) · [Renombrar](capturas/bRename.webp) · [Confirmar eliminación](capturas/bDelete.webp) · [Mover](capturas/bMove.webp) · [Tras reiniciar](capturas/bRestart.webp) · [Filtros](capturas/bFilters.webp) · [Modo de búsqueda](capturas/bModes.webp) · [Grupos](capturas/bGroups.webp) · [Artistas](capturas/bArtist.webp) · [Álbumes](capturas/bAlbum.webp) · [Favoritos](capturas/bHeart.webp) · [Carpetas](capturas/bFolders.webp) · [OLED](capturas/bOled.webp) · [Cola](capturas/bQueue.webp) · [Temporizador](capturas/bTimer.webp) · [Letras](capturas/bLyrics.webp)
