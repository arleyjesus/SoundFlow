# SoundFlow 4.2.0 · Estabilización

Código Android 49 · [cambios de aplicación](https://github.com/arleyjesus/SoundFlow/commit/fde54d4bee6733c2961670c500db8d6b52f63bdb) · [informe anterior](PRUEBAS.md) · [pruebas en el POCO](POCO.md)

El propietario comunicó una evaluación satisfactoria de uso en su POCO X7 Pro y autorizó publicar [4.2.0](https://github.com/arleyjesus/SoundFlow/releases/tag/v4.2.0). No facilitó resultados por escenario. Se conserva el APK aprobado, código 49, sin recompilar.

**Alcance del informe** · Las mediciones siguientes son de laboratorio y se conservan tal como quedaron al cerrar la candidata. Las referencias al borrador, las comprobaciones pendientes y la distribución de 4.1.3 describen ese corte previo a la publicación.

- [Comparación final de saltos y navegación](#cambios-de-canción-y-navegación-con-el-apk-definitivo)
- [Rotaciones y limitaciones](#rotación-controlada) · [Registro de giros](GIROS.json) · [Biblioteca](#biblioteca-de-10000-registros)
- [Detalle de series](#comparativa-de-laboratorio) · [Resultados JSON](RENDIMIENTO.json) · [Recálculo con Python](comparar.py)
- [Actualización instalada](#actualización-con-el-apk-definitivo) · [Vídeo](#vídeo-en-el-apk-definitivo) · [Copia portable](#texto-ampliado-y-copia-portable)

## Binarios de revisión

| Archivo | Bytes | SHA-256 |
|---|---:|---|
| SoundFlow-4.2.0-debug.apk | 29119729 | `c1644b10b6da4d32d717e6650d74510f5414f164788964fe49b410b534384d17` |
| SoundFlow-4.2.0.aab | 9296568 | `658ad3b425b16e12637fd265553dedd683348cf05eeecda8cdbdbd6bddda86e2` |
| SoundFlow-4.2.0.apk | 6096775 | `71ac25a9297786764f5ad11bf0adaa69270f406474018cb2b26924160c6788db` |

El certificado Release SHA-256 `31cbd14903f1fb7fe086efe8650d2465fbf7cfb6b9ffeaeef7adf01e1d91419b` coincide con 4.1.3. Se verificaron firmas, manifiestos, contenido ZIP, alineación de 16 KiB, Rust Core en arm64-v8a, armeabi-v7a, x86 y x86_64. El DEX, las bibliotecas nativas y el mapa R8 coinciden entre APK y AAB. Debug tiene su propia firma y comparte identificador. El AAB y Debug se conservan localmente.

El commit [f43962f](https://github.com/arleyjesus/SoundFlow/commit/f43962f) actualiza únicamente Actions. Las verificaciones posteriores de [Android 7](https://github.com/arleyjesus/SoundFlow/actions/runs/53185067038), [rama](https://github.com/arleyjesus/SoundFlow/actions/runs/53185067020) y [PR](https://github.com/arleyjesus/SoundFlow/actions/runs/53185071853) terminaron en verde.

La compilación de fde54d4 produjo un DEX nuevo en cada variante respecto a c437fd3. El DEX y las doce bibliotecas nativas del APK de Android Studio coinciden byte por byte con los de la compilación local sin firma. Se verificó el AAB con jarsigner y bundletool y el APK con apksigner y zipalign. Los tres artefactos pasaron el control de ABI y segmentos ELF. Android Studio muestra un aviso de registro de desarrollador pendiente. No se inició ese trámite.

## Correcciones y suites

- [fde54d4](https://github.com/arleyjesus/SoundFlow/commit/fde54d4bee6733c2961670c500db8d6b52f63bdb) conserva la pista y velocidad de cada vídeo y evita iniciar la reproducción al cambiar subtítulos. También corrige el recuento singular de la biblioteca inteligente. La referencia en c437fd3 fue de 187 pruebas JVM, 111 en API 24 y 112 en API 35.

- [c437fd3](https://github.com/arleyjesus/SoundFlow/commit/c437fd3871e065dea5a8316a906c611aa27fea75) desactiva las barras animadas solo en la navegación oculta bajo el reproductor. Al detenerse la actividad de vídeo guarda la posición y detiene el motor para liberar los decodificadores. Si vuelve desde Recientes o desde el selector de archivos, prepara el medio en pausa.

- [b8eee45](https://github.com/arleyjesus/SoundFlow/commit/b8eee45610fe1d6952cc886307af8fe4d19f5bfd) espera a que termine el grupo de saltos antes de pedir la carátula y de publicarla en Media3. Se comprueba otra vez la identidad de la pista al regresar de IO. El intervalo del toque aislado sigue en 150 ms. Las pruebas JVM cubren espera, pulsaciones sostenidas y recuperación tras el último salto.
- [9f9c50e](https://github.com/arleyjesus/SoundFlow/commit/9f9c50e) conserva la pantalla cubierta sin actualizar sus filas durante la escucha, reduce los eventos que recibe navegación, agrupa saltos consecutivos y retira resultados obsoletos al cambiar reglas.
- [f8f032f](https://github.com/arleyjesus/SoundFlow/commit/f8f032f) compara de nuevo las huellas del catálogo al confirmar. Si surge un duplicado se rechaza la restauración antes de escribir. La prueba de interrupción conserva una lista existente. La prueba de fallo de preferencias después de Room comprueba el aviso de estado parcial y dos reintentos sin duplicar vínculos o escuchas.
- [7bebd48](https://github.com/arleyjesus/SoundFlow/commit/7bebd48) coordina la reproducción entre música y vídeo, separa los gestos verticales de la barra de avance y actualiza los controles de la ventana flotante.

| Comprobación | Resultado |
|---|---|
| JVM local | 190 aprobadas, sin omisiones |
| [Android 7, API 24](https://github.com/arleyjesus/SoundFlow/actions/runs/53183592286) | 112 aprobadas. El caso de cifrado requiere API 26 |
| [Android 15, API 35](https://github.com/arleyjesus/SoundFlow/actions/runs/53183586927) | 113 aprobadas, sin fallos ni omisiones |
| [CI de la rama](https://github.com/arleyjesus/SoundFlow/actions/runs/53183579468) | Foundation aprobada, incluida la parte nativa con 5 pruebas de Core y 4 del laboratorio, formato y Clippy. No se suman ejecuciones del mismo conjunto |

El cambio de integración continua f43962f eleva el mínimo por ejecución a 112 en Android 7 y 113 en Android 15. Después de las pruebas, cada máquina desechable comprueba también el búfer de eventos de Android y falla si encuentra un ANR o cierre de SoundFlow. Las pruebas de CI usan aceleración software Mesa y animaciones del sistema desactivadas. Las mediciones gráficas de este informe proceden de sesiones separadas.

### Revisión de Lint Debug

Cero errores y 52 advertencias. No se introdujeron supresiones.

| Cantidad | Aviso | Decisión |
|---:|---|---|
| 24 | UseTomlInstead | Unificar las coordenadas del catálogo en una intervención de dependencias, fuera de la ruta de ejecución |
| 18 | UseKtx | Tres nuevas sugerencias de estilo para escribir preferencias de vídeo. Mantener la comprobación del retorno de commit en las fases de restauración |
| 3 | GradleDependency | Revisar versiones con pruebas de compatibilidad antes de modificar las dependencias |
| 3 | VectorPath | Recurso del icono clásico y variantes. Mantener su geometría, sin relación directa con las filas de Biblioteca |
| 1 | ApplySharedPref | El diario usa commit en IO con escrituras agrupadas para confirmar la persistencia antes de continuar |
| 1 | ExportedService | Media3 debe ser visible para los controles del sistema. Se mantiene rechazo a clientes externos no confiables y comandos de mutación restringidos |
| 1 | PictureInPictureIssue | PiP se activa por elección explícita. Se conserva la entrada manual y queda por evaluar la transición automática |
| 1 | OldTargetApi | Se mantiene target 35. Ampliar el objetivo requiere revisar cambios de comportamiento y distribución |

## Actualización con el APK definitivo

Con el APK SHA-256 `71ac25a9…` se comprobó la instalación sobre 4.1.3 (48) sin desinstalar y se repitió la lectura después de detener y abrir la app. La pantalla de novedades identificó 4.2.0. Se recuperó Umbral en pausa con la cola de seis pistas. Las dos lecturas coincidieron con los registros previos en las seis tablas, huellas de seis archivos, fechas, carpeta, permisos, playlist Horizonte en orden 6, 4, 3, una favorita, identificador de instalación, sesión e historial. La única diferencia detectada en las preferencias fue `notice_installed_version_code`, de 48 a 49. El informe local ACTUALIZACION.json identifica este APK. Se usó instalación local. El actualizador público de Ajustes permanece en 4.1.3.

[Después de la reapertura](capturas/vidhome49.webp)

### Evidencia anterior de c437fd3

Se instaló el APK firmado sobre 4.1.3 en Android 15 y se contrastaron el primer inicio y la reapertura tras detener el proceso. Permanecieron iguales las huellas de seis tablas, las seis canciones y sus fechas, seis archivos, una favorita, Horizonte en orden 6, 4, 3, la carpeta SAF autorizada, historial con una escucha, preferencias de fechas y sesión. Se mantuvieron UID, instalación original e integridad SQLite. Solo cambió el aviso de versión instalada. La portabilidad entre dos catálogos locales se ensayó con bases distintas, rutas e identificadores cambiados, omisiones, ambigüedad, copia alterada, frase errónea y combinación idempotente. La transferencia entre dos teléfonos sigue pendiente.

## Evidencia previa de música y vídeo en c437fd3

Se usó el APK bdcdadd2 en un emulador Android 15 independiente con archivos sintéticos, acceso concedido por el selector de documentos y salida de sonido del emulador deshabilitada. Las observaciones se basan en imágenes, MediaSession, pistas activas y clientes de MediaResourceManager.

| Acción | Resultado en la candidata |
|---|---|
| Alternar 36 toques mientras se captura la interfaz | En las muestras intermedias se ve el marcador tonal cuando cambia la pista. Espiral vuelve con su portada. El título, la portada y el tono cambian al ir a Ladera sur y regresar. El muestreo no permite contar todas las decodificaciones internas. |
| Un toque en cada dirección | Primer cambio observado en MediaSession a 280 y 270 ms desde el inicio del comando de entrada. Incluye la inyección y el sondeo. No equivale a un tiempo auditivo ni demuestra respuesta instantánea. |
| Letras LRC sin red | La línea correspondiente al segundo 4 está activa en 0:06 y la del 8 en 0:09 después del giro. Al cambiar de pista se sustituye el texto de ensayo 2 por el 3 y después vuelve al 2. |
| Vídeo desde Perfil | La música queda en pausa. Alba.webm utiliza VP9 y Opus. En la lista Sesion avanza automáticamente a Bruma.mkv, con H.264 y AAC en lugar de VP9 y Opus. |
| Subtítulos externos y gestos | Se ven tres intervalos WebVTT en MKV, también a pantalla completa en horizontal. Los gestos muestran 84 % de brillo y 69 % de volumen de la pista. El MP4 muestra SRT. |
| Salir a Inicio y volver por Recientes | Con el vídeo oculto no quedan códecs H.264 ni AAC. El MP4 vuelve en pausa al segundo 10, con SRT, audio es y velocidad 1,25×. Después de reproducir llega al segundo 13. |
| Reanudar música sobre PiP | AudioTrack cambia de vídeo activo y música pausada a música activa y vídeo pausado. Solo hay una fuente iniciada en cada lectura. El reproductor sigue visible en modo anclado. |
| Cerrar PiP | Antes de c437fd3 quedaba una pareja de decodificadores y al abrir otro MP4 coexistían dos. En la corrección, tanto al cerrar en pausa como reproduciendo quedan cero H.264 y cero AAC. Solo queda el MP3. Al reabrir el vídeo se crea una única pareja. |
| Nueva apertura desde el catálogo | Prisma.mp4 anuncia continuar en 0:25 y vuelve con el SRT. Al crear otra actividad se usan las opciones iniciales de velocidad y pista (1×, en). Esta limitación motivó la corrección en fde54d4. |

[Portada anterior](capturas/finAnterior.webp) · [Portada final](capturas/finSiguiente.webp) · [LRC en horizontal](capturas/finversosH.webp) · [PiP](capturas/finpip.webp) · [Regreso al MP4](capturas/finrecobra.webp) · [WebVTT](capturas/fincineH.webp)

## Comparación anterior hasta c437fd3

- **Ráfagas sin pausa**. Con la misma alimentación externa, la mediana de los tres P95 baja de 113 ms en 7bebd48 a 77 ms en c437fd3. La referencia pública es de 85 ms. Las subidas lentas de bitmaps bajan de 60 a 15 (27 en la referencia). Esta métrica refleja trabajo de dibujo. No es un contador de decodificaciones.
- **Cinco toques por segundo**. Con 100 toques por muestra se midieron 48 y 48 ms en la candidata, 81 y 77 ms en 4.1.3. Se produjeron 128 tardíos de 2.301 frente a 843 de 2.898. La CPU de proceso se situó en 63,7 y 62,6 % de un núcleo frente a 82,8 y 84,1 %. La sesión terminó en Espiral y avanzó después de las cinco secuencias. Se comprueba el destino final y la recuperación, no la aceptación individual de cada toque por Android.
- **Pantalla cubierta**. En b8eee45, sin tocar nada y con la pista visible en Biblioteca bajo Flow, se dibujaron 326 fotogramas en 5 s, frente a 10 desde Perfil. En c437fd3 se dibujaron 10 desde Biblioteca y las barras volvieron al cerrar el panel. Android marcó los diez como tardíos, con P95 de 46 ms. Es una muestra escasa de actualizaciones periódicas, no una animación continua.
- **Navegación**. El P95 fue de 38 ms frente a 46 ms en 4.1.3. El coste de CPU medido subió de 55,4 a 72,2 % y la PSS final de 122,7 a 133,9 MiB. El indexador alcanzó el equivalente al 112 % de un núcleo en la última navegación. Se conserva esa medición. Una muestra no permite concluir una tendencia de memoria.
- **Causalidad**. En 7bebd48 hubo un 51,13 % de fotogramas tardíos incluso con actividad del indexador de solo 0,4 % de un núcleo. La animación detrás de Flow explica trabajo dentro de la aplicación. La contención del anfitrión varía y no explica por sí sola el patrón. El ensayo de b8eee45 con batería se presenta separado. Las mejoras combinadas no se atribuyen por completo a la espera de carátulas.

## Continuidad en Android 15

Cinco ciclos vertical → horizontal → vertical dejaron Espiral en reproducción, de 91,48 a 106,67 s. Tras volver a Inicio del sistema y apagar la pantalla durante 150 s, seis muestras confirmaron PLAYING sin cambio de proceso. La reproducción pasó a Marea baja y luego a Luz de páramo. La memoria PSS en las seis muestras osciló entre 94 y 113 MiB. Al despertar, el control multimedia pausó en 18,167 s y reanudó hasta 21,213 s en la última lectura. El cierre forzado conservó un punto a 19,044 s, 2,169 s por detrás de esa lectura. La cola guardada siguió en orden 6, 5, 4, 3, 2, 1, sin aleatorio ni repetición. La primera consulta del sistema no mostró sesión activa tras reiniciar. El minirreproductor sí mostró la última canción en pausa y la portada correcta.

[Regreso desde segundo plano](capturas/finvolver.webp) · [Inicio tras detener el proceso](capturas/finreinicio.webp)

Es una prueba breve de suspensión simulada. La reproducción durante varias horas, las llamadas, los botones de un auricular y el efecto de la gestión de energía de HyperOS se reservan para hardware real.

[Posición recuperada en Flow](capturas/d1Flow.webp) · [Composición horizontal](capturas/d1FlowH.webp)

## Biblioteca inteligente

Se usaron seis pistas y listas de ensayo en el APK Release. En todos los casos se mantuvo la biblioteca del propietario fuera del emulador temporal.

- **Reglas**. Se guardó Duo con el artista Domo y dos coincidencias. Tras añadir «Solo favoritas», actualizar, limpiar y volver a abrir la regla, quedó una pista, Umbral. [Regla](capturas/finreglaDuo.webp) · [Resultado](capturas/finreglaUna.webp).
- **Edición múltiple**. La selección de dos canciones recibió el álbum Laboratorio. Se verificó en SQLite que cambiaron los identificadores 3 y 6 únicamente en el campo de álbum observado. Los otros cuatro registros conservaron los valores consultados. Las seis huellas de archivo permanecieron iguales. [Diálogo con teclado](capturas/finloteIME.webp) · [Confirmación](capturas/finedicion.webp).
- **Archivos**. La lectura de seis documentos concedidos por SAF terminó sin inaccesibles ni duplicados exactos y reconoció las seis portadas incrustadas. [Resultado](capturas/finarchivos.webp).
- **M3U**. Se leyeron 2.mp3, 1.mp3, 4.mp3 y Ausente.mp3. La vista previa identificó tres canciones, cero ambiguas y una ausente. Se creó Cierre, se exportó mediante el selector del sistema y se leyó el M3U8 obtenido. Contiene la cabecera y exactamente las tres rutas relativas en el mismo orden. [Vista previa](capturas/finvistaM3u.webp) · [Exportación](capturas/finexportada.webp).
- **Insights**. Se observaron 4 min 47 s, tres escuchas en el día y el álbum modificado. Se pausó y reactivó el registro. Las escuchas heredadas anteriores a 4.2 se conservan en el ranking acumulado y no se les inventa fecha. [Panel](capturas/fininsights.webp).

## Tres incidentes de falta de respuesta en el emulador

En los tres casos se ejecutaba el APK de c437fd3 con Android 15 x86_64 y aceleración del anfitrión. SurfaceFlinger identificó Android Emulator OpenGL ES Translator, NVIDIA GeForce RTX 3050 Laptop y OpenGL ES 3.1. El registro de eventos permite distinguir un aviso que vuelve a mostrarse de un ANR nuevo.

| Hora UTC del emulador y PID | Operación y espera | Hilo principal | RenderThread | Otras ventanas |
|---|---|---|---|---|
| 18:32:29 · 9015 | Audio Lab al girar de horizontal a vertical. No había ventana con foco | HardwareRenderer.nSyncAndDrawFrame | eglSwapBuffers → rcCreateSyncKHR → qemu_pipe_read | Fotograma de SoundFlow de 7.343 ms, System UI de 7.686 ms y Launcher de 7.696 ms |
| 18:38:28 · 10834 | Tras girar en Artistas, toque de Playlists sin atender durante 5.104 ms | RenderProxy::setStopped | eglCreateWindowSurface → qemu_pipe_read | SoundFlow tardó 12.870 ms, System UI 13.688 ms. También hubo ANR del Launcher a las 18:38:27 |
| 18:54:05 · 14034 | Pérdida de foco en la ventana principal horizontal durante otra captura, con R8 en ejecución. FocusEvent esperó 5.014 ms | RenderProxy::setStopped en performDraw | CanvasContext::draw y FrameCommitWrapper::onFrameCommit, esperando en ART al tomar la muestra | SoundFlow tardó 6.732 ms, System UI 6.225 ms. Quedaba aproximadamente 1 GiB libre en el anfitrión |

Las dos primeras pilas muestran que la entrega de fotogramas se detuvo en la comunicación del emulador con OpenGL. En la tercera no se capturó esa misma llamada y hay contención de recursos. En los puntos de bloqueo observados no aparecen consultas de Room, operaciones SAF, código del núcleo Rust ni un bucle de composición. La coincidencia temporal con otras aplicaciones y la espera gráfica son indicios de un componente compartido. Una muestra de pilas no descarta que el trabajo de la app al cambiar superficies contribuya al atasco.

Se conservaron los tres volcados completos en el control local de 4.2.0. El informe incluye únicamente [extractos de los dos hilos y huellas de los archivos de análisis](ANR.json). El tercer episodio queda fuera del cálculo emparejado porque se estaba compilando, y se mantiene aquí como incidente bajo carga.

## Revisión de la interfaz

El visor local organiza 204 capturas en 102 pares. Corresponden a Inicio, Biblioteca, Artistas, Playlists, Álbumes, Buscar, Perfil, Ajustes, Apariencia, Audio Lab, Sesión, Explorar, Archivos, M3U, Insights, Flow y Vídeo. Se combinaron los temas claro, oscuro y OLED con la preferencia de transparencias activada y desactivada. OLED usa superficies sólidas en ambas configuraciones.

Se reutilizaron 114 imágenes de c437fd3 y se completaron 90 con fde54d4. El archivo local MATRIZ.json identifica la procedencia por imagen. Para aislar combinaciones se cambiaron solo los indicadores de apariencia de la instancia temporal con la app detenida. La navegación y la captura se hicieron en la app. Se revisaron las vistas que no coincidían al comparar la estructura visual con la referencia oscura y se repitieron tomas que seguían en otra pantalla. El estado de las portadas y el desplazamiento varían entre capturas. Los pares ilustran la composición y no demuestran por sí solos continuidad durante el giro.

## Vídeo en el APK definitivo

El SHA-256 del paquete instalado coincidió con el APK universal de fde54d4. Se reutilizaron los permisos SAF y las fichas de la candidata anterior. Las comprobaciones de selección se hicieron con vídeos de ensayo, no con archivos del propietario.

1. Al abrir Prisma.mp4 el catálogo ofreció continuar en 0:38. Con música iniciada se seleccionaron español y 1,25×. Al ir a Inicio del sistema quedaron el MP3 en pausa y cero decodificadores de vídeo o AAC en la lectura de recursos. Se guardaron 41.539 ms.
2. Al volver por Recientes el vídeo siguió en pausa. Dos capturas separadas mostraron 0:42, el SRT y los dos selectores correctos. Después del toque de reproducción avanzó a 0:43.
3. Bruma.mkv conservó su velocidad normal, audio propio y texto WebVTT «SoundFlow • Órbita». Al regresar al MP4 se recuperaron 1,25×, el SRT y español. La nueva marca fue de 46.731 ms.
4. Con la app detenida se sustituyó únicamente la copia sintética del emulador por el mismo vídeo con una sola pista AAC inglesa, conservando la URI. Se seleccionó inglés y la posición llegó a 49.196 ms. Tras devolver el archivo de dos pistas y reiniciar el proceso reapareció la preferencia española. La captura de la pista alternativa muestra el selector mientras carga el fotograma. El avance se comprobó por separado en las preferencias.
5. La prueba JVM comprueba las decisiones de recuperación y la de Android reabre el almacén, contrasta la separación entre documentos y verifica el borrado de preferencias al retirar la ficha. No se midió la calidad audible.

[Regreso en pausa](capturas/vidpausa2.webp) · [Reanudación](capturas/vidactiva.webp) · [MKV](capturas/vidmkv.webp) · [Vuelta al MP4](capturas/vidrecupera.webp) · [Alternativa](capturas/vidalternativa.webp)

## Texto ampliado y copia portable

Se cambió la escala del sistema del emulador de 1 a 2 y se restauró a 1. En Flow se mantuvieron posición y controles en vertical y horizontal. El panel de Ajustes admite desplazamiento y el campo de la copia se mantuvo visible con el teclado. Las pestañas de Biblioteca y la fila de orden requieren desplazamiento con esta escala. La evaluación de TalkBack, el foco con un teclado físico y los tamaños del POCO siguen pendientes.

En el APK firmado se guardó un SFE de 614 bytes desde el selector de Android. La aplicación lo volvió a leer y verificó. Al abrirlo con la frase de prueba se mostraron seis coincidencias seguras sin ausentes ni ambiguas. Con texto grande se llegó al final de la explicación y se confirmó sin activar la sustitución de preferencias ni de etiquetas. La app informó que aplicó la copia a las seis canciones. Antes y después, SQLite devolvió seis pistas, una favorita, dos listas y los mismos seis vínculos en el mismo orden. Horizonte mantuvo 6, 4, 3 y Cierre mantuvo 3, 2, 5. La integridad fue correcta. La prueba cubre el mismo catálogo y no sustituye la transferencia física entre equipos.

[Flow vertical](capturas/vidgrande.webp) · [Flow horizontal](capturas/vidgrandeH.webp) · [Teclado](capturas/vidteclado.webp) · [Copia verificada](capturas/vidcopiaOk.webp) · [Vista previa](capturas/vidpreviaFinal.webp) · [Resultado](capturas/vidrestaura.webp)

## Cómo interpretar las pruebas de cierre

La aplicación queda congelada en fde54d4. El PR conserva los controles de integración de f43962f. El APK de publicación es el único instalador del borrador, acompañado por sus huellas y avisos. El APK de depuración tiene otra firma y comparte identificador. No debe instalarse sobre los datos del propietario.

En el recorrido largo del emulador se observaron tirones tras casi una hora de actividad del sistema, con 4 GiB asignados al Android virtual y 2,5 GiB disponibles según el invitado al finalizar. Al alternar Artistas y Playlists en el APK definitivo se pidieron diez cambios de orientación con el mismo proceso, 76 de 79 fotogramas tardíos y P95 de 1.700 ms. Una imagen todavía mostraba el giro en curso. No se contabilizó como prueba de Audio Lab una secuencia posterior de dos giros que llegó a Ajustes. El tamaño de la segunda captura aún era horizontal al solicitar vertical. En ese tramo HWUI registró 2.100 ms en SoundFlow, 1.616 ms en System UI y 3.241 ms en Launcher en la misma ventana de dos segundos. El registro de eventos no añadió un ANR de la aplicación. Que el sistema no activase el aviso no significa que la interacción fuese fluida.

Para la comparación con alimentación externa se separó esta sesión larga de las de arranque limpio. Las pruebas instrumentadas se ejecutaron en los servidores de CI y no hubo compilaciones locales durante las series finales. La frecuencia de pulsación se controla con el reloj de Android en P y Q. Los casos sin pausa se ejecutan tan rápido como lo permite la inyección. La dispersión de las mediciones, la memoria libre del anfitrión y el almacenamiento en caché impiden interpretar diferencias pequeñas como significativas por sí solas.

### Cambios de canción y navegación con el APK definitivo

| Medición | 4.1.3 | 4.2.0 · fde54d4 |
|---|---:|---:|
| Ráfagas de 80, 100 y 100 toques, P95 por serie | 73 / 65 / 81 ms | 48 / 44 / 48 ms |
| Tardíos en las tres ráfagas | 481 / 1.477 (32,57 %) | 49 / 781 (6,27 %) |
| CPU ponderada en las ráfagas | 80,5 % | 61,9 % |
| Mediana de PSS en las ráfagas | 112,1 MiB | 95,2 MiB |
| Dos series de 100 toques a 5 Hz, P95 | 81 / 81 ms | 44 / 48 ms |
| Tardíos a 5 Hz | 909 / 2.883 (31,53 %) | 91 / 2.330 (3,91 %) |
| CPU ponderada a 5 Hz | 82,8 % | 59,9 % |
| Mediana de PSS a 5 Hz | 107,0 MiB | 84,4 MiB |
| Flow abierto, cinco segundos, fotogramas y CPU | 326 y 42,4 % | 11 y 14,0 % |
| Veinte toques de navegación, P95 | 31 ms | 38 ms |
| Tardíos durante la navegación | 15 / 709 | 35 / 672 |

La mediana de los P95 en ráfagas pasó de 73 a 48 ms. La muestra de cinco segundos confirma que la vista cubierta hizo mucho menos trabajo. La referencia anterior había dado 326 y 10. Esta vez Android marcó como tardíos los 11 fotogramas de la candidata, con P95 de 18 ms, frente a 17 de 326 con P95 de 30 ms en la referencia. Se registra la proporción adversa aunque el volumen de dibujo se redujo. Cada una de las cinco series terminó en Espiral y volvió a avanzar. Las lecturas no prueban que se haya reproducido individualmente cada salto intermedio ni miden la latencia audible.

Las dos series controladas usaron períodos medios de 200,2 y 200,2 ms en la referencia y 200,3 y 200,2 ms en la candidata. La batería informó alimentación externa en las lecturas de inicio y final. Mismo AVD y memoria asignada. La RAM libre mínima muestreada de Windows durante las ráfagas fue de 3.109 frente a 2.317 MiB. El índice de Windows consumió entre 0,2 y 12,2 % de un núcleo en las ráfagas de referencia y entre 0,2 y 19,8 % en la candidata. No se controló su programación. Su actividad no explica por sí sola el patrón de las series.

En navegación se pulsaron las mismas coordenadas y con el mismo intervalo. El estado de inicio era la biblioteca inteligente en 4.1.3 e Inicio en 4.2.0. Se perdió la imagen posterior de la referencia cuando se interrumpió el emulador. Se recuperaron los resultados completos de gfxinfo, CPU y PSS. Esta diferencia de 7 ms y el resultado de signo contrario del recorrido anterior requieren atención en el POCO. Un solo recorrido no establece una regresión reproducible.

### Rotación controlada

Se compararon 4.1.3 y el APK de fde54d4 en el mismo arranque de Android 15 con la GPU del anfitrión. Se mantuvo música en reproducción, con cuatro ciclos de ida y vuelta por pantalla. En Biblioteca se pidió Playlists en horizontal y Artistas en vertical. En la segunda secuencia se mantuvo Audio Lab visible con efectos desactivados. Se comprobó el proceso y el foco y se capturaron ambos sentidos al principio y al final.

| Pantalla | 4.1.3 · P95 y tardíos | 4.2.0 · P95 y tardíos |
|---|---:|---:|
| Artistas y Playlists | 38 ms · 66 / 512 | 48 ms · 68 / 488 |
| Audio Lab | 150 ms · 53 / 101 | 150 ms · 62 / 90 |

[Audio Lab 4.1.3](capturas/clean48Lab3V.webp) · [Audio Lab 4.2.0](capturas/clean49Lab3V.webp) · [Listas 4.1.3](capturas/clean48Listas0H.webp) · [Listas 4.2.0](capturas/clean49Listas0H.webp)

Ninguna de las dos versiones registró otro ANR ni cierre en esas 16 rotaciones por versión. La candidata tuvo más fotogramas tardíos y peor P95 en Biblioteca. Con las pocas muestras de Audio Lab, el mismo P95 y la demora concurrente de otras ventanas en la sesión larga, la evidencia no permite atribuir los incidentes a una única causa. La prioridad física es reproducir los giros con música, anotar las pausas de imagen y distinguirlas de interrupciones de sonido.

En [GIROS.json](GIROS.json), 1 representa horizontal y 0 vertical. El tiempo por paso incluye las pausas de inyección. No mide cuánto tardó en redibujarse la pantalla. Un valor nulo en las dimensiones indica que no se tomaron medidas de tamaño en ese paso. La secuencia prolongada interrumpida en Ajustes se identifica por separado.

También se inició el AVD con SwiftShader. El emulador confirmó OpenGL ES 3.0 por software y se perdió la conexión con Android después de instalar 4.1.3, antes de obtener una secuencia de giros. La consulta del registro de aplicaciones de Windows no identificó un fallo del proceso en esa ventana. No hay un par válido por software ni se ha demostrado que el controlador gráfico sea la única causa.

### Biblioteca de 10.000 registros

Se añadieron 9.994 registros de laboratorio a las seis pistas de prueba con referencias a los mismos seis documentos. Se comprobó la integridad de la base. Se abrió Biblioteca con la reproducción en pausa y se hicieron dos pasadas seguidas de doce deslizamientos de 350 ms. Este control mide desplazamiento en una lista ya poblada. No mide el escaneo de 10.000 archivos diferentes, sus carátulas ni la velocidad de un proveedor SAF real.

| Métrica en batería | 4.1.3 | 4.2.0 · fde54d4 |
|---|---:|---:|
| P95 de cada pasada | 32 / 32 ms | 34 / 32 ms |
| Tardíos combinados | 18 / 582 (3,09 %) | 25 / 562 (4,45 %) |
| CPU ponderada del proceso | 79,1 % | 81,6 % |
| Mediana de PSS | 108,50 MiB | 119,45 MiB |

El portátil había pasado a batería antes de medir el desplazamiento en 4.1.3. Se realizó un control adicional de la candidata en batería con el mismo AVD, GPU, catálogo y gestos. Las cuatro series registraron batería en ambos extremos. El control de 4.2.0 con alimentación de red había dado 42 y 48 ms, con 74 de 531 fotogramas tardíos. Se mantienen esos dos resultados en el detalle. Sin un par equivalente no se puede atribuir ese cambio a la alimentación. El muestreo general de sesiones mostró ERROR(7) en BluetoothMediaBrowserService. La sesión de SoundFlow estaba en pausa en Espiral. Estos datos de desplazamiento no acreditan reproducción Bluetooth.

### Decisión y pendientes

**Lista para evaluación física.** Las cinco ráfagas medidas mejoraron. El desplazamiento y los giros mostraron más fotogramas tardíos y el recorrido de navegación fue más lento en esta muestra. Por su tamaño, variabilidad y los incidentes simultáneos del sistema, los resultados no demuestran una regresión crítica reproducible atribuible a la candidata. Tampoco permiten descartar problemas de fluidez en un teléfono. Se conservan los binarios de fde54d4 sin intervención funcional adicional.

- **Críticos** · En el APK definitivo no se reprodujeron pérdidas de datos, fallos de actualización, doble reproducción ni un ANR de la aplicación en el control emparejado. Los tres ANR de c437fd3 continúan documentados. Si un bloqueo se repite en el teléfono, detener la aceptación y registrar pantalla, hora y continuidad del audio.
- **Antes de publicar** · Seguir la [guía del POCO](POCO.md), con énfasis en los giros tras uso prolongado, una biblioteca real, cambios rápidos, Bluetooth, consumo, TalkBack y pantalla apagada. El flujo por Ajustes necesita una versión pública y debe verificarse después de la autorización y el lanzamiento. La comprobación de instalación directa no lo sustituye.
- **Mejoras menores aplazadas** · Revisar el desplazamiento lateral de etiquetas largas con texto al 200 %, el singular de favoritas en la vista previa de restauración y las sugerencias de mantenimiento de Lint. Sin cambios de interfaz ni del esquema en el cierre.

## Comparativa de laboratorio

Se usó alimentación externa para las ráfagas y la navegación de cierre y batería para el control de 10.000 registros. APK optimizados, Android 15 x86_64, mismo AVD en capas desechables, 3 núcleos virtuales, aceleración del anfitrión, 1220 × 2712 a 500 dpi. Flow con Prisma, seis pistas sintéticas de 125 s y carátulas, recuperación de cola y sesión de ensayo. En cada serie se reinician los contadores gfxinfo. Se registra posición y título antes, al soltar y dos y cinco segundos después. Los gestos de la prueba de Biblioteca usan documentos ya disponibles. El muestreo de MediaSession puede estar desactualizado entre notificaciones. No mide la latencia hasta el altavoz. Las mediciones de desplazamiento parten de la biblioteca en pausa y solo evalúan la interfaz.

| APK | Mediana de P95 en ms | Tardíos combinados en 280 cambios | Subidas lentas de bitmap | Mediana PSS en MiB |
|---|---:|---:|---:|---:|
| 4.1.3 | 85 | 501/1440 (34.8 %) | 27 | 106.1 |
| 4.2.0 · 7bebd48 | 113 | 863/1579 (54.7 %) | 60 | 101.3 |
| 4.2.0 · c437fd3 | 77 | 228/979 (23.3 %) | 15 | 102.0 |
| 4.1.3 · control final | 73 | 481/1477 (32.6 %) | 20 | 112.1 |
| 4.2.0 · fde54d4 | 48 | 49/781 (6.3 %) | 4 | 95.2 |

### Secuencias comparables

A, B y C alternan anterior y siguiente sin pausas añadidas. P y Q repiten 100 toques cada una con reloj de Android a 200 ms. N recorre cinco veces Biblioteca, Buscar, Perfil y Inicio con esperas de 550 ms. Las primeras dos series históricas usaron un mismo arranque mediante actualización directa. Los dos controles finales usaron capas nuevas del mismo AVD. La candidata se instaló sobre la referencia pública con las seis pistas y se abrió de nuevo después de verificar los datos. Las series no son simultáneas.

| Serie | s | CPU % | PSS MiB | Tardíos / total | % | P95 ms | Subidas lentas | Índice % |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| 4.1.3 · 80 | 6.67 | 88.0 | 126.8 | 154/415 | 37.11 | 105 | 9 | 18.4 |
| 4.1.3 · 100 A | 7.1 | 79.4 | 106.1 | 188/515 | 36.5 | 81 | 9 | 3.3 |
| 4.1.3 · 100 B | 6.75 | 76.0 | 102.4 | 159/510 | 31.18 | 85 | 9 | 10.9 |
| 4.1.3 · P | 20.09 | 82.8 | 97.2 | 416/1453 | 28.63 | 81 | 22 | 7.3 |
| 4.1.3 · Q | 20.11 | 84.1 | 124.8 | 427/1445 | 29.55 | 77 | 20 | 17.2 |
| 4.1.3 · N | 12.16 | 55.4 | 122.7 | 83/663 | 12.52 | 46 | 1 | 12.5 |
| 7bebd48 · 80 | 7.27 | 75.8 | 101.3 | 269/457 | 58.86 | 113 | 18 | 33.8 |
| 7bebd48 · 100 A | 8.01 | 70.5 | 100.0 | 293/573 | 51.13 | 97 | 22 | 0.4 |
| 7bebd48 · 100 B | 8.42 | 73.0 | 127.7 | 301/549 | 54.83 | 121 | 20 | 30.4 |
| 7bebd48 · P | 20.14 | 72.8 | 107.3 | 674/1422 | 47.4 | 101 | 39 | 30.0 |
| 7bebd48 · Q | 20.13 | 72.0 | 100.2 | 657/1522 | 43.17 | 89 | 29 | 14.3 |
| 7bebd48 · N | 12.21 | 56.5 | 122.8 | 86/653 | 13.17 | 46 | 0 | 17.1 |
| c437fd3 · 80 | 6.22 | 66.9 | 102.0 | 80/285 | 28.07 | 85 | 6 | 0.5 |
| c437fd3 · 100 A | 8.39 | 62.6 | 102.3 | 115/374 | 30.75 | 77 | 9 | 13.2 |
| c437fd3 · 100 B | 5.85 | 65.0 | 88.2 | 33/320 | 10.31 | 48 | 0 | 0.4 |
| c437fd3 · P | 20.11 | 63.7 | 80.4 | 71/1143 | 6.21 | 48 | 6 | 11.6 |
| c437fd3 · Q | 20.1 | 62.6 | 81.7 | 57/1158 | 4.92 | 48 | 2 | 20.6 |
| c437fd3 · N | 12.09 | 72.2 | 133.9 | 39/674 | 5.79 | 38 | 1 | 112.0 |
| 4.1.3 · control final · 80 | 5.49 | 82.3 | 134.0 | 138/408 | 33.82 | 73 | 6 | 0.3 |
| 4.1.3 · control final · 100 A | 7.04 | 79.3 | 108.1 | 184/550 | 33.45 | 65 | 8 | 12.2 |
| 4.1.3 · control final · 100 B | 6.99 | 80.4 | 112.1 | 159/519 | 30.64 | 81 | 6 | 0.2 |
| 4.1.3 · control final · P | 20.11 | 84.0 | 102.4 | 474/1448 | 32.73 | 81 | 21 | 8.8 |
| 4.1.3 · control final · Q | 20.13 | 81.7 | 111.6 | 435/1435 | 30.31 | 81 | 4 | 8.6 |
| 4.1.3 · control final · N | 11.97 | 55.4 | 125.1 | 15/709 | 2.12 | 31 | 0 | 20.9 |
| fde54d4 · 80 | 4.3 | 65.8 | 104.2 | 19/242 | 7.85 | 48 | 0 | 0.5 |
| fde54d4 · 100 A | 4.71 | 59.4 | 95.2 | 16/268 | 5.97 | 44 | 3 | 19.8 |
| fde54d4 · 100 B | 4.74 | 60.8 | 85.3 | 14/271 | 5.17 | 48 | 1 | 0.2 |
| fde54d4 · P | 20.09 | 58.8 | 82.5 | 42/1169 | 3.59 | 44 | 1 | 8.1 |
| fde54d4 · Q | 20.12 | 60.9 | 86.3 | 49/1161 | 4.22 | 48 | 1 | 21.0 |
| fde54d4 · N | 11.99 | 65.0 | 123.9 | 35/672 | 5.21 | 38 | 0 | 10.9 |

P95 corresponde al tiempo de fotograma del histograma de Android. No mide la latencia acústica ni la del primer sonido. CPU usa el cambio en ticks de usuario y sistema del proceso respecto al tiempo de inyección, con 100 % equivalente a un núcleo. PSS se toma al cerrar cada serie. Índice es la actividad conjunta de procesos de indexación de Windows observados en ambos extremos, en porcentaje de un núcleo, incluida la espera de recuperación. No mide toda la carga del equipo. El [registro por serie](RENDIMIENTO.json) contiene el muestreo adicional.

### Primeras series de diagnóstico

Se conserva también la primera comparación con una candidata anterior y la medición durante tareas auxiliares. En las series sin registro de energía no se presupone que el portátil estuviera conectado. En el arranque con 7bebd48 se vio actividad de CompatTelRunner e indexación de Windows. La interrupción ocurrió después de abrir la biblioteca, antes de obtener sus fotogramas. No se rellena ese dato.

| Serie | s | CPU % | PSS MiB | Tardíos / total | % | P95 ms | Subidas lentas | Índice % |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| 4.1.3 · 80 | 6.21 | 86.0 | 139.9 | 142/413 | 34.38 | 93 | 4 | — |
| 4.1.3 · 100 A | 6.98 | 78.8 | 106.5 | 186/516 | 36.05 | 85 | 9 | — |
| 4.1.3 · 100 B | 6.95 | 82.9 | 133.6 | 171/489 | 34.97 | 85 | 7 | — |
| 4.1.3 · P | 20.1 | 84.0 | 111.3 | 439/1442 | 30.44 | 81 | 26 | — |
| 4.1.3 · 10.000 filas | 4.79 | 77.9 | 114.2 | 5/281 | 1.78 | 29 | 0 | — |
| e161051 · 80 | 5.44 | 80.3 | 95.4 | 131/385 | 34.03 | 77 | 11 | — |
| e161051 · 100 A | 6.65 | 78.8 | 105.3 | 152/490 | 31.02 | 85 | 10 | — |
| e161051 · 100 B | 6.52 | 80.4 | 125.7 | 165/490 | 33.67 | 81 | 9 | — |
| e161051 · P | 20.1 | 85.3 | 93.2 | 445/1388 | 32.06 | 81 | 20 | — |
| e161051 · 10.000 filas | 4.91 | 90.8 | 110.9 | 4/293 | 1.37 | 32 | 0 | — |
| 7bebd48 · 80 | 8.22 | 93.3 | 98.5 | 281/496 | 56.65 | 133 | 27 | — |
| 7bebd48 · 100 A | 9.5 | 86.6 | 118.3 | 350/619 | 56.54 | 113 | 29 | — |
| 7bebd48 · 100 B | 9.33 | 85.6 | 112.6 | 347/584 | 59.42 | 129 | 14 | — |
| 7bebd48 · P | 20.15 | 86.5 | 87.8 | 717/1388 | 51.66 | 97 | 37 | — |

### Series en batería, separadas de la comparación principal

| Serie | s | CPU % | PSS MiB | Tardíos / total | % | P95 ms | Subidas lentas | Índice % |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| 4.1.3 · Idle | 5.15 | 60.6 | 100.2 | 22/325 | 6.77 | 32 | 0 | 26.7 |
| 4.1.3 · A | 7.63 | 84.3 | 101.3 | 211/418 | 50.48 | 150 | 16 | 0.6 |
| 4.1.3 · B | 11.16 | 74.6 | 86.2 | 302/541 | 55.82 | 121 | 23 | 17.0 |
| 4.1.3 · C | 10.28 | 71.2 | 101.8 | 294/473 | 62.16 | 133 | 13 | 0.2 |
| 4.1.3 · P | 20.17 | 72.0 | 107.9 | 554/953 | 58.13 | 133 | 25 | 11.3 |
| 4.1.3 · Q | 20.13 | 71.6 | 115.1 | 522/941 | 55.47 | 150 | 35 | 11.9 |
| 4.1.3 · N | 12.56 | 70.1 | 143.7 | 114/642 | 17.76 | 53 | 2 | 10.3 |
| 4.1.3 · S | 5.25 | 71.8 | 108.8 | 51/264 | 19.32 | 48 | 1 | 0.2 |
| b8eee45 · A | 8.87 | 76.4 | 91.8 | 329/481 | 68.4 | 121 | 24 | 17.2 |
| b8eee45 · B | 10.08 | 76.1 | 107.7 | 398/635 | 62.68 | 101 | 20 | 23.2 |
| b8eee45 · C | 9.68 | 76.8 | 77.3 | 368/609 | 60.43 | 113 | 33 | 0.0 |
| b8eee45 · P | 20.16 | 75.3 | 89.0 | 735/1255 | 58.57 | 105 | 44 | 15.6 |
| b8eee45 · Q | 20.16 | 75.8 | 85.7 | 765/1273 | 60.09 | 105 | 46 | 13.8 |
| b8eee45 · N | 12.64 | 66.8 | 101.0 | 132/609 | 21.67 | 53 | 2 | 18.1 |

### Reposo con alimentación externa

| Serie | s | CPU % | PSS MiB | Tardíos / total | % | P95 ms | Subidas lentas | Índice % |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| c437fd3 · Idle | 5.11 | 14.1 | 98.9 | 10/10 | 100.0 | 46 | 0 | 0.1 |
| 4.1.3 · control final · Idle | 5.1 | 42.4 | 103.8 | 17/326 | 5.21 | 30 | 1 | 20.7 |
| fde54d4 · Idle | 5.07 | 14.0 | 95.1 | 11/11 | 100.0 | 18 | 0 | 19.9 |

### Desplazamiento con 10.000 registros

| Serie | s | CPU % | PSS MiB | Tardíos / total | % | P95 ms | Subidas lentas | Índice % |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| 4.1.3 · batería · S | 4.99 | 81.6 | 104.4 | 12/288 | 4.17 | 32 | 1 | 0.4 |
| 4.1.3 · batería · S2 | 4.98 | 76.5 | 112.6 | 6/294 | 2.04 | 32 | 0 | 18.4 |
| fde54d4 · red · S | 5.03 | 81.3 | 110.2 | 26/275 | 9.45 | 42 | 1 | 0.0 |
| fde54d4 · red · S2 | 5.07 | 77.7 | 109.9 | 48/256 | 18.75 | 48 | 0 | 18.4 |
| fde54d4 · batería · S | 5.02 | 88.2 | 121.6 | 16/268 | 5.97 | 34 | 1 | 0.0 |
| fde54d4 · batería · S2 | 5.01 | 75.0 | 117.3 | 9/294 | 3.06 | 32 | 0 | 13.7 |

### Controles y mediciones complementarias

| Serie | s | CPU % | PSS MiB | Tardíos / total | % | P95 ms | Subidas lentas | Índice % |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| b8eee45 · Idle | 5.11 | 54.2 | 101.4 | 13/326 | 3.99 | 32 | 0 | 0.0 |
| b8eee45 · IdleProf | 5.08 | 22.0 | 111.2 | 10/10 | 100.0 | 20 | 0 | 27.0 |
| b8eee45 · Prof | 7.1 | 73.5 | 123.7 | 65/362 | 17.96 | 77 | 2 | 0.1 |
