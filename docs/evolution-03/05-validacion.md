# Validación de la candidata 4.1.0 · código 45

**Dictamen.** La candidata se puede revisar en un entorno de pruebas. Mantener la publicación detenida. Las pruebas de actualización firmada, aprobación visual, accesibilidad con lector de pantalla, equipos ARM y seguimiento del bloqueo de arranque continúan abiertas. Ningún ensayo modificó el teléfono del propietario.

## Matriz de ejecución

|Entorno|Resultado|Alcance y evidencia|
|---|---|---|
|JVM Debug|174 aprobadas|[Casos individuales](evidencia/jvm.csv), entre ellos restauración de cola, autenticación del respaldo, comparación de versiones y política de instalación|
|Rust|5 aprobadas en el núcleo de producción|[Pruebas](evidencia/rust.txt), fmt y Clippy. CI también compila y prueba el piloto|
|API 24 x86|82 aprobadas en Linux|[Actions 52899051059](https://github.com/arleyjesus/SoundFlow/actions/runs/52899051059) con la imagen default y Mesa. El emulador local con WHPX no respondió tras aparecer en ADB. Se cambió el entorno sin eliminar casos|
|API 26 x86_64|82 aprobadas|[Serie local](evidencia/final26.txt)|
|API 35 x86_64|82 aprobadas en Debug y 82 en el piloto de CI|[Ejecución local final](evidencia/retest-final35.txt) y [Actions 52899056207](https://github.com/arleyjesus/SoundFlow/actions/runs/52899056207). [Prueba ampliada del piloto](evidencia/retest-pilot35.txt) independiente con 2 casos|
|API 37 x86_64|82 aprobadas|[Ejecución](evidencia/final37.txt) en [páginas de 16 KiB](evidencia/api37.txt)|
|APK optimizado|3 arranques en frío aislados y recorrido manual|[Tiempos](evidencia/r8-starts.txt) de 1.596, 527 y 752 ms en API 35 con biblioteca. Inicio, biblioteca, reproducción, mini, Studio, análisis, rotación y ajuste de Prisma. Las 82 pruebas instrumentadas corresponden a variantes Debug|
|Datos|Integridad SQLite válida|[Seis canciones de ensayo](evidencia/integridad.json) conservadas sobre una instalación de desarrollo del código 44. Comparar con [el estado anterior](../evolution-02/evidencia/post.json). Se verificó la sesión guardada voluntariamente y restaurada en pausa tras matar el proceso|
|Segundo plano|Avance de 3.002 ms|[MediaSession](evidencia/background.txt) pasó de 61.865 a 64.867 ms en PLAYING. No evalúa calidad acústica|
|Accesibilidad y composición|Cobertura parcial|Pruebas de controles y navegación, galería con escala [200 %](capturas/texto200.png), claro, oscuro, OLED, Prisma, opaco y Studio horizontal [arriba](capturas/r8-land.png) y [abajo](capturas/r8-land-bottom.png). Se necesita desplazamiento en horizontal. Faltan TalkBack físico, cortes de pantalla, combinaciones exhaustivas y contraste para cada portada|

### Incidentes y límites

- Se registraron [tres incidencias](evidencia/incidencias.txt). El primer caso de búsqueda falló al actualizar Compose desde otro hilo de prueba. Se cambió el planificador del test a StandardTestDispatcher y se mantuvieron las aserciones de presencia, visibilidad, selección y retirada. La ejecución ampliada agotó la espera de inactividad mientras se compilaba. Al repetir aislada se obtuvieron las 36 muestras sin ampliar tiempos de espera.
- Android informó un ANR de SoundFlowMediaService tras 20 segundos en el primer ensayo optimizado con dos emuladores. El hilo principal esperaba a HardwareRenderer y RenderThread estaba en eglCreateContext y qemu_pipe_read. Es compatible con contención gráfica. No demuestra una causa única. Los tres arranques aislados posteriores funcionaron. Antes de liberar, repetir arranque con traza Perfetto y eventos de servicio en dos equipos físicos, en frío y con carga, y resolver cualquier repetición.
- La versión de ensayo R8 se firmó exclusivamente para el emulador con el certificado de depuración. Las [204 entradas originales](evidencia/r8-qa.txt) coincidieron byte a byte tras descomprimir, además de los tres archivos de la firma de ensayo. Se excluye del paquete. No hay firma de distribución ni actualización oficial acreditada.
- En la galería, seis vistas corresponden a SF02, 35 a incrementos de desarrollo de SF03 y ocho a la compilación R8 de ensayo. Las vistas de recuperación documentan un incremento anterior al ajuste final de márgenes. Las imágenes de la biblioteca y la señal son sintéticas. Las capturas conservan la interfaz nativa.

## Rendimiento de inicio y memoria

Mismo emulador API 35 con catálogo vacío, instalaciones sucesivas de desarrollo, tres pares de arranques con am start -W. TotalTime mediano en ms y una muestra de memoria proporcional en KiB. El estado de caché y el JIT pueden cambiar entre rondas. Los contadores de dibujo de estas pantallas estáticas abarcan solo 4 o 5 cuadros y no permiten juzgar animaciones.

|Referencia|Frío|Caliente|PSS|APK en bytes|
|---|---:|---:|---:|---:|
|[4.0.2 · 43](evidencia/empty43.txt)|7.014|227|128.213|25.908.659|
|[SF02 JNI · 44](evidencia/empty44.txt)|4.861|193|129.514|27.518.621|
|[SF03 Debug · 45](evidencia/empty45.txt)|4.944|233|129.685|28.226.693|

La muestra 44 es finalR.apk de la validación SF02, SHA-256 con prefijo 2141a069. El APK reconstruido entregado en SF02-R tiene el mismo tamaño y distinto contenido DEX, con prefijo 19c17981. No son intercambiables a efectos de trazabilidad. Ver [hashes y tamaños](evidencia/comparacion-apk.csv). La comparación enfrenta configuraciones de desarrollo distintas. El piloto SF03 suma 1.130.777 bytes frente al Debug de SF03. R8 y reducción de recursos dejan el APK sin firma en 5.540.651 bytes y el AAB en 8.352.248.

### Abrir Flow desde el mini

APK R8 de ensayo en API 35, canción en pausa, escala de animaciones 1, tres aperturas consecutivas con Prisma y después tres en opaco. Se reinicia gfxinfo antes de cada apertura y se toman framestats a los dos segundos. Se usa el agregado del proceso, sin sumar otra vez las ventanas. Se estima el primer cuadro de la ventana animada por el primer FrameCompleted de la ventana con más cuadros, desde /proc/uptime antes del comando input tap. Esto incluye el comando y tiene una resolución inicial de 10 ms. El último cuadro registrado aproxima el final de la actividad gráfica.

|Modo|Primer cuadro mediano|Último cuadro mediano|Tardíos|Mediana de p50 por intento|Mediana de p95|
|---|---:|---:|---:|---:|---:|
|Prisma|177 ms|762 ms|13 de 108|24 ms|125 ms|
|Opaco|168 ms|764 ms|10 de 114|23 ms|117 ms|

[Marcas temporales](evidencia/apertura.csv) · [Cuadros](evidencia/frames.csv) · [Prisma](evidencia/gfx-prisma.txt) · [Opaco](evidencia/gfx-opaco.txt). El primer intento con Prisma tuvo siete cuadros tardíos. El orden fijo favorece el calentamiento de la segunda modalidad. La muestra es demasiado pequeña para garantizar equivalencia, ausencia de regresión o 60 fps estables.

Una [segunda serie de CPU](evidencia/cpu.csv) tomó los contadores utime y stime del proceso antes de pulsar y 1,5 segundos después del comando. El reloj tenía 100 ticks por segundo. Ocho aperturas repartidas en cuatro bloques de dos, en orden opaco, Prisma, Prisma, opaco. El trabajo mediano de CPU en la ventana de unos 1,57 s fue 645 ms con Prisma y 640 ms en opaco. El descenso entre 860 y 580 ms a lo largo de la serie supera la diferencia de medianas. Estos contadores incluyen los hilos de la aplicación en el emulador. No miden energía ni el coste total de la GPU.

## Búsqueda a pantalla y cálculo espectral

La [serie del piloto](evidencia/busqueda-pilot35.csv) contiene tamaño, motor, intento desde cero y ms. SearchFlowTest sustituye el contenido de la entrada, espera la fila correcta en Compose, verifica visibilidad y comprueba el ID al pulsarla. Cada celda muestra el primer intento y la mediana de tres repeticiones, en ms. El catálogo contiene acentos, artistas y álbumes repetidos. La consulta literal usa Páramo y la aproximada usa paramu.

|Filas|Literal|Aproximada Kotlin|JNI reutilizando índice|
|---|---:|---:|---:|
|1.000|1.018 / 370|816 / 293|386 / 304|
|10.000|422 / 295|907 / 268|317 / 252|
|50.000|557 / 420|3.543 / 310|358 / 285|

La preparación inicial sigue siendo el mayor coste observado en el catálogo grande. La diferencia entre primeras consultas incluye la construcción compartida del índice y no identifica el tiempo puro de indexación. [Una muestra de memoria](evidencia/mem-piloto.txt) en la ronda literal de 50.000 alcanzó 279.818 KiB PSS para el proceso con instrumentación. No se midió el máximo aislado del índice. Las repeticiones son insuficientes para estimar un p95 de búsqueda fiable.

[Comparación FFT](evidencia/espectro.csv) para 1, 4 y 16 ventanas. Cinco calentamientos y 25 muestras por tamaño y motor, orden alterno, Kotlin radix 2 en Double y RustFFT f32 con JNI, sin decodificación. p50 como mediana, p95 por rango superior. Datos en ns de [26](evidencia/fft26.csv), [35](evidencia/fft35.csv) y [37](evidencia/fft37.csv). En la [repetición final de 35](evidencia/fft-final35.csv), 16 ventanas dieron p50/p95 de 2,93/5,53 ms en Kotlin y 0,51/0,89 ms en Rust. El JIT y la carga del host afectan las magnitudes. La ventaja de este cálculo sirve para decidir el diseño. No se extrapola a decodificación, consumo, calidad audible o al motor de búsqueda.

## Lint, dependencias y distribución

[Debug](evidencia/lint-debug.csv) y [Release](evidencia/lint-release.csv) tienen cero errores y 52 avisos por variante. La base reportaba 62 advertencias y cuatro indicaciones de autoboxing. La ejecución previa con el catálogo de herramientas local llegó a 87 avisos y cuatro indicaciones. La diferencia de catálogos impide atribuir toda la variación al código. Se corrigieron recursos sin usar, nombres duplicados, conversión de URI, modificadores, dimensiones de ventana y autoboxing sin desactivar verificaciones.

|Avisos por variante|Decisión|
|---|---|
|24 UseTomlInstead|Consolidar las coordenadas en el catálogo en una intervención de mantenimiento independiente|
|21 GradleDependency, 2 NewerVersionAvailable y 1 AndroidGradlePluginVersion|Probar versiones por grupos junto con Kotlin, KSP, Compose y validación de esquemas|
|2 UseKtx|El guardado de sesión necesita comprobar el resultado booleano de commit. El helper no lo devuelve|
|1 OldTargetApi|Se mantiene target 35 y compile 37. Validar el siguiente target, sus permisos y los requisitos del canal de publicación antes de distribuir|
|1 ExportedService|La sesión Media3 admite controladores externos. Las órdenes personalizadas se restringen al UID propio. Mantener revisión de permisos y probar mandos externos|

Se inventariaron [195 coordenadas resueltas](evidencia/licencias.csv) en las configuraciones auditadas, [167 de Release](evidencia/releaseRuntimeClasspath.csv) y [cinco declaraciones heredadas](evidencia/pom-padre.csv). El listado de [Cargo](evidencia/rust-release.csv) tiene nueve componentes de terceros incluidos los de construcción. Los textos disponibles están en [avisos](avisos/). Se retiró jaudiotagger del grafo por sus obligaciones de redistribución LGPL y el alcance acotado de uso. Los cambios de título, artista y álbum se guardan en la biblioteca Room. Se retiró el antiguo método de escritura directa de etiquetas de los archivos. El lector local común admite ID3v2.3 y 2.4 y LRC por separado. Las letras incrustadas en otros contenedores de rutas antiguas pueden dejar de aparecer. Probar con archivos autorizados y ampliar formatos antes de prometer paridad. La revisión del inventario y los avisos de terceros tiene que repetirse al firmar.

El análisis estático de [APK](evidencia/unsigned.apk-elf.txt) y [AAB](evidencia/unsigned.aab-elf.txt) cubre cuatro ABI, segmentos ELF alineados a 16 KiB y el símbolo de entrada. [zipalign](evidencia/zipalign.txt) comprobó los APK. Falta instalar splits del AAB firmado y repetir sobre ARM. Automatizar el flujo completo de descarga, interrupción, pérdida de red y confirmación del instalador requiere una versión de ensayo con el certificado histórico y un origen controlado. Las pruebas de política, avisos y cambio local de código no cubren ese recorrido.

Para el siguiente ciclo, añadir pruebas con gestos, auriculares, Bluetooth y llamadas, registrar trazas de CPU y batería física y repetir el protocolo de [actualización sin borrar](02-datos-y-actualizaciones.md). No hay medición válida de autonomía en estos emuladores.
