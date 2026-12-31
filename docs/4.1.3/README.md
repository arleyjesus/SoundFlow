# SoundFlow 4.1.3 · Código 48

[Qué cambia](CAMBIOS.md) · [Validaciones](PRUEBAS.md) · [Pantallas](PANTALLAS.md) · [Avisos](AVISOS-4.1.3.txt) · [Base 4.1.2](../4.1.2/PRUEBAS.md)

## Catálogo y fechas

La consulta de Room lee por índice de alta, referencia heredada e identificador. El repositorio entrega una primera instantánea y deja la recuperación de datos secundarios en una tarea hija de E/S. La pantalla no espera a que se lean todas las carpetas. Los filtros, las claves alfabéticas y la agrupación por álbum se calculan fuera del hilo de la interfaz.

| Campo de Room 4 | Procedencia y uso |
|---|---|
| addedAtMs | Marca UTC de la primera transacción que incorpora una canción. Nunca se sobrescribe al reescanear. |
| modifiedAtMs | Última modificación válida entregada por el proveedor en el listado SAF. Los cambios posteriores se observan al reescanear. |
| legacyDateMs | Solo para conservar el orden relativo de filas previas. La caché de 4.1.2 podía representar dos cosas distintas. |

La [modificación de un documento SAF](https://developer.android.com/reference/android/provider/DocumentsContract.Document#COLUMN_LAST_MODIFIED) se expresa en milisegundos y puede ser nula. [MediaStore DATE_ADDED](https://developer.android.com/reference/android/provider/MediaStore.MediaColumns#DATE_ADDED) describe la entrada al índice del sistema. Ninguna de ellas acredita la creación original, la descarga ni el alta en esta aplicación. Los valores nulos, no positivos o futuros del proveedor no reemplazan un dato válido. Las comparaciones usan tiempo Unix sin conversión a fecha local.

La [migración](../../app/src/main/java/com/example/comarleyaetheraudio/data/local/MusicDatabase.kt) comprueba la identidad de la versión de partida y agrega tres columnas opcionales y dos índices. No reconstruye tablas ni renumera canciones. La operación de carpeta contrasta el identificador opaco del documento dentro de la transacción. Si otra carpeta ya lo gestiona, se rechaza la operación. La recuperación histórica solo completa huecos y no incorpora archivos por su cuenta. Si un proveedor carece de acceso durante la recuperación, se puede actualizar la carpeta desde Perfil.

## Reproducción y distribución

Una ráfaga de saltos calcula los destinos en la línea temporal de Media3 y limita la espera por lote a 360 ms antes de enviar una orden. La lectura de carátulas espera 220 ms de estabilidad y conserva tres imágenes comprimidas como máximo. El trabajo de letras se cancela por cambio de canción y empieza tras 160 ms de estabilidad. Los límites programados no garantizan esa latencia en el dispositivo.

La firma se realiza con el asistente local, fuera del repositorio. Se conserva el identificador de paquete, la restricción del servicio y el núcleo Rust obligatorio con cuatro ABI. [Compilación y distribución](../4.1.2/README.md#compilación-y-distribución).

## Pantallas adaptables

La actividad recibe los cambios de orientación y tamaño en la composición existente. El estado de navegación, el controlador de Media3 y la consulta de letras viven fuera de la elección de distribución. El [reproductor](../../app/src/main/java/com/example/comarleyaetheraudio/presentation/player/FullPlayerSheet.kt) comparte transporte, barra de progreso, temporizador, marcador de favorito y texto sincronizado entre las dos orientaciones.

[AdaptiveSections y LibraryGrid](../../app/src/main/java/com/example/comarleyaetheraudio/presentation/components/AdaptiveLayout.kt) usan el espacio de ventana en dp. A partir de 560 dp de ancho y con mayor ancho que alto, la cuadrícula asigna al menos 280 dp a cada columna antes del ajuste de fuente. Los paneles independientes requieren 600 dp o más según la escala. El contenido se mueve con su estado local. Se conserva una sola columna cuando el ancho resulta insuficiente.

La prueba de reproducción solicita el primer inicio con una actividad en primer plano. Android 15 exige una actividad superior o servicio en primer plano para obtener el [foco de audio](https://developer.android.com/media/optimize/audio-focus) al apuntar a API 35. El escenario mantiene la espera original y comprueba 122 órdenes, el destino, la cola, la pausa y la ausencia de errores.
