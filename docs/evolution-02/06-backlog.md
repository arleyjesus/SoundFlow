# 06 · Las 62 decisiones de producto

Lectura de izquierda a derecha. La situación separa el incremento de la referencia [4.0.2 y sus fuentes](../evolution-01/03-comparativa.md). C indica lectura de código, D observación, P parcial, Ø sin flujo identificado y ? pendiente de medición. La versión es la ventana recomendada para la siguiente comprobación o mejora. P0–P3 expresa la prioridad de partida y B, M o A la complejidad. El trabajo de 5.0 con riesgo prioritario requiere diseño previo en 4.1. Los módulos comparten dependencias y pruebas detalladas en el [plan](07-plan.md).

|ID|Capacidad|Área|Situación SF02 o base retenida|Próximo criterio de aceptación|Meta|P|Coste|
|---|---|---|---|---|---|---|---|
|01|Archivo local|Biblioteca|MP3 local de prueba|Arranque con red cortada y permisos vigentes|4.1|0|B|
|02|Segundo plano|Biblioteca|MediaSession avanzó en segundo plano|Matar proceso, reconectar y probar interrupción de llamada|4.1|0|A|
|03|Seleccionar carpeta|Biblioteca|Árbol Music y seis documentos|Revocar y restaurar desde proveedor externo|4.1|0|M|
|04|Reproducir carpeta|Biblioteca|C · detalle de carpeta|Mostrar qué cola se sustituye · Comprobar 3 temas frente a biblioteca de 6|4.1|1|B|
|05|Retirar carpeta|Biblioteca|Transacción probada en Room|Confirmar relaciones visibles y cero huérfanos al cancelar|4.1|0|M|
|06|Reimportar|Biblioteca|Pruebas de solapamiento e ID|Repetir escaneo y comparar identidad, fechas y relaciones|4.1|0|A|
|07|Escaneo automático|Biblioteca|Sin barrido automático habilitado|Conciliar MediaStore y SAF con accesos solapados|5.0|2|A|
|08|Título y artista|Metadatos|Etiqueta local preservada|Avisar que la edición no escribe el MP3|4.1|1|M|
|09|Portada incrustada|Metadatos|D · MP3|Prioridad, reemplazo local y procedencia · Portada dañada no bloquea lista|4.1|1|M|
|10|Imagen de artista|Metadatos|P · red opcional|Opt-in y alternativa local · Red denegada conserva iniciales|4.1|1|M|
|11|Género|Metadatos|P · campo y DJ|Filtro combinable · Combinar 2 géneros y quitar filtro|4.1|1|M|
|12|Año|Metadatos|P · almacenado|Acotar rangos y desconocidos · Año vacío y límites inclusivos|4.1|1|B|
|13|Compositor|Metadatos|Ø|Evaluar demanda antes de migrar · Tags ausentes y varios autores|5.0|3|M|
|14|Artista de álbum|Metadatos|Ø|Agrupar compilaciones · Compilación con 3 invitados|5.0|2|M|
|15|Explorar álbum|Metadatos|Pestaña de álbum por artista y título|Ordenar por disco y pista. Probar compilación y homónimos|4.1|1|M|
|16|Artistas|Metadatos|D · pestaña|Alias y separación de colaboraciones · Colaboración y alias con tilde|4.1|2|M|
|17|Favoritos|Colecciones|Filtro, contador, vacío y cola|Quitar el último favorito y volver a Inicio con cero|4.1|0|B|
|18|Playlists locales|Colecciones|Playlist y relaciones preservadas|Deshacer y comprobar orden al reabrir|4.1|0|A|
|19|Añadir a varias listas|Colecciones|P · lote inverso|Selector múltiple con resumen · Dos listas con un ID existente|5.0|2|M|
|20|Intercambiar listas|Colecciones|Copia aditiva SFC local|Separar intercambio M3U8 del archivo privado|5.0|1|A|
|21|Playlists por reglas|Colecciones|Ø|Carpetas y metadatos locales · Regla vacía, cíclica o sin acceso|5.0|2|M|
|22|Posición en cola|Sesiones|Cola visible y salto de pista|Mostrar orden efectivo en aleatorio y tras reconexión|4.1|1|M|
|23|Varias colas|Sesiones|Ø|Dos sesiones nombradas primero · Dos sesiones independientes|5.0|2|A|
|24|Continuar sesión|Sesiones|Sin persistencia nueva de sesión|Restaurar bajo demanda y excluir referencias ausentes|5.0|1|A|
|25|Marcadores|Sesiones|Ø|Marcar un pasaje y volver · Marcador al final y cambio de archivo|5.0|2|M|
|26|Repetición|Sesiones|C · modos|Expresar estado con texto · Ciclar tres estados con lector|4.1|1|B|
|27|Aleatorio|Sesiones|C · ExoPlayer|Evitar rachas con semilla local · Repetir semilla y evitar duplicados|5.0|2|M|
|28|Recomendación|Smart DJ|D · previsualización DJ|Explicar elección y excluir pista · Excluir canción hasta nueva sesión|5.0|1|M|
|29|Preescucha|Smart DJ|P · lista previa sin extractos|Vista antes de reemplazar la cola · Cancelar conserva cola|5.0|2|M|
|30|Búsqueda por texto|Búsqueda|Literal, aproximada Kotlin y JNI|Medir UI ARM fría y cálida sin instrumentación de escritorio|4.1|1|A|
|31|Filtrar por duración|Búsqueda|Ø|Excluir clips cortos sin borrar · Límites 0 y duración desconocida|5.0|2|B|
|32|Filtrar por calidad|Búsqueda|Ø|Usar datos confirmados del archivo · Exigir frecuencia conocida|5.0|2|M|
|33|Coincidencias|Búsqueda|Heurística local existente|Contrastar copia transcodificada y evitar borrado automático|5.0|1|M|
|34|Descanso por minutos|Sesiones|C · temporizador|Añadir fin de N pistas · Fin de pista y cancelar en pausa|5.0|2|B|
|35|Continuidad sin pausas|Sesiones|? · depende de archivo y ruta|Medir unión con señal sintética · Medir silencio en muestras|5.0|1|A|
|36|Fundido entre pistas|Sesiones|Setter sin mezcla real|Exigir señal de dos entradas antes de exponer control|5.0|2|A|
|37|Normalización|Audio Lab|Ø|Proteger margen y desactivar por defecto · Pico intersample y bypass|5.0|2|A|
|38|ReplayGain|Audio Lab|Ø|Pista o álbum, ganancia y límite de pico · Tags ausentes y ganancia extrema|5.0|2|A|
|39|Ecualizador|Audio Lab|D · panel disponible, sonido sin validar|Mostrar bandas reales y estado no soportado · Proveedor sin efecto no anuncia activo|4.1|1|M|
|40|Ecualización paramétrica|Audio Lab|Ø|Solo si hay presupuesto térmico · Barrido sintético y batería|5.0|3|A|
|41|Configuración por salida|Perfiles|Ø|Perfil elegido por el usuario y vuelta a neutro · Desconectar auriculares no aplica perfil al altavoz|5.0|2|A|
|42|Ruta USB dedicada|Perfiles|Ø|Laboratorio con matriz de DAC · Dos DAC y cambio de ruta|5.0|3|A|
|43|Formatos|Inspector|P · dependen de Android|Matriz contenedor, códec y dispositivo · Códec ausente e información incompleta|4.1|1|A|
|44|Información técnica|Inspector|Datos en Studio e inspector|Contrastar formato indicado frente a salida medida|4.1|1|M|
|45|Bit-perfect|Inspector|? · sin prueba de ruta|No prometer sin señal de referencia · Captura digital y comparación|5.0|3|A|
|46|Visualización|Visualizador|Onda decorativa y FFT fuera de la app|Graficar PCM y verificar silencio sin muestras inventadas|5.0|2|A|
|47|Letras sincronizadas|Letras|LRC con fracción y offset|Probar pausa, búsqueda y marcas repetidas en 3 duraciones|4.1|1|M|
|48|Letras locales externas|Letras|Hermano LRC en árbol SAF|Proveedor con ID opaco y nombres repetidos en dos carpetas|4.1|0|M|
|49|Letras en etiquetas|Letras|USLT y SYLT de prueba|Verificar FLAC y M4A en proveedor real|4.1|1|A|
|50|Codificación de etiquetas|Letras|Ø · sin selector|Recuperar texto mal decodificado · Caracteres de sustitución sin perder original|5.0|2|M|
|51|Historial privado|Replay|C · conteo opcional|Resumen local exportable y borrable · Desactivar y verificar borrado voluntario|5.0|1|M|
|52|Inicio reciente|Replay|D · fechas de archivos|Distinguir añadido de escuchado · Dos fechas distintas|4.1|1|B|
|53|Tema OLED|Prisma|OLED separado de estilo|Confirmar ausencia de brillo en OLED físico|4.1|1|B|
|54|Aspecto de reproductor|Prisma|Flow, Hi-Fi, Studio y Original|Cambiar estilo con música y comprobar cola y progreso|4.1|2|M|
|55|Color de portada|Prisma|Color de acción contrastado|Revisar portadas blancas, negras y saturadas en OLED|4.1|1|M|
|56|Widgets|Integraciones|Ø|Widget con controles grandes · Bloqueo de pantalla y permisos|5.0|2|M|
|57|Android Auto|Integraciones|? · MediaSession sin catálogo específico|Validar acceso seguro a biblioteca · Distracción y controles del vehículo|5.0|3|A|
|58|Accesibilidad|Prisma|Etiquetas y reflujo al 200 %|TalkBack físico en horizontal y anchura de 320 dp|4.1|0|M|
|59|Movimiento reducido|Prisma|Preferencia respetada en transiciones principales|Comprobar gestos y animaciones con escala 0|4.1|1|M|
|60|Privacidad offline|Privacidad|D · reproduce sin conexión|Modo local estricto, red por servicio · Comprobar cero solicitudes en red controlada|4.1|0|M|
|61|Rendimiento|Búsqueda|Métricas ARM y Compose separadas|Medir coste frío y p95 físico con actualización del índice|4.1|0|A|
|62|Exportación completa|Respaldo|Copia de colecciones v1|Restaurar en catálogo nuevo con permisos revalidados y cifrado|5.0|0|A|
