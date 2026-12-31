# 02 · La experiencia en el teléfono

Se recorrió el APK generado desde d3b7577 en Android 37 x86_64, 900 × 1950 px, 380 dpi y páginas de 16 KiB. Los PNG son capturas ADB completas. Se usaron seis MP3 de tonos sinusoidales sintéticos con metadatos e ilustraciones originales. El emulador permaneció sin sonido físico. Se deshabilitaron las animaciones de sistema para el recorrido estable. La duración de los efectos, los temas claros nativos en todas las vistas y la usabilidad con lector real requieren otra pasada.

**Situación crítica.** Los favoritos están guardados y el acceso directo está roto. En Inicio, desplazar hasta Colecciones, leer «Favoritos · 2 temas» y pulsar. Se abre Canciones con las seis filas. Repetido dos veces. [Antes](capturas/20-inicio.png) y [después](capturas/21-favoritos.png). AppNavigation.kt:88–90 navega a Library sin filtro. HomeScreen mantiene showFavoritesSheet sin conectarlo al toque. Abrir la colección por IDs observados, conservar orden y mostrar estado vacío al quitar el último. No tocar los datos para reparar la navegación.

## Recorrido por superficie

La columna central distingue capturas y evidencia de fuente. Los cambios son propuestas para validar con el propietario.

|Superficie|Estado verificable|Ajuste y prueba de aceptación|
|---|---|---|
|[Aviso](capturas/00-aviso.png)|Aparece una vez tras actualizar. Varias líneas con emoji y una acción genérica.|«Continuar», novedades secundarias y enlace al detalle. Reabrir sin interrumpir.|
|[Inicio](capturas/01-inicio.png)|Buen reconocimiento del violeta y las portadas. El bloque de DJ precede a la música y favoritos queda bajo el pliegue.|Dar el primer espacio a continuar, favoritos y última carpeta. Un toque por tarea.|
|[Biblioteca](capturas/02-biblioteca.png)|Tres pestañas, total y orden. No hay una pestaña Álbumes. Superficies oscuras separan cada canción.|Ofrecer filtros persistentes y evitar que el acceso por álbum dependa de conocer el nombre.|
|Canciones|Título, artista y menú, sin dato de calidad confirmado. Elipsis en texto largo y pista actual violeta con barras.|Mantener título como lectura principal, separar cola de lista y pronunciar estado activo.|
|[Álbumes](capturas/11-albumes.png)|Buscar Cordillera en Álbumes devuelve el grupo con dos temas. Reutiliza panel de artista.|Detalle por álbum y artista de álbum, respetando pista y disco. Probar álbumes homónimos.|
|[Artistas](capturas/08-artistas.png)|Se ven cuatro, incluso sin Internet, con miniatura o inicial.|Resolver varias identidades sin enviar nombres a red hasta elección.|
|[Carpetas](capturas/16-carpetas.png)|Panel desde Perfil. Conteo correcto y acciones próximas de actualizar y retirar. [Alta en 4.0.1](capturas/401ok.png).|Dar acceso desde Biblioteca y distinguir perder permiso de retirar. Confirmación con número de listas afectadas.|
|[Playlists](capturas/09-playlists.png)|Mosaico y tres canciones tras la actualización. Creación, cambio de nombre y altas en DAO. Orden manual no modelado.|Separar añadir de sustituir. Fijar posición antes de permitir reordenar.|
|[Favoritos](capturas/20-inicio.png)|Persistencia demostrada con dos IDs. Entrada a vista incorrecta.|Resolver P0 con prueba E2E de colección, contador y retorno.|
|[Buscar](capturas/10-buscar.png)|Categorías visibles, vacío inicial informativo. contains ignora mayúsculas pero no ofrece tolerancia ortográfica.|Conservar coincidencias literales. Describir resultados aproximados, tildes y duplicados.|
|[Mini](capturas/03-mini.png)|Carátula, pausa, siguiente y progreso. Anterior depende más del gesto. El pie ocupa el ancho entre navegación y última fila.|Garantizar acciones semánticas prev/sig, evitar que el toque anidado expanda y reservar insets.|
|[Reproductor](capturas/04-reproductor.png)|Arte grande y controles en la mitad baja. Barra de estado oscura sobre azul oscuro. Iconos secundarios separados por mucho espacio.|Ajustar iconos del sistema a luminancia, enseñar qué es archivo y agrupar utilidades.|
|Cola|AudioPlayerHandler prepara y reutiliza MediaItems. [Menú actual](capturas/05-menu.png) ofrece información o edición. No se encontró editor autónomo de cola.|Abrir siguientes a un toque. Deshacer reemplazo y recuperar sesión mediante IDs sin guardar permisos nuevos.|
|[Letras](capturas/07-letras.png)|Sin coincidencias en el tono de prueba. Por código, FolderScanner guarda content:// en path y LrcParser lo descarta al entrar. LRCLIB es opcional.|Leer hermano SAF autorizado y luego etiqueta por descriptor. Separar sin letra, sin acceso, red deshabilitada y error. Probar LRC propio.|
|[Ecualizador](capturas/13-ecualizador.png)|Panel DSP desactivado, bandas detectadas y valores en dB. No se ensayó calidad audible.|Estado de soporte por ruta, restablecer y comparar A/B. No prometer mismo número de bandas por equipo.|
|Visualizador|La [onda](capturas/04-reproductor.png) usa fase animada mientras hay reproducción y ciclo RESUMED. Sin muestras PCM ni espectro.|Describirla como adorno. Versión estática al reducir movimiento, forma medida solo con consentimiento y presupuesto.|
|[Inspector](capturas/06-inspector.png)|Identificó audio/mpeg, 44.100 Hz, mono y 80 kbps. Salida sin medir. Texto técnico largo, honesto.|Resumen Archivo / Salida. Desplegar método y límites. No reactivar HiResBadge desde isHiRes histórico, forzado a false.|
|[Perfil](capturas/12-perfil.png)|Herramientas y preferencias reunidas. Las carpetas requieren descubrir esta ruta. Se lee «1 carpetas».|Corregir plural, añadir entrada contextual y mostrar dispositivos solo cuando aporten información.|
|[Ajustes](capturas/22-ajustes.png)|Artistas y letras inicialmente activos. Apariencia y EQ repetidos respecto a Perfil.|Modo local visible y explicación previa del dato enviado. Revisar revocación y consentimiento por función.|
|[Apariencia](capturas/14-apariencia.png)|Cuatro paletas, fondo propio y opciones de sistema. Fondo ajeno puede afectar lectura.|Vista previa con instantánea reversible y texto grande. Forzar contraste sobre fondos propios.|
|[Diálogos y menús](capturas/05-menu.png)|Menú compacto. Ícono de opciones adquiere nombre por pista. Mezcla de textos en español e inglés.|Mantener nombre contextual y foco al cerrar. Localizar con recursos y pluralización.|
|[Fuente al 200 %](capturas/24-fuente.png)|Canciones y Biblioteca se quiebran en fragmentos. Mini con menos ancho de lectura. Reproducible con font_scale 2.0.|Pestañas desplazables o etiquetas abreviadas con semántica completa. Validar 320 dp, rotación y TalkBack.|
|[Smart DJ](capturas/19-dj.png)|Tres estilos y seis sugerencias, escucha privada apagada. Chips recortados lateralmente. Sugerencias deterministas por género, favoritos y turnos de artista.|Indicar reglas y posibilidad de desplazar. Ofrecer deshacer antes de reemplazar la cola. Sin atribuir análisis de audio.|
|Duplicados|SmartLibrary agrupa fuente exacta y grupos con título, artista y duración dentro de dos segundos desde el primero. Exige más de una fuente para la similitud.|Explicar criterio por grupo y descartar sugerencias. Sin borrado automático.|
|Transiciones y temporizador|setCrossfadeDuration guarda una variable sin lectura para mezcla. fadeOutAndPause reduce volumen al parar. El temporizador puede esperar la pista.|Ocultar controles sin efecto real y medir fin de pista. Ni el temporizador ni gapless acreditan mezcla.|
|Actualizaciones|Cambio 42 → 43 con instalador ADB. Aviso identificado. Sin ensayo end-to-end de descarga e instalador interactivo.|Mantener un APK universal y probar rechazo de firma distinta y de versión inferior en emulador desechable.|

## Ergonomía y comprobación visual

El diseño existente expresa la identidad por la S y la lavanda, pero la jerarquía de los bloques de Inicio compite con la colección. Perfil concentra tareas de descubrimiento. Las portadas e iniciales ayudan a orientarse sin conectividad. Los objetivos de MASTER son 48 dp, texto 4,5:1 e iconos 3:1. El paso de pruebas de tokens no acredita todas las combinaciones con portada. Como reproducción independiente, blanco sobre el naranja comercial #F97316 da aproximadamente 2,8:1 y sobre #10B981 da 2,5:1. Por eso se usan tonos más oscuros en variantes claras y texto oscuro sobre acentos luminosos. Probar contraste de controles del sistema y de foco en cada fondo.

[Comparador local](prototipos/index.html) · [Criterios de diseño](05-diseno.md) · [Resultados en dispositivo](07-calidad.md).
