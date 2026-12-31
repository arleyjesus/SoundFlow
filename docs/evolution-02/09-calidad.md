# 09 · Qué se verificó y cómo repetirlo

[Compilaciones y huellas](08-instalacion.md) · [Informe de la referencia](../evolution-01/07-calidad.md) · [Revisión en GitHub](https://github.com/arleyjesus/SoundFlow/pull/1)

## Resultado comparado

|Prueba|Referencia 4.0.2 de SF01|SF02|
|---|---|---|
|Compilación|Versión 43 debug|[Dos APK 44](evidencia/reconstruccion.txt), [misma firma de laboratorio](evidencia/firmas.txt) que la referencia|
|JVM|164 correctas|[170 correctas](evidencia/jvm-clean.csv), sin exclusiones de casos descubiertos. Incluye la prueba de plantilla.|
|Lint debug|1 error, 87 avisos y 4 sugerencias|[0 errores, 62 avisos y 4 sugerencias](evidencia/lint.csv). Sin baseline para silenciar el error.|
|Instrumentación API 26 x86_64|Sin ensayo anterior comparable|[77 de 77 en Kotlin](evidencia/clean26.txt). getconf no disponible para registrar tamaño de página.|
|Instrumentación API 35 x86_64, 4 KiB|56 de 60 en el original, 74 de 74 tras experimentos|[77 de 77 con JNI](evidencia/clean35.txt)|
|Instrumentación API 37 x86_64, 16 KiB|27 de 60 en el original, 74 de 74 tras experimentos|[77 de 77 con JNI](evidencia/clean37.txt)|
|Rust|4 pruebas del laboratorio|[4 correctas y 4 ABI](evidencia/rust.txt), formato y Clippy estricto. [Rendimiento integrado](04-rust.md)|
|Interfaz web|Tres conceptos en cinco vistas|[90 combinaciones](evidencia/prototypes.json) en dos anchos, tres tonos y quince destinos, con los tres diseños disponibles|
|Actualización y respaldo|42 → 43 en laboratorio|[43 → 44 y detalle del fixture](03-persistencia.md). Prueba de integridad, exportación, rechazo de conflictos y combinación repetida.|

Las tres ejecuciones de instrumentación repiten la misma suite sobre equipos diferentes. La inicialización original impedía descubrir 15 métodos. El salto de 60 a 74 incluye el reemplazo del fallo de inicialización por las 15 pruebas. Los tres casos nuevos cubren la búsqueda, vaciar favoritos y el respaldo. El contador incluye la comprobación básica del paquete. Las muestras grandes de búsqueda se ejecutaron aparte.

Los archivos suite26, suite35 y suite37 conservan la primera pasada integrada. Los registros verified corresponden a las compilaciones incrementales después de corregir la superposición en playlist, la superficie de filtros y el margen horizontal. Las repeticiones clean se ejecutaron con los nuevos APK compilados en directorios sin salidas previas. Las tres pasadas conservan el mismo código de aplicación intervenido en esas correcciones. pre35 recoge una ejecución intermedia de 75 y ui35 la pasada específica de búsqueda. La comparación de bytes de Room y los tiempos del índice tienen sus propias condiciones documentadas. No sumar las diferentes pasadas como cobertura adicional.

## Cadena de compilación de EVOLUTION-02-R

La entrega anterior se identificó como 8f32d04. Se verificó su ZIP con SHA-256 a4be2bab82a24d9f404880a166dba918553b6d8857a6c0fb784df415473602b0 antes de actualizarlo. Quedaban dos archivos preparados, el flujo de Actions y este informe. Se consolidaron en [f68ede4](https://github.com/arleyjesus/SoundFlow/commit/f68ede453258cab7783ac67210dd73afcd5375ba). El último cambio en la aplicación es [5cf0fd6](https://github.com/arleyjesus/SoundFlow/commit/5cf0fd6).

La reconstrucción partió de un archivo Git de f68ede4 con app, experiments, wrapper, catálogo y ficheros Gradle. El ZIP nuevo incluye estas entradas. Se cotejaron por contenido contra el archivo de construcción y se registró el commit de documentación en VERSION.txt. Se generaron de nuevo las bibliotecas Rust con Cargo bloqueado y NDK r30. En cada directorio se ensambló primero el APK Kotlin y después el piloto, ambos con sus APK de prueba, en modo offline y sin almacén de publicación.

La comparación de los ZIP de aplicación contra los incrementales reveló ocho DEX distintos en Kotlin y seis en el piloto. Los demás archivos internos coincidieron, incluidas las bibliotecas nativas. Las diferencias de código se observaron, por ejemplo, en las comprobaciones de cambios del Composer de ArtistPortraitKt. Esto impide presentar los incrementales como reproducibles a partir de un árbol limpio. No se determinó el mecanismo exacto de la divergencia. Se conservaron sus [registros originales](evidencia/build.txt) y se sustituyeron los dos APK en la entrega. Las únicas huellas vigentes son las de [instalación](08-instalacion.md). El cambio no modifica la numeración interna ni el certificado debug, por lo que es importante comparar las huellas.

[Validación de las dos reconstrucciones](evidencia/reconstruccion.txt) · [Registro de ABI](evidencia/rust.txt) · [JVM de la reconstrucción](evidencia/jvm-clean.csv)

## Correcciones y pruebas de regresión

|Hallazgo|Intervención y comprobación|
|---|---|
|Estado creado en cada recomposición de EqualizerBars|Se conserva con remember el estado de las tres barras estáticas. Lint ya no detecta UnrememberedMutableState.|
|Carpetas sin inicializar|La preparación JUnit devuelve Unit. FolderIntegrityTest ejecuta sus 15 métodos, incluidos reimportación y escaneo incompleto.|
|Selector de menú ambiguo|Concuerda con la descripción de accesibilidad y mantiene el ID del antecesor. Se usa el mismo título en dos filas para que elegir la equivocada sea un fallo observable.|
|Aviso de carga|Con reloj controlado se exige ausencia a 200 ms y presencia a 500 ms. El umbral de la aplicación sigue en 450 ms.|
|Incompatibilidad de Espresso y API 37|Se alinearon Espresso, concurrent-futures de depuración y las dependencias Compose. Se ejecutó el conjunto en tres API, sin ignorar casos de UI.|
|Inicio abría toda la biblioteca desde Favoritos|El recuento y las filas se derivan de los ID vigentes. La acción usa esa colección para iniciar la cola. Quitar una selección actualiza el estado de la biblioteca. La prueba favoritesRemoveAndEmpty pulsa el corazón de la última canción, exige que desaparezca la fila y comprueba el mensaje vacío. Queda por ejercitar el retiro de la última fila con lector de pantalla.|
|Letras de documentos|Búsqueda de LRC en árbol concedido y lectura acotada de USLT y SYLT en ID3v2.3 y 2.4. Las pruebas de tramas sintéticas no cubren todas las codificaciones ni formatos. La prueba de pantalla usa LRC.|
|Compatibilidad de plataforma|Guardas para frecuencia de muestreo y permiso del instalador según API. Las pruebas en 26 cubren arranque y uso de la suite. Falta instalación interactiva de actualizaciones y API 24.|
|Lectura y navegación|Se corrigieron contraste de acento, etiquetas, ordenación con texto grande, selector de progreso e interferencia del sistema en horizontal. El menú de búsqueda ahora se separa del contenido inferior.|
|Resultado falso al medir búsqueda|El texto de entrada contenía la consulta. Se descartó esa medición. La prueba actual exige una fila visible con artista, la pulsa y verifica el ID.|

## Recorrido real en Android 35

Las 42 capturas proceden de ADB. La colección usa seis MP3 sintéticos, portadas propias y letra de prueba. La captura se hizo durante varias iteraciones de 44. Los números conservan el orden del trabajo y omiten intentos fallidos o duplicados. Las últimas cinco muestran la comprobación tras los ajustes visuales finales con el piloto incremental. La [comparación adicional de doce capturas](estilos/index.html) corresponde al piloto reconstruido para esta entrega.

1. [Inicio](capturas/01-inicio.png) → [Colecciones](capturas/02-colecciones.png) → [Favoritos](capturas/03-favoritos.png). Había dos favoritos entre seis pistas. Se pudo arrancar desde la colección y abrir el [minirreproductor](capturas/04-mini.png).
2. [Flow](capturas/05-flow.png) → [letra](capturas/06-lrc.png) → [avance](capturas/07-avance.png) → [cola](capturas/08-cola.png) → [otra pista](capturas/09-otra.png). Con la app en segundo plano, MediaSession siguió en PLAYING y pasó de 18.302 a 21.319 ms en [dos observaciones](evidencia/segundo-plano.txt). Esto verifica progreso de sesión durante el intervalo.
3. [Menú](capturas/10-menu.png) → [inspector](capturas/11-inspector.png) → [Biblioteca](capturas/12-biblioteca.png) → [Artistas](capturas/13-artistas.png) → [Playlists](capturas/14-playlists.png) → [Álbumes](capturas/15-albumes.png) → [detalle](capturas/16-album.png). Se comparó la información de archivo con el catálogo de prueba.
4. [Perfil](capturas/21-perfil.png) → [claro](capturas/22-claro.png) → [Inicio](capturas/23-inicio-claro.png) → [reproductor](capturas/24-player-claro.png). Desde [estilos](capturas/25-estilos.png) se pasó a [Hi-Fi](capturas/26-hifi.png) y [Studio](capturas/27-studio.png). También se abrió [Apariencia](capturas/28-apariencia.png), [OLED](capturas/29-oled.png) y [ecualizador](capturas/30-eq.png).
5. [Ajustes](capturas/32-ajustes.png) → [privacidad](capturas/33-privacidad.png) → [documento](capturas/34-exportar.png) → [exportación](capturas/35-exportado.png). Al quitar un favorito y desactivar las opciones de red, la [letra local](capturas/36-sin-red.png) siguió disponible. Tras revisar y [restaurar](capturas/38-restaurado.png), [volvió el favorito](capturas/39-restaurada.png).
6. [Texto grande](capturas/40-fuente.png) y [Biblioteca al 200 %](capturas/41-fuente.png) → [pantalla pequeña](capturas/43-pequena.png). Se habilita desplazamiento cuando las pestañas no caben. Algunos títulos largos siguen con elipsis.
7. [Listas](capturas/44-listas.png) → [estilo](capturas/45-estilo.png) → [playlist sin solapamiento](capturas/46-playlist.png) → [reproducción desde la lista](capturas/47-escucha.png). La [búsqueda JNI](capturas/48-busqueda.png) encontró Luz de páramo con el error «paramu». En [horizontal](capturas/49-horizontal.png) se volvió a comprobar la separación del botón Siguiente respecto a la barra del sistema.

## Límites y controles que merecen seguimiento

- El valor heredado de setCrossfadeDuration carece de consumidor para mezclar pistas. No hay control nuevo que lo anuncie. El fundido al pausar es independiente. La onda de actividad tampoco mide PCM.
- Smart DJ aplica reglas. Los grupos de duplicados son candidatos. El inspector evita deducir la salida del DAC desde la cabecera y el editor visible guarda en Room. Falta validar las bandas disponibles por proveedor de efectos. No se verificó escritura de etiquetas en el archivo.
- La batería, la continuidad entre pistas, la escucha humana, TalkBack físico, Bluetooth, USB DAC, Android Auto, firmas de terceros, revocación de un proveedor remoto, muerte de proceso y restauración de sesión completa quedan fuera de la acreditación. No se sustituyó el motor Media3.
- Los ensayos físicos se limitaron al núcleo de búsqueda con entradas generadas. No se instaló ningún APK sobre la aplicación del propietario. Las animaciones del sistema estaban desactivadas en los emuladores de pruebas. Falta evaluar el ritmo de las transiciones en uso normal.

## GitHub Actions · validación de f68ede4

|Ejecución remota|Resultado comprobado|Extracto del registro|
|---|---|---|
|[Rama de evolución](https://github.com/arleyjesus/SoundFlow/actions/runs/52778064411)|Android y Rust correctos. API 35 completó las 77 pruebas y el inspector.|[Rama](evidencia/actions-52778064411.txt)|
|[PR 1 hacia la rama de evolución anterior](https://github.com/arleyjesus/SoundFlow/actions/runs/52778072766)|Android y Rust correctos. Segunda ejecución de las 77 pruebas en API 35.|[Borrador](evidencia/actions-52778072766.txt)|

Ambos registros identifican el renderizador de software llvmpipe, la finalización de playerMenuInspectsTheSelectedSongOnlyOnRequest y el resultado de 77 casos. La comparación contra el [fallo anterior](https://github.com/arleyjesus/SoundFlow/actions/runs/52775474839) respalda una incompatibilidad gráfica en el entorno remoto. También hubo mensajes de ColorBuffer en un emulador local que terminó correctamente, por lo que el texto de ese aviso por sí solo resulta insuficiente para atribuir la causa. El nuevo flujo conserva todas las aserciones, el mínimo de 77 pruebas y el fallo ante salida inesperada. Las compilaciones de CI tienen su propio entorno y firma de depuración efímera. Los hashes de descarga corresponden a los APK locales.

## Automatización

El [flujo de GitHub](https://github.com/arleyjesus/SoundFlow/actions/workflows/evolution.yml) compila y ejecuta JVM, comprueba esquema, Lint, Rust, símbolos y alineación, instala el piloto en un emulador efímero de API 35 y exige el cierre satisfactorio de AndroidJUnitRunner. Los primeros intentos detectaron una comilla incompleta, problemas de ruta de AVD y desconexión del emulador con errores de ColorBuffer. Se corrigieron la comprobación y las rutas de SDK. Reducir la resolución y detener Gradle antes del arranque no bastó para evitar la desconexión en todos los trabajos. El ensayo de [cuatro grupos](https://developer.android.com/reference/androidx/test/runner/AndroidJUnitRunner) volvió a perder el emulador en PlaybackControlsTest, esta vez en el primer grupo. Se aisló la ruta de inspección del reproductor expandido. No se demostró la causa exacta del cierre del proceso nativo. El flujo cambió el [renderizador del emulador](https://developer.android.com/studio/run/emulator-acceleration) por Mesa llvmpipe en una pantalla virtual X11. Vuelve a ejecutar la suite completa en un solo proceso, exige cierre correcto y al menos 77 pruebas y añade diagnóstico del runner. Consultar el estado por commit en el [PR](https://github.com/arleyjesus/SoundFlow/pull/1/checks). Los resultados de la tabla superior se obtuvieron localmente. Para reproducirlos, seguir [la guía](08-instalacion.md) en emuladores aislados.
