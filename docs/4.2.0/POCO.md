# Revisión en el POCO X7 Pro

El propietario informó que 4.2.0 funcionó correctamente en su POCO X7 Pro y autorizó el lanzamiento. La guía siguiente se conserva para reproducir las pruebas. No se han asignado resultados individuales a partir de esa valoración general.

Usa un teléfono de ensayo cuando sea posible. Guarda una copia y mantén disponibles los archivos originales. La versión 4.2.0 tiene código 49. Android puede impedir volver al código 48 sin eliminar datos. No desinstales para regresar a 4.1.3. El APK Debug no sirve para esta actualización.

## Aceptación breve

Verifica el [APK de revisión](ESTABILIZACION.md) con SHA-256 `71ac25a9297786764f5ad11bf0adaa69270f406474018cb2b26924160c6788db`. Usa la variante Release. Registra un resultado por bloque y deja como pendiente lo que no puedas probar.

- **Antes y después de actualizar**, compara canciones, favoritos, orden de una lista, permisos, perfil de sonido y última posición. Comprueba que la sesión vuelva en pausa.
- **En tu biblioteca real**, anota el número de canciones. Recorre dos veces la lista con doce deslizamientos seguidos en cada pasada. Mira si se congela, si aparecen huecos duraderos o si cambian fechas al reabrirla.
- **Con música en marcha**, alterna pistas durante 20 segundos, comprueba carátula y letras y haz diez giros de ida y vuelta en Audio Lab y en Artistas → Playlists. Repite con Prisma desactivado. Registra si el sonido sigue mientras la imagen se demora.
- **Con vídeo**, elige 1,25×, una pista secundaria y un SRT. Prueba PiP, vuelve por Recientes, abre otro vídeo y vuelve al primero. Verifica que la música nunca suene a la vez.
- **Con auriculares y pantalla apagada**, prueba controles Bluetooth y una hora de reproducción. Anota batería al principio y al final. Completa el recorrido con TalkBack y texto ampliado.

Detén la evaluación ante pérdida de datos, reproducción simultánea, cierre o un bloqueo de cinco segundos. Guarda la hora y la secuencia de acciones. Para dar el visto bueno deben conservarse los datos y la reproducción, y no quedar bloqueos reproducibles. El lanzamiento requiere autorización aparte.

## Registro detallado

| Paso | Acción y resultado esperado |
|---|---|
| 1 · Estado inicial | En 4.1.3 anota canciones, fechas, orden de una lista, favoritos, perfil de ecualización y sesión. Activa «Recuperar la cola al abrir». Instala el APK Release sobre la versión existente. Al reabrir, verifica el mismo contenido, permisos y posición en pausa. |
| 2 · Fluidez | En Flow alterna anterior y siguiente sobre una pista intermedia durante 20 s. Al soltar debe sonar la última selección y avanzar. Repite con Prisma apagado. Recorre la biblioteca, cambia de orientación y vuelve desde segundo plano. Anota tirones, calor o un aviso de aplicación bloqueada. |
| 3 · Bluetooth | Con volumen bajo conecta auriculares, prueba pausa, reanudar, siguiente y anterior desde los auriculares y el bloqueo. Desconecta durante la reproducción y comprueba que no salte al altavoz. Vuelve a conectar y confirma el perfil de audio. |
| 4 · Suspensión | Registra carga, modo de energía y hora. Reproduce 60 minutos con la pantalla apagada. Verifica continuidad, cola, posición y consumo en Ajustes del sistema. Repite otro día a igual volumen y radio si quieres comparar. |
| 5 · Vídeo | Abre vídeo mientras suena música, reproduce una lista, prueba SRT y WebVTT y pasa a ventana flotante. Reanuda música y verifica que se pause el vídeo. Revisa brillo, volumen, rotación, subtítulos, selección de idioma y retorno. Elige audio secundario y 1,25×, cierra PiP y abre otro vídeo. Debe usar sus propias opciones. Vuelve al primero tras cerrar la app y confirma minuto, SRT, idioma y velocidad. Cambia el SRT en pausa y comprueba que la música no se solapa. |
| 6 · Accesibilidad | Con TalkBack y letra grande verifica foco, nombres, orden y acciones en Explorar, M3U, Insights, Apariencia y el diálogo de restauración. Usa ambas orientaciones y modo OLED. |
| 7 · Copia entre equipos | En un segundo dispositivo usa archivos propios en otra carpeta, omite uno y duplica otro. Importa la copia cifrada. Verifica que los dudosos se omiten, se preservan las fechas y que repetir la importación no duplica vínculos. No compartas la frase. |
| 8 · Letras | Abre un LRC local sincronizado con una grabación propia. Adelanta 20 s, gira la pantalla y cambia de canción rápidamente. Comprueba que la línea siga la posición y que no aparezcan letras de la pista anterior. Repite sin conexión con la letra local. |
| 9 · Biblioteca inteligente | Filtra por artista, guarda una regla, cambia el criterio y recupérala. Contrasta con una lista manual y revisa las coincidencias de M3U antes de importar. Verifica Insights tras 30 s de reproducción acreditada. |
| 10 · Uso cotidiano | Alterna música y vídeo, interrumpe el audio con una llamada de prueba, deja el equipo suspendido y vuelve varias veces a lo largo de un día. Anota bloqueos, reinicios, batería y posiciones perdidas. |

## Casos de regresión

- Abre Flow desde la pista que suena en Biblioteca. Alterna 40 pares de toques y termina con un toque adicional. Comprueba el título, el color y la carátula finales. Al cerrar Flow, solo deben animarse las barras de la canción actual. Repite desde Perfil.
- Con un MP4 de dos pistas, elige la segunda pista, subtítulos y velocidad 1,25×. Ve a Inicio y vuelve por Recientes. Anota posición, audio, velocidad y texto al continuar. Activa la ventana flotante, cambia a música y cierra la ventana con la X. Repite cinco veces y comprueba que el siguiente vídeo inicia bien y que solo se oye una fuente.
- Con TalkBack prueba los controles de salto, el selector de subtítulos, los filtros y la confirmación de restauración. Con texto al 200 % gira el teléfono y verifica que puedes llegar al botón principal y volver sin perder el foco.
- Registra versión de HyperOS, frecuencia de pantalla, ahorro de batería, porcentaje inicial y final, duración, auriculares y la hora del fallo. Describe qué tocaste, qué ocurrió y si se pudo recuperar. Comparte solo datos y capturas de ensayo.

## Qué queda por acreditar en hardware

La emulación verifica estados de la aplicación, permisos de ensayo, gestos, orientación, integridad de datos y métricas de laboratorio. No verifica el sonido por Bluetooth, la respuesta real de los botones de los auriculares, el consumo en ARM, la suspensión de HyperOS ni la experiencia de una persona que usa TalkBack. No uses el teléfono del día a día para ensayar una restauración destructiva. El [informe técnico](ESTABILIZACION.md) identifica las pruebas de la candidata.

Al reportar indica modelo, versión de Android y HyperOS, tiempo, pantalla o pista de prueba, estado de Prisma, dispositivo Bluetooth, resultado esperado y observado. Oculta datos personales en las capturas. Si hay un cierre, anota la hora. No hace falta enviar archivos privados ni contraseñas.


### Comprobación prioritaria de los bloqueos de giro

Antes de empezar, anota la versión de HyperOS, la tasa de refresco, la escala del texto y si el ahorro de batería está activo. En cada prueba completa diez giros de ida y vuelta, primero despacio y luego con intervalos de uno o dos segundos. Repite con Prisma activado y desactivado.

1. En Perfil → Ajustes → Ecualizador y perfiles prueba con el ecualizador desactivado y luego activo. Mantén música a volumen bajo y observa el progreso.
2. En Biblioteca abre Artistas, gira y toca Playlists durante la transición. Comprueba que la pestaña responda, que las carátulas correspondan y que el desplazamiento siga activo.
3. Desde Inicio en horizontal cambia entre Perfil, vídeo y Biblioteca. Prueba también el regreso con la ventana flotante cerrada.
4. Repite con texto al 200 % y TalkBack. Comprueba que siempre puedas encontrar Volver, Pausa y la navegación.

Si Android muestra un aviso o el foco no responde durante cinco segundos, anota la hora exacta, la pantalla, el sentido del giro y si el audio siguió. Pulsa Esperar una vez si el sistema lo ofrece. Conserva el informe del sistema en privado y comparte únicamente el fragmento revisado de SoundFlow sin nombres, rutas personales ni credenciales. No borres la app ni sus datos. Evita volver a instalar 4.1.3 sobre el código 49.
