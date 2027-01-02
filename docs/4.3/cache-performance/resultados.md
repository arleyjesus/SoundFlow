# Desplazamiento y carátulas · medición de SF-43-A

## Resultado en la app firmada

Dos ejecuciones en corriente, el mismo AVD x86_64 API 35 temporal, 1220 × 2712 a 500 dpi, GPU del host, tres CPU virtuales, sin audio físico. La referencia es el APK público 4.2.0 y el cambio es el Release 4.3.0 con DSP inicialmente desactivado. Las dos sesiones nacen del mismo estado de seis archivos MP3 sintéticos con portadas distintas. Se añaden referencias progresivamente mediante SQL. Hay hasta 50.000 **registros**, no 50.000 carpetas o pistas independientes. Se desplaza una ventana en ambos sentidos, sin recorrer la lista entera.

**Los fotogramas tardíos pasaron de 498/3434 (14,5 %) a 93/3849 (2,4 %)** al sumar las doce ventanas de desplazamiento. La mediana de sus P95 pasó de 48 a 26,5 ms. El recuento de archivos tras la última reapertura pasó de 185 (3332 KiB) a 13 (248 KiB, seis heredados y siete nuevos). La operación no borra los JPEG anteriores al actualizar. No puede extrapolarse esta deduplicación a una biblioteca de originales únicos.

Los valores indican 4.2 → 4.3. cold significa primera pasada con el proceso recién iniciado para ese tamaño, sin vaciar el directorio. warm repite en el mismo proceso. reopen reinicia el proceso y conserva disco. En las tres fases se espera a que se abra la pestaña. P50/P95/P99 proceden de gfxinfo. CPU en porcentaje de un núcleo a partir de ticks del proceso. PSS en KiB al final de la pasada. syscr cuenta operaciones de lectura de todo el proceso.

| Filas | Fase | P50/P95/P99 ms | Tardíos | CPU % | PSS KiB | syscr |
|---:|---|---|---:|---:|---:|---:|
| 100 | cold | 30/48/53 → 17/27/31 | 30 → 7 | 66.3 → 53.5 | 92548 → 85131 | 19407 → 9706 |
| 100 | warm | 28/44/48 → 17/18/19 | 28 → 5 | 50.3 → 45.7 | 93992 → 88050 | 21977 → 9417 |
| 100 | reopen | 29/42/48 → 17/28/32 | 31 → 7 | 54.3 → 51.8 | 96615 → 87368 | 23149 → 9667 |
| 1000 | cold | 30/65/101 → 17/26/32 | 61 → 6 | 72.0 → 54.2 | 93485 → 86712 | 18821 → 10857 |
| 1000 | warm | 29/48/65 → 17/24/27 | 37 → 6 | 48.9 → 46.2 | 96861 → 89636 | 19972 → 9531 |
| 1000 | reopen | 30/48/65 → 23/30/32 | 36 → 7 | 61.0 → 50.9 | 99546 → 99388 | 21170 → 10016 |
| 10000 | cold | 31/57/81 → 18/31/44 | 66 → 13 | 66.1 → 52.3 | 115390 → 110589 | 22042 → 9944 |
| 10000 | warm | 29/53/77 → 17/18/22 | 40 → 10 | 56.2 → 46.1 | 121430 → 108599 | 27684 → 8991 |
| 10000 | reopen | 34/117/150 → 17/26/30 | 67 → 8 | 65.4 → 50.9 | 123331 → 102277 | 60794 → 10053 |
| 50000 | cold | 32/57/85 → 18/31/38 | 56 → 9 | 62.8 → 56.4 | 173158 → 169816 | 29867 → 11459 |
| 50000 | warm | 25/46/61 → 17/19/34 | 26 → 8 | 51.2 → 45.6 | 158680 → 144842 | 27211 → 10476 |
| 50000 | reopen | 27/46/65 → 17/31/34 | 20 → 7 | 72.6 → 53.1 | 151652 → 172833 | 27648 → 11225 |

[36 ventanas sin filtrar](render.csv) incluye además la serie de 4.2 en batería, con 645/3386 tardíos. Se repitió al cambiar la alimentación. Una sola pasada por celda limita la atribución de diferencias pequeñas. No se descartó el P95 de 117 ms en la reapertura de 10.000 de 4.2. Tampoco se oculta el incremento de PSS de 151.652 a 172.833 KiB al reabrir 50.000. La mediana de PSS entre ventanas sí bajó de 107.468 a 100.833 KiB. No se midió fuga ni ahorro de batería. rchar y syscr incluyen otras lecturas y no equivalen a accesos SAF.

## Aislamiento de la causa

Se probó el composable CoverImage sin transición en dos APK Debug, con un único APK de instrumentación. Se montaron y desmontaron 18 filas de 52 dp, 18 identificadores y seis MP3 privados locales por ensayo. La revisión es idéntica para cada terna de referencias. EventListener cuenta inicios del decodificador Coil y resultados MEMORY_CACHE. El tiempo incluye composición, espera del arnés y entrega del modelo correcto por el cargador, sin medir el encendido físico de píxeles. El contador de GC corresponde al proceso. Los JPEG distintos representan extracciones completadas y persistidas desde un directorio vacío. No cuentan aperturas fallidas ni intentos cancelados del proveedor.

| Build | Pasada | RAM / fallos | Decodificaciones Coil | JPEG acumulados | GC | Mediana inferior / máximo ms |
|---|---|---:|---:|---:|---:|---:|
| 4.2 | Inicial | 0 / 18 | 18 | 18 | 1 | 241,94 / 901,38 |
| 4.3 | Inicial | 12 / 6 | 6 | 6 | 0 | 30,82 / 624,03 |
| 4.2 | Repetición | 0 / 18 | 18 | 18 | 0 | 182,62 / 218,67 |
| 4.3 | Repetición | 18 / 0 | 0 | 6 | 0 | 24,25 / 31,68 |
| 4.2 | Tras vaciar RAM de Coil | 0 / 18 | 18 | 18 | 1 | 164,55 / 359,43 |
| 4.3 | Tras vaciar RAM de Coil | 12 / 6 | 6 | 6 | 0 | 22,08 / 49,89 |

Al enviar RUNNING_CRITICAL a 4.3 en la lista de 50.000 y volver a desplazar, el PID permaneció igual, las portadas siguieron visibles, el directorio seguía en 248 KiB y no hubo incidentes registrados. La señal enviada no demuestra cuánta memoria reclamó Android.

## Reproducción controlada

- [laboratorio.py](laboratorio.py) y [fixture SQL](laboratorio.sql) solo para el emulador desechable SFSign35 iniciado con -read-only, puerto 5576, acceso root en la imagen de prueba y seis tonos de laboratorio autorizados en Music/SF_tonos. Nunca apuntar a un teléfono ni a una instalación real. El host debe comprobar el proceso temporal, AVD, puerto y ruta antes de definir ADB y SF_DISPOSABLE=SFSign35-read-only.
- En Windows con Pillow, ejecutar desde una carpeta de datos independiente por pasada, tras instalar la versión correcta y dejar en pausa el minirreproductor de Inicio. Argumentos de laboratorio.py para 4.2, `base music 100,6 1000,100 10000,1000 50000,10000`. Usar final en lugar de base en 4.3. Se exigen seis canciones iniciales. No reutilizar el estado modificado por SQL entre builds.
- [ArtworkProbe.kt](ArtworkProbe.kt) es un ensayo opcional de laboratorio. Copiar temporalmente al paquete data de androidTest en la rama 4.3 y compilar assembleDebugAndroidTest. Usar los APK Debug correspondientes con datos desechables vacíos y seis MP3 con portadas en cache/sf43-0.mp3 a cache/sf43-5.mp3 dentro de la app. Ejecutar solo ArtworkProbe#scroll en cada uno. El ensayo pressure, incorporado después de la comparación, requiere 4.3 con otro directorio vacío. No se incluye esta sonda en las 118 pruebas ordinarias.

## Cuota y limpieza

ArtworkProbe#pressure pasó en la compilación Debug, en un directorio privado vacío del emulador. Se usó un fichero disperso de 128 MiB más un byte bajo un nombre de miniatura antigua junto a otro de nombre ajeno. El escritor retiró el antiguo, creó el JPEG y, tras la limpieza, conservó el archivo ajeno y el MP3. Se pudo regenerar la portada. Es una prueba de presión sobre la cuota lógica. No se llenó el almacenamiento del dispositivo.

En Release se usó el control de Ajustes con música en marcha. El indicador de miniaturas pasó de 135 kB a 0 B. Al volver a Inicio se observaron seis canciones, un favorito, la lista Horizonte y cinco miniaturas regeneradas. El reproductor seguía activo. No es una comparación exhaustiva de la base de datos.

![Biblioteca después del aviso de presión](../dsp-foundation/capturas/pressure.webp)

| Antes | Después | Vuelta a Inicio |
|---|---|---|
| ![Caché de portadas](../dsp-foundation/capturas/cacheView.webp) | ![Miniaturas limpiadas](../dsp-foundation/capturas/cacheClear.webp) | ![Carátulas regeneradas](../dsp-foundation/capturas/cacheReg.webp) |
