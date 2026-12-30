# 01 · Prisma Design System 2.0

[Abrir la comparación navegable](prototipos/index.html) · [Ver el Inicio claro real](capturas/23-inicio-claro.png) · [Ver el Inicio oscuro real](capturas/01-inicio.png)

## Comparación directa del APK

[Abrir las doce capturas nativas](estilos/index.html) con la misma pista sintética Umbral en pausa. El selector alterna luz y OLED. Las capturas conservan la barra del sistema y el tamaño original del emulador de 900 × 1950. El estilo Original comparte el transporte nuevo, las mejoras de accesibilidad, la cola y el resto de las correcciones. No es una instalación de la versión 4.0.2.

|Estilo implementado|Claro|Oscuro|OLED|Diferencia en el reproductor real|
|---|---|---|---|---|
|Flow|[Ver](estilos/flow-claro.png)|[Ver](estilos/flow-oscuro.png)|[Ver](estilos/flow-oled.png)|La portada rectangular ocupa más ancho y la onda aparece debajo de las acciones.|
|Hi-Fi|[Ver](estilos/hifi-claro.png)|[Ver](estilos/hifi-oscuro.png)|[Ver](estilos/hifi-oled.png)|Recorte circular y transporte sin onda.|
|Studio|[Ver](estilos/studio-claro.png)|[Ver](estilos/studio-oscuro.png)|[Ver](estilos/studio-oled.png)|Portada compacta y datos del MP3 de prueba.|
|Original|[Ver](estilos/original-claro.png)|[Ver](estilos/original-oscuro.png)|[Ver](estilos/original-oled.png)|Fondo de álbum clásico sin facetas y título Ahora suena.|

Los prototipos muestran, entre otras posibilidades, una jerarquía de Inicio distinta por estilo, un adelanto de la pista siguiente en Studio y cambios de densidad en toda la biblioteca. Estas composiciones siguen abiertas a revisión. En Android comparten las pantallas de navegación, el control principal, el reproductor y los datos. Las diferencias probadas se concentran en el plano de luz y la composición del reproductor expandido. Los controles de la comparación nativa cambian capturas, sin simular reproducción.

## Dirección propuesta

El fondo de referencia concentra la luz en el borde derecho, con un plano lechoso a la izquierda y reflejos cian, violeta y ámbar en el vidrio. En SoundFlow el triángulo entra por la esquina superior, se refracta hacia la izquierda y deja pasar la carátula. Se mantiene la S del lanzador y la lavanda de la identidad previa. El símbolo de cabecera combina una onda y dos arcos. El logo de la tienda, el calzado y los productos quedaron fuera del diseño.

Elegir Flow como base de revisión. Conservar el disco de Hi-Fi para escucha tranquila y la ficha de Studio para consultar frecuencia y formato. La recomendación sigue abierta a la revisión del propietario.

|Iteración|Composición y navegación|Qué observar en Android|
|---|---|---|
|01 · Flow inmersivo|Carátula casi a todo el ancho, esquinas diagonales, iluminación por portada, onda de actividad y acción principal asimétrica.|La portada atrae primero la vista y el contraste de avance se corrige cuando el arte es oscuro. [Captura](capturas/05-flow.png).|
|02 · Hi-Fi esencial|Disco circular, aire alrededor del título, foco en transporte y sin onda decorativa. El fondo del tema respira detrás del disco.|Comparar lectura y espacio de controles. [Captura](capturas/26-hifi.png).|
|03 · Studio de detalle|Arte más pequeño y rectangular, valores reales disponibles, acceso al inspector y cola. En el prototipo se adelanta la ficha y la siguiente pista.|No confundir datos de archivo con DAC o salida. [Captura](capturas/27-studio.png).|

La comparación HTML cubre 15 destinos por concepto con el mismo selector. Incluye Inicio, Biblioteca, Reproductor, Minirreproductor, Letras, Cola, Álbumes, Artistas, Playlists, Buscar, Ecualizador, Inspector, Personalización, vacío y error de permiso. En móvil usar las tres pestañas. En escritorio se pueden comparar los tres a la vez. Probar siguiente, corazón, cola, búsqueda, marcas de tiempo, ecualizador y paletas. Las portadas son ilustraciones originales del laboratorio anterior. El prototipo simula el tiempo y los controles solo en memoria. Advierte que no emite audio. No instala una WebView.

El laboratorio Android está integrado en Perfil → Apariencia. Guarda estilo y OLED con DataStore. Cambiar de presentación conserva Media3, temporizador, modo de repetición y lista de origen. Las otras pantallas comparten componentes. Las diferencias de disposición del prototipo más allá del reproductor son propuestas, no tres versiones separadas del APK. Original permite retirar las facetas y recuperar la composición previa del reproductor. Los nuevos iconos y correcciones de accesibilidad son comunes.

## Tokens y comportamiento

|Elemento|Regla implementada|
|---|---|
|Luz|Claro de #EDF5FF a #AECCE5, oscuro de #070E1D a #193E5B. Dispersión cian #55E5FF, violeta #9C7AFF y ámbar #FFB465. El lienzo almacena pinceles y geometría por tamaño.|
|Contraste|Color adaptativo acotado hasta relación 4,5 con el fondo base y selección de blanco o negro para el icono. Pruebas contra seis colores extremos, cuatro paletas y los dos modos. Los fondos compuestos aún requieren inspección por píxel y pruebas humanas.|
|Jerarquía|Tipografía de Material con jerarquías existentes, encabezado con marca y nombre de pista en 22 sp. Filas con imagen, título, texto secundario y estado activo. Respeta escala del sistema.|
|Ritmo y controles|Márgenes de 12–22 dp en reproductor, transporte principal de 72 dp o 58 dp con poco ancho. Botones vecinos de 48 dp. El botón principal usa radios alternos 26 y 14 dp.|
|Iconos|PrismIcons dibuja Inicio, Biblioteca, Buscar, Perfil, marca, reproducir, pausa, anterior, siguiente y cola en una cuadrícula de 24 unidades. El resto conserva Material para mantener convenciones.|
|Materiales|Facetas en Canvas, reflejo bajo el prisma, desenfoque de arte compatible y paneles casi opacos. Los filtros y detalle de playlist disponen de su propia superficie para evitar superposición. La imagen elegida tiene prioridad en el fondo general.|
|Movimiento|Crossfade de iconos y desplazamiento de letras según ajustes de animación. La onda de Flow expresa reproducción. No representa amplitud ni espectro. El plano de cristal es estático para evitar repintados continuos de pantalla completa.|
|Accesibilidad|Barra con destinos seleccionables y rol de pestaña. En poco ancho, desplazamiento horizontal en vez de quebrar etiquetas. Resumen y orden de Biblioteca fluyen a dos filas. Controles de avance con descripción y tiempo, iconos decorativos sin locución repetida. [Semántica de Compose](https://developer.android.com/develop/ui/compose/accessibility/semantics).|

## Cómo revisar

Alternar los tres estilos con una canción sonando, cambiar paleta y pasar a oscuro. Activar OLED y observar el fondo negro. Quitar OLED y probar fondo personalizado. Desactivar transparencias para superficies opacas. Bajar a una anchura de 320 dp y repetir al 200 % en vertical. Girar para verificar que el sistema no tape la acción siguiente. Para la prueba humana con TalkBack, recorrer las pestañas, abrir Favoritos, escuchar el estado seleccionado, buscar, avanzar, leer la letra y volver sin perder el foco.

La [evidencia web](evidencia/prototypes.json) contiene 90 combinaciones de viewport, tema y destino. Cada vista contiene tres conceptos, con uno visible a la vez en móvil. Se comprobaron imágenes, desbordamiento, navegación de las tres columnas y acciones de cambio, cola, búsqueda y letras. La revisión visual automática no mide preferencia humana.
