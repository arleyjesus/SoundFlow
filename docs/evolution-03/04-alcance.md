# Music Experience · capacidades y límites

## Recorrido funcional

|Lugar|Cambio observable|Cómo comprobarlo|
|---|---|---|
|Inicio|Biblioteca, accesos a favoritos y playlists, música con fecha conocida, mosaicos y artistas antes de Smart DJ|Comparar una biblioteca vacía con una que tenga canciones. Si no hay fechas se rotula Tu música. Un marcador de sesión aparece solo tras guardarlo.|
|Biblioteca|Vista compacta, equilibrada o visual y filtros combinables|Filtrar por género, año, cinco minutos o más y archivo de al menos 48 kHz. El contador distingue la selección y la cola sigue la lista visible. La frecuencia no permite deducir calidad de la grabación.|
|Playlists|Mosaico de portadas y selector con carátula, título, artista, duración y casilla|Buscar por artista o álbum, marcar todas las visibles, modificar la consulta y confirmar. Se conserva la selección oculta. Cancelar deja la lista intacta. El modo A–Z ordena solo la vista.|
|Reproductor|Cuatro presentaciones sobre el mismo estado|Cambiar estilo desde Perfil sin parar la sesión. Los controles son los mismos. Studio identifica el archivo, permite ir al ecualizador y evita predecir la pista siguiente si el orden no es fiable.|
|Cola|Añadir, mover, reproducir después, retirar y deshacer|Usar el menú de una pista. No se permite eliminar la pista en curso. El cambio opera sobre Media3, valida la cola de origen y conserva la intención de reproducción. El deshacer está limitado al último cambio dentro del panel.|
|Sesión|Un marcador explícito en almacenamiento local|Guardar desde la cola, cerrar el proceso, abrir y recuperar desde Inicio. Confirmar canción, posición, orden y reproducción detenida. Eliminar con Olvidar. No se crean sesiones por defecto.|
|Letras|Texto local SAF, tamaño, lectura ampliada y salto por tiempo|Abrir Letras y tocar una línea con marca temporal. Comprobar el reloj. Las letras sin marca temporal no envían una orden seek. Al faltar texto se informa del estado y se permite reintentar.|
|Búsqueda|Resultados exactos primero, aproximación opcional y cancelación|Escribir y borrar mientras se cambia el catálogo. El texto literal funciona aunque se esté elaborando el índice. En distribución se ofrecen Literal y Aproximada. La etiqueta JNI queda reservada al piloto.|
|Smart DJ|Punto de partida, favoritas, exploración, diversidad de artistas, exclusiones locales a la vista y previsualización|Excluir temas y volver a incluirlos. El inicio de sesión reemplaza la cola solo tras una orden de reproducción. Los motivos se basan en pertenencia a favoritos y punto de partida.|
|Biblioteca inteligente|Conteos locales voluntarios y grupos de posibles duplicados|Desactivar historial o borrarlo. Los parecidos por URI, título, artista y duración requieren evaluación humana. No se elimina un archivo.|
|Audio Lab|Menos altura de cabecera y curva estimada de ajustes para las bandas disponibles|Reproducir una pista, habilitar efectos, mover una banda y comparar con la desactivación. El motor debe confirmar el nuevo estado. La restauración vuelve al punto neutro. No se simula una medición.|
|Inspector|Espectro real del principio de un archivo con Rust|Pulsar Analizar fragmento. No afecta a la ruta de salida, funciona con el reproductor pausado y separa metadatos del archivo de la salida sin medir.|

## Índice

SearchTerms conserva campos normalizados y tokens con un límite de 60.000 valores durante la vida de la pantalla. No retiene campos de más de 512 caracteres en la caché entre reconstrucciones. Se normaliza NFD y se eliminan marcas para la búsqueda aproximada. Los campos iguales se comparten dentro del índice. Una revisión vuelve a enlazar filas y diccionario a partir de términos reutilizables. Se comprueba cancelación por grupos de 64 filas y 512 términos. Solo se presenta una instantánea que corresponda a consulta, fuente, filtro y modo.

Hay reutilización de campos, pero todavía se reconstruye la estructura de cada revisión. La primera aparición de una coincidencia literal puede preceder a la finalización del índice. El tiempo de entrada hasta un resultado en Compose incluye planificación del test y renderizado. La primera consulta JNI comparte el índice aproximado ya creado. Comparar esa primera consulta con la construcción inicial de Kotlin confundiría costes distintos. Las mediciones de 02 sobre un teléfono se mantienen como antecedente histórico, no como evidencia de 03.

## Decisiones aplazadas y siguiente encargo

|Entrega propuesta|Beneficio y dependencias|Riesgo y criterio para avanzar|
|---|---|---|
|4.1 candidata siguiente · instalación y accesibilidad|Validar una actualización real con el certificado histórico, TalkBack, horizontal, Bluetooth, desconexión de auriculares y foco. Usar dos dispositivos ARM, uno con páginas de 16 KiB|Alta. Bloquea publicación hasta comprobar catálogo, actualización, carga nativa y ausencia de bloqueos en sesiones largas. Medir energía y frames mediante Perfetto sin compilaciones simultáneas.|
|4.1.x · orden de playlists y carátulas|Posiciones explícitas por relación y selección de imagen con permiso persistido. Diseñar esquema Room 3 y nueva versión del respaldo|Alta. Esquema actual sin columna de orden. Construir primero fixtures 1→2→3, 2→3 y SFCB 1→2, verificar colisiones, orden, restablecimiento y fallo a mitad de transacción. Evitar dos fuentes de verdad.|
|4.1.x · biblioteca grande|Índice incremental por ID, actualización parcial, carga progresiva y cálculo de orden fuera del hilo principal para catálogos grandes|Media. Comparar 1.000, 10.000 y 50.000, mutaciones del 1 %, memoria y tiempo hasta pantalla estable. Mantener la ruta literal.|
|4.2 · Replay y sesiones|Varias colas, reglas persistentes, límites de repetición por historial voluntario y perfiles de audio por ruta|Alta. Consentimiento, caducidad, conflictos de identidad y pruebas de reconexión. Reutilizar Media3 y migrar el marcador con lectura retrocompatible.|
|4.2 · biblioteca portable|Asistente de correspondencia de carpetas y biblioteca temporal verificable|Alta. Dos dispositivos reales, permisos SAF distintos, homónimos y recuperación ante fallo de almacenamiento.|
|5.0 · inteligencia de señal|PCM en vivo, formas de onda, sonoridad de álbum, huellas y EQ paramétrico bajo módulos independientes|Alta. Evaluar RustFFT, EBU R128 y alternativas de metadatos sin sustituir Media3. Exigir pruebas de distorsión, consumo y latencia. Conservar bypass.|

La matriz original de 62 capacidades y sus dependencias permanece en [el backlog de base](../evolution-02/06-backlog.md). Las prioridades anteriores superan los plazos provisionales de aquella referencia. La selección de vistas se conserva durante recreación, sin convertir cada filtro en un ajuste permanente. Se aplazan perfiles de EQ y portadas dibujadas por el usuario hasta comprobar rutas y permisos. No hay controles ficticios para estas propuestas.
