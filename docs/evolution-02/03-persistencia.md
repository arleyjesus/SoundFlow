# 03 · Integridad de la biblioteca

## Evidencia de actualización

El [esquema exportado](../../app/schemas/com.example.comarleyaetheraudio.data.local.MusicDatabase/2.json) identifica la base `soundflow_database`, versión 2 e identidad `8d6f8d1b61feba0557d5222232fd70db`. La exportación inicial fue con Room alfa y la posterior con 2.7.2. No cambian las cinco tablas. Se mantiene el rechazo de apertura incompatible. No se agregó migración destructiva, borrado en actualización ni una segunda base operativa.

En un AVD nuevo API 35 se instaló el APK 4.0.2 debug. Se concedió Music mediante DocumentsUI y se importaron seis MP3 sintéticos. En copia aislada, con la app detenida, se preparó un fixture con favoritos 1 y 2, lista 17, relaciones con 1, 2 y 3 y el título editado de la fila 5. En la primera preparación un WAL del fixture anterior ocultó los cambios. Se archivaron los ficheros de ese ensayo y se comprobó nuevamente la semilla desde la app antigua antes de actualizar. Nunca se manipularon ficheros del dispositivo físico. El tratamiento de un fixture fuera de línea no es un procedimiento de actualización ni una instrucción para usuarios.

Se tomó una instantánea completa de datos de prueba, se instaló mediante `install -r` el primer APK integrado 44 con la misma firma debug y se volvió a abrir. Cada lectura se hizo sobre copia aislada con WAL y comprobación de integridad. Comparar [antes](evidencia/pre.json) y [después](evidencia/post.json).

|Conjunto|Antes|Después|Resultado|
|---|---:|---:|---|
|Canciones y todos sus campos, incluidos ID y título local|6|6|Misma huella de filas|
|Favoritos|2|2|Mismos ID|
|Playlist|1|1|Mismo nombre e ID|
|Vínculos|3|3|Mismos pares|
|Carpetas|1|1|Misma URI. La reproducción y la lectura de LRC se verificaron después.|
|Identidad y SQLite integrity_check|v2 / ok|v2 / ok|Coinciden|
|Fechas de biblioteca|1 archivo|1 archivo|Mismos bytes|
|Preferencias|43|44|En este fixture solo existía notice_installed_version_code. Cambió el byte de versión esperado.|

El ensayo de actualización mide la compilación intermedia previa a la capa visual. Los APK finales conservan el mismo esquema. Los tests separados de apariencia, red, escucha y efectos no acreditan una migración de todos los perfiles reales. No había historial personal, salidas Bluetooth ni perfiles físicos en el fixture. No se infiere compatibilidad de firma con una app instalada de otro origen.

## Uso del respaldo de colecciones

1. En Perfil, abre Ajustes y busca Copia de colecciones. Elige Guardar copia. Selecciona una ubicación privada. Una operación satisfactoria exige relectura idéntica y validación.
2. Para importar, selecciona Revisar copia y el archivo propio. Se lee un máximo de 5 MiB y se informa la cantidad de favoritos, listas y vínculos. Cancelar no escribe.
3. Restaurar vuelve a validar los bytes ya revisados dentro del flujo de restauración, comprueba el catálogo y combina en una transacción. Se evita sustituir listas, borrar favoritas nuevas o duplicar vínculos.
4. Si hay permisos revocados, vuelve a autorizar desde Carpetas. Si cambió el catálogo, conserva el archivo y evita una importación forzada. Un documento parcial de un proveedor que interrumpe la escritura podría quedar en destino. No lo uses como única copia.

### Contrato SFC v1

DataOutputStream en orden de bytes de red. Cabecera SFCB de cuatro bytes, versión entera 1. Cuatro grupos con recuento int32. Cada referencia incluye ID int64 y digest SHA-256 de la URI exacta UTF-8. Siguen favoritos por ID, playlists por ID, nombre UTF modificado y creación en milisegundos, y relaciones por pares de ID. Al final, digest SHA-256 de todo el cuerpo. Los límites son 50.000 referencias, 1.000 listas, 256 caracteres de nombre y 100.000 relaciones. Solo se usan ID existentes de pista. Ante versión desconocida, referencias ausentes, identidad distinta, IDs repetidos, nombre en conflicto, corrupción, truncado o bytes extra se rechaza el archivo.

Los hashes detectan corrupción y cambios de referencia. No autentican autoría, no cifran las listas ni detectan si el proveedor cambió el contenido del mismo documento con el mismo ID. La copia revela nombres y estructura, y sus referencias derivadas podrían correlacionarse. No contiene archivos, rutas en claro, letras, carátulas, tokens de acceso, sesiones, perfiles, historial ni valores de etiquetas. Se recomienda abrir solo copias propias. No se presenta como recuperación integral tras reinstalación.

## Diseño posterior

Para un formato portable, manifestar versión, campos opcionales, recuentos, proveedor y huellas de contenido con consentimiento. Separar catálogo, cambios de metadatos, relaciones y preferencias por sección. Ofrecer historial únicamente por decisión explícita. Usar una biblioteca de cifrado autenticado mantenida, con recuperación entre dispositivos independiente del almacén del teléfono de origen. Nunca serializar permisos ni claves en el archivo.

Primero elegir carpetas de destino y obtener permisos nuevos. Después construir una tabla provisional origen → destino mediante identidad y confirmación de ambigüedades. Simular el plan con recuentos de faltantes, adiciones y conflictos. Guardar un punto de retorno y confirmar la transacción solo tras validarla. Los almacenes externos a Room requieren diario de fases idempotentes, compensación y prueba de caída entre pasos. No prometer una transacción única sobre Room, DataStore y proveedores SAF.

La prueba CollectionBackupTest comprueba que la previsualización no escribe, que un byte alterado y un archivo corto se rechazan, que dos importaciones no duplican datos, que el título editado y otro favorito se conservan y que un nombre nuevo o URI diferente impiden aplicar el plan. Falta inyección de fallo a mitad de escritura, proveedor remoto, falta de espacio y revisión externa de privacidad.
