# SoundFlow · Prisma Design System 3.0

## Identidad y uso

El signo de SoundFlow nace de dos pliegues opuestos que trazan una S. El superior recoge la luz menta y el inferior devuelve violeta. Las diagonales del encuentro reaparecen en las dos esquinas cortadas del botón de reproducción. Usar el [original vectorial](marca.svg) sobre la base azul noche o el signo monocromo en componentes. Para el nombre, escribir SoundFlow con ambas mayúsculas y sin espacio. El bloqueo de Inicio usa una marca de 34 dp, 8 dp de separación y nombre de 28 sp con peso extra fuerte. Reservar un margen de un cuarto del alto del signo. No estirar, inclinar ni encerrar en un tercer contorno.

Android 24 y 25 emplean mipmap-anydpi. Desde API 26 se separan primer plano y fondo de 108 unidades. Hay silueta monocroma para lanzadores compatibles. Los PNG anteriores fueron sustituidos por vectores. El recurso histórico de Play Store fuera de res no constituye material nuevo de publicación.

|Papel|Valor o regla|
|---|---|
|Tinta de marca|#0B162F · segunda cara #132747|
|Pliegues|#70F2E1 y #A79CFF, solo identidad|
|Prisma de fondo|Noche #070E1D a #193E5B. Día #EDF5FF a #AECCE5. Caída a un plano neutro|
|Borde óptico|Cian #55E5FF, violeta #9C7AFF y destello cálido #FFB465. Dibujados como gradientes en las aristas|
|Texto|Sans del sistema en interfaz. Serif en el título de Hi-Fi, monospace para magnitudes en Studio. Respetar la escala Android. Sin descargas tipográficas|
|Retícula|4 dp, separaciones habituales de 8, 12, 16 y 20 dp. Radios de 8, 12, 16 y 24 dp. Objetivos táctiles de 48 dp o mayores|
|Controles|Acción principal rellena, secundaria tonal o de contorno. Iconos con descripciones cuando ejecutan una acción. Estado seleccionado mediante forma, trazo y semántica|

## Material

El ajuste Transparencias del bloque Prisma reutiliza la preferencia persistente anterior. La elección del reproductor es independiente. La geometría de fondo se calcula con drawWithCache, sin capturar la pantalla. Las caras triangulares adquieren brillo en los vértices, un rayo atraviesa el campo y el reflejo pierde fuerza hacia abajo. La refracción es una interpretación gráfica. No hay simulación óptica de píxeles. El contenido sigue por encima del material. La paleta de la carátula se limita al reproductor y se puede desactivar.

- Nivel ambiente para fondos. La foto personal usa un velo protector. OLED oscuro oculta tanto la foto como el prisma y deja el fondo negro.
- Nivel navegación para la base del mini y las pestañas. Se separa del contenido con una superficie densa.
- Nivel contenido para accesos, sesión, selector y cola. El borde de luz mide de 0,6 a 1 dp y el centro conserva suficiente opacidad. Los controles de ajuste, los diálogos críticos, los menús y los listados densos mantienen fondo sólido del tema.
- Nivel lectura con velo adicional sobre la luz. Las líneas sincronizadas permiten tocar el instante. El tamaño admite pasos de 2 sp entre 14 y 32 y se aplica además la escala del sistema. Los textos sin tiempos carecen de acción de salto.

Se eligió una sola activación con intensidades por contexto. Un deslizador global alteraría también la separación de controles y texto. El brillo puede suprimirse sin cambiar la carátula, el estado del reproductor ni la selección de canciones.

## Iconos y componentes

Las implementaciones viven en ui/theme/PrismIcons.kt y SoundFlowIcons.kt. La retícula base es de 24 unidades con terminal redondeada, trazo nominal de 1,85 a 2 y compensación visual en los triángulos de transporte. Mantener espacio exterior al escalar el glyph. La forma de corazón rellena y la descripción distinguen el favorito activo. No añadir una acción sin controlador real.

|Familia|Activos y uso|
|---|---|
|Identidad y navegación|Mark, Home, Library, Search y Profile. Apertura, estantes, lente y oyente|
|Transporte|Play, Pause, Prev, Next, Rewind, Forward, Shuffle y Repeat. RepeatOne usa el indicador numérico estándar de Material|
|Biblioteca|Favorite, FavoriteSelected, Playlist, Album, Artist, Folder, Music y SmartDJ|
|Herramientas|Queue, Lyrics, Timer, Info, Mix, Settings, Edit, More y Back|
|Acciones de plataforma|Cerrar, añadir, ordenar, pantalla completa, paleta y opciones auxiliares conservan pictogramas Material reconocibles. Hay variantes heredadas en menús secundarios|

## Movimiento y composición

Los cuatro estilos comparten FullPlayerSheet, AudioPlayerHandler y una sola cola Media3. Flow recorta la portada en dos diagonales y alinea el título al inicio. Hi-Fi pone el álbum antes del disco y centra la tipografía. Studio combina portada y archivo, separa la próxima canción y abre Inspector y ecualizador. En aleatorio, repetición de pista o última pista, se omite una predicción que podría ser falsa. Original centra título y carátula de esquinas uniformes.

|Transición|Qué comunica|Movimiento reducido|
|---|---|---|
|Pista|Fundido de portada de 220 ms y adaptación de acento de 320 ms|Duración cero|
|Play y pausa|Cambio de símbolo sobre el mismo control|Cambio inmediato|
|Selección de playlist|Relleno tonal de 140 ms y casilla|Cambio inmediato|
|Mini|Desplazamiento horizontal amortiguado, anterior o siguiente tras 72 dp|Retorno instantáneo y acciones accesibles|
|Biblioteca y letras|Página seleccionada y seguimiento de la línea activa|Desplazamiento directo|
|Favoritos, Prisma y menús|Cambio de estado sin animación decorativa adicional|Controles de plataforma conservan su propio ciclo|
|Expansión y cierre|ModalBottomSheet de Material comunica cambio de contexto|La duración de transiciones internas del sistema puede depender de la escala Android|

Auditar en un dispositivo físico con TalkBack y escalas del sistema activas y a cero. Las capturas estáticas no certifican fluidez. Un usuario puede escoger estilo, transparencia, OLED, tema del sistema, paleta, color adaptativo y movimiento. Conservar la preferencia al ocultar temporalmente un efecto.
