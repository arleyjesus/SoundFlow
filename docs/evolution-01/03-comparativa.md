# 03 · Comparativa de producto

Revisión documental al 30 de diciembre de 2026 UTC. Solo SoundFlow se ejecutó. Las fichas describen capacidades anunciadas por los autores, sin demostrar paridad, disponibilidad en todas las ediciones ni superioridad sonora. No se asignan tiempos, consumos ni puntuaciones de accesibilidad a terceros sin un mismo ensayo. La calidad visual se juzga por organización de controles y posibilidades documentadas, con incertidumbre de ergonomía. No se copiaron pantallas.

|Ref.|Producto y fuente primaria|Qué merece trasladarse y qué limitar|
|---|---|---|
|P|[Poweramp](https://play.google.com/store/apps/details?id=com.maxmpz.audioplayer)|Controles de salida, DSP y visualización ofrecen profundidad. Separar el ajuste avanzado del gesto de reproducir.|
|M|[Musicolet](https://krosbits.in/musicolet/)|Varias colas y edición por lotes sin permiso de Internet. SoundFlow sí lo solicita. Ofrecer transparencia desde el inicio.|
|A|[AIMP Android](https://aimp.ru/?do=features&os=android)|Cola transitoria, listas por carpeta y exportación. Mantener la colección independiente de lo que se escucha.|
|H|[HiBy Music](https://guide.hiby.com/en/docs/guides/hibymusic/hibymusic_android_qa/)|Prioridad de portada y codificación de etiquetas o letras. Exponer recuperación desde el archivo afectado.|
|U|[USB Audio Player PRO](https://extreamsd.com/index.php/uapp-overview)|Controlador propio y DAC. Las afirmaciones de ruta solo competen a sus dispositivos compatibles.|
|N|[Neutron](https://www.neutroncode.com/player)|Agrupación técnica, ReplayGain y ecualización. Ofrecerlos progresivamente para evitar saturar al oyente.|
|F|[FiiO Music](https://www.fiio.com/app)|Recuperar la última pista y entrar por álbum, artista o carpeta reduce el coste de volver.|
|S|[Samsung Music](https://play.google.com/store/apps/details?id=com.sec.android.app.music)|Categorías de archivo y compatibilidad variable por equipo. Priorizar álbum, género y carpetas.|
|O|[Oto Music](https://play.google.com/store/apps/details?id=com.piyush.music)|Intercambio de playlists, temas, letras y widgets. Dar prioridad a la portabilidad.|
|R|[Retro Music](https://github.com/RetroMusicPlayer/RetroMusicPlayer)|Diferentes reproductores y OLED. Variantes de presentación sobre controles compartidos.|
|AP|[Apple Music](https://support.apple.com/en-us/109355) y [transiciones](https://support.apple.com/en-la/105067)|Referencia de streaming. La lectura línea a línea es transferible. Las opciones de mezcla varían por plataforma.|
|SP, SP2|[Spotify](https://support.spotify.com/us/article/shuffle-play/) y [Wrapped](https://support.spotify.com/cy/article/spotify-wrapped-calculation/)|Separar aleatorio de descubrimiento y explicar los conteos. Limitarse a datos locales voluntarios.|
|Y|[YouTube Music](https://support.google.com/youtubemusic/answer/13468882)|La muestra previa ayuda a escoger. Para SoundFlow basta validar una lista antes de tocar la cola.|
|T|[TIDAL](https://support.tidal.com/hc/en-us/articles/360003650917-Change-sound-quality-level)|Diferencia ajustes por contexto de red. Aquí interesa separar archivo y salida efectiva.|
|UX|[Guía Android](https://developer.android.com/guide/topics/ui/accessibility/apps) y [medición de cuadros](https://developer.android.com/topic/performance/vitals/render)|Criterio de plataforma independiente de los competidores.|
|SF|Propuesta propia basada en inventario local|Sin atribuir la capacidad a terceros.|

## Matriz de 62 capacidades

Cada referencia remite a la práctica más cercana de la tabla anterior, sin implicar que la solución propuesta exista allí. D indica observación directa parcial o completa de lo descrito. C indica evidencia de código, P una brecha, Ø que no se identificó el flujo y ? que faltan pruebas. Prioridad de 0, riesgo o defecto inmediato, a 3, investigación. Complejidad baja, media o alta según capas, persistencia y hardware.

|Capacidad|SoundFlow 4.0.2|Referentes|Oportunidad|P|Coste|
|---|---|---|---|---|---|
|Archivo local|D · MP3 SAF|M|Mantener primera escucha sin cuenta|0|B|
|Segundo plano|D · sesión avanzó|A|Probar muerte y recuperación|0|A|
|Seleccionar carpeta|D · árbol y subcarpeta|M A|Explicar permiso persistente|0|M|
|Reproducir carpeta|C · detalle de carpeta|A F|Mostrar qué cola se sustituye|1|B|
|Retirar carpeta|C · operación transaccional|M|Vista previa de relaciones y liberar permiso|0|M|
|Reimportar|C · deduplica por identidad|A|Fechas y cambios parciales con informe|0|A|
|Escaneo automático|P · MediaStore aislado|A|Conciliar espacios de ID antes de activar|2|A|
|Título y artista|D · edición local conservada|O P|Separar cambio local de etiqueta física|1|M|
|Portada incrustada|D · MP3|H A|Prioridad, reemplazo local y procedencia|1|M|
|Imagen de artista|P · red opcional|O|Opt-in y alternativa local|1|M|
|Género|P · campo y DJ|S A|Filtro combinable|1|M|
|Año|P · almacenado|N|Acotar rangos y desconocidos|1|B|
|Compositor|Ø|S N|Evaluar demanda antes de migrar|3|M|
|Artista de álbum|Ø|N|Agrupar compilaciones|2|M|
|Explorar álbum|P · búsqueda agrupada|S F|Vista de álbum con orden de pista|1|M|
|Artistas|D · pestaña|S|Alias y separación de colaboraciones|2|M|
|Favoritos|D · datos sí, acceso erróneo|F R|Abrir filtro correcto con pruebas|0|B|
|Playlists locales|D · lista migrada|F M|Orden explícito y deshacer|0|A|
|Añadir a varias listas|P · lote inverso|M|Selector múltiple con resumen|2|M|
|Intercambiar listas|Ø|O A|M3U8 con conciliación y sin exponer URI|1|A|
|Playlists por reglas|Ø|A|Carpetas y metadatos locales|2|M|
|Posición en cola|C · Media3|A|Ver siguiente sin cambiar lista|1|M|
|Varias colas|Ø|M|Dos sesiones nombradas primero|2|A|
|Continuar sesión|P · proceso vivo|F|Restaurar ID, orden y tiempo bajo demanda|1|A|
|Marcadores|Ø|A|Marcar un pasaje y volver|2|M|
|Repetición|C · modos|A|Expresar estado con texto|1|B|
|Aleatorio|C · ExoPlayer|SP|Evitar rachas con semilla local|2|M|
|Recomendación|D · previsualización DJ|SP Y|Explicar elección y excluir pista|1|M|
|Preescucha|P · lista previa sin extractos|Y|Vista antes de reemplazar la cola|2|M|
|Búsqueda por texto|D · contiene, sin aproximación|A|Probar tolerancia opcional tras coincidencias exactas|1|A|
|Filtrar por duración|Ø|R|Excluir clips cortos sin borrar|2|B|
|Filtrar por calidad|Ø|T N|Usar datos confirmados del archivo|2|M|
|Coincidencias|C · URI o etiquetas ±2 s|SF|Separar similares de idénticos y permitir ignorar|1|M|
|Descanso por minutos|C · temporizador|F M|Añadir fin de N pistas|2|B|
|Continuidad sin pausas|? · depende de archivo y ruta|O N|Medir unión con señal sintética|1|A|
|Fundido entre pistas|P · parámetro sin consumidor|P O AP|Eliminar promesa o medir doble decodificación|2|A|
|Normalización|Ø|A N|Proteger margen y desactivar por defecto|2|A|
|ReplayGain|Ø|O N|Pista o álbum, ganancia y límite de pico|2|A|
|Ecualizador|D · panel disponible, sonido sin validar|P M|Mostrar bandas reales y estado no soportado|1|M|
|Ecualización paramétrica|Ø|P N|Solo si hay presupuesto térmico|3|A|
|Configuración por salida|Ø|P|Perfil elegido por el usuario y vuelta a neutro|2|A|
|Ruta USB dedicada|Ø|U|Laboratorio con matriz de DAC|3|A|
|Formatos|P · dependen de Android|U P|Matriz contenedor, códec y dispositivo|1|A|
|Información técnica|D · inspector del archivo|H T|Distinguir fuente, decodificador y salida|1|M|
|Bit-perfect|? · sin prueba de ruta|U N|No prometer sin señal de referencia|3|A|
|Visualización|D · onda decorativa|P|Rotular o calcular envolvente local|2|A|
|Letras sincronizadas|P · parser y LRCLIB|AP P|Resaltar línea y seek accesible|1|M|
|Letras locales externas|P · SAF descartado|M N|Resolver hermano por proveedor y árbol|0|M|
|Letras en etiquetas|P · ruta File|M|Leer desde descriptor limitado|1|A|
|Codificación de etiquetas|Ø · sin selector|H|Recuperar texto mal decodificado|2|M|
|Historial privado|C · conteo opcional|R SP2|Resumen local exportable y borrable|1|M|
|Inicio reciente|D · fechas de archivos|R|Distinguir añadido de escuchado|1|B|
|Tema OLED|D · fondo negro|R O|Mantener contraste y elección explícita|1|B|
|Aspecto de reproductor|P · paletas globales|R O|Ofrecer Flow y densidad Studio|2|M|
|Color de portada|D · fondo del reproductor|R|Medir contraste para imágenes extremas|1|M|
|Widgets|Ø|M O|Widget con controles grandes|2|M|
|Android Auto|? · MediaSession sin catálogo específico|O P|Validar acceso seguro a biblioteca|3|A|
|Accesibilidad|D · texto partido al 200 %|UX|Reflujo y prueba de lectura|0|M|
|Movimiento reducido|C · ciclo de vida y ajuste|UX|Auditar toda animación y transiciones|1|M|
|Privacidad offline|D · reproduce sin conexión|M|Modo local estricto, red por servicio|0|M|
|Rendimiento|D · muestra de cuadros lenta|UX|Medir release física y precargar índice|0|A|
|Exportación completa|Ø|SF|Archivo portátil versionado con ensayo de restauración|0|A|
