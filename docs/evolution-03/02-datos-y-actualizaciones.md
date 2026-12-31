# Colección, privacidad y actualización segura

## Conservar el catálogo

Room continúa en esquema 2. No hay DROP, asignación de nuevos identificadores por cambio de versión ni fallback destructivo. Cada referencia del respaldo SFCB v1 identifica una canción por ID y huella de su URI. Antes de insertar se verifican formato, versión, límites, checksum, duplicados, playlists homónimas, colisiones y referencias ausentes. Se comprueba otra vez en transacción al confirmar. Solo se añaden relaciones faltantes. La copia no sustituye permisos, audio, claves, metadatos editados, carpetas, sesión, historial ni ajustes. Estos siguen en el almacenamiento de la instalación. Hacer una copia de colecciones no equivale a tener una copia total de la aplicación.

[Resultado SQLite](evidencia/integridad.json) frente a [referencia](../evolution-02/evidencia/post.json) · el catálogo de ensayo pasó del código 44 al 45 mediante instalación sobre la aplicación existente. Coincidieron la identidad Room, las huellas de canciones, favoritos, playlist, referencias y carpetas. La huella de cada tabla se calculó sobre filas ordenadas con los mismos campos y orden de la referencia. Los ejemplos son sintéticos. Conservar el archivo no implica que Android vuelva a conceder un permiso revocado.

### Copia de colecciones

- En Android 8 y posteriores, elegir una frase única de al menos 12 caracteres. El archivo SFE1 añade una cabecera autenticada de 32 bytes y una etiqueta de 16. Se generan 16 bytes de sal y un nonce de 12 bytes con SecureRandom por documento. Se deriva la clave de 256 bits mediante PBKDF2WithHmacSHA256 con 600.000 iteraciones y se usa AES/GCM/NoPadding. La frase no se serializa ni se pone en saved instance state. Se borra del formulario tras la operación. El runtime puede mantener copias de cadenas en memoria hasta su recolección.
- Volver a leer, comparar, descifrar y validar antes de comunicar éxito. Destino nuevo recomendado. Un proveedor SAF puede crear un archivo vacío o parcial si falla la escritura. Conservar siempre la copia anterior hasta verificar la nueva. No hay recuperación de frases perdidas.
- En Android 7 se conserva la copia SFC sin cifrar con aviso explícito. Para leer SFC anterior en Android 8 o posterior, dejar vacía la frase. Se mantiene el límite de 5 MiB más la envoltura. Una copia sin cifrar requiere almacenamiento privado. El checksum interno detecta daños accidentales y no autentica al autor.
- El traslado entre catálogos independientes queda aplazado. Exigiría que el usuario eligiera las carpetas en el destino, resolver coincidencias mediante contenido, tamaño y duración, mostrar ambiguas y ausentes, realizar simulación y comprobar una transacción reversible en dos dispositivos. Nunca serializar permisos o tokens.
- El historial de escucha continúa siendo voluntario. La sesión guarda solo identificadores de la cola, pista, posición, aleatorio y repetición. Se excluye de la transferencia automática junto con el historial. Un guardado nuevo reemplaza el anterior. La restauración requiere una acción, rechaza la ausencia de cualquier ID y pausa antes de preparar Media3. En aleatorio se conserva el orden fuente y el modo, no la permutación privada ni el estado interno del generador.
- Una instalación sin elección previa mantiene las consultas musicales externas desactivadas. Las opciones de artistas y letras son independientes. Una elección guardada permanece. Las verificaciones de actualización siguen el control independiente de GitHub.

## Contrato de publicación

El cliente consulta [releases/latest](https://api.github.com/repos/arleyjesus/SoundFlow/releases/latest). Descarta borradores y prereleases y exige un único APK compatible en estado uploaded, URL oficial, tamaño razonable y digest SHA-256. Si falla el contrato se conserva el enlace a la página oficial y no se ofrece instalación automática directa. El descargador acota tamaño, redirecciones y espera, verifica dominio, bytes, digest, paquete, versión y conjunto de firmantes. Vuelve a validar justo antes del traspaso a FileProvider y al instalador del sistema. Android pide permiso de origen cuando corresponde y confirmación del usuario. El JSON de app existe como ficha de preparación de versión 45. El cliente no lo consulta como fuente de instalación.

|Canal|Código|Uso|
|---|---:|---|
|4.0.1 oficial|42|Referencia pública con certificado de producción|
|4.0.2 de referencia|43|Comparación técnica local|
|4.1.0 SF02|44|Base de pruebas y PR #1|
|4.1.0 SF03|45|Candidata. Los sufijos debug y pilot identifican laboratorios|

La distribución espera el certificado SHA-256 **31cbd14903f1fb7fe086efe8650d2465fbf7cfb6b9ffeaeef7adf01e1d91419b**, verificado contra el APK público. El archivo de la referencia pública mide 17.640.291 bytes y su SHA-256 es **d7f18c6f47fb519f3d69fab6e13d6924eb6d71974f92c61bf0a616225b186a3e**. Un APK con otro certificado no es una actualización compatible. Las instalaciones experimentales con la misma versión semántica tampoco son destinatarias del actualizador oficial.

### Firma privada y validación final

Se usó el asistente de Android Studio **Generate Signed App Bundle or APK** con la variante release y la identidad que ya recordaba el entorno autorizado. Los [resultados de firma y actualización](06-firma-410.md) corresponden a ese procedimiento. La alternativa por Gradle descrita abajo requiere una configuración local válida.

En una máquina de confianza, usar signing.properties excluido de Git con storeFile relativo a la raíz, keyAlias, storePassword y keyPassword. No enviar este archivo ni almacenes de claves a CI. Solo la opción explícita sfOfficial lee la configuración. Gradle comprueba la huella del certificado antes de permitir la firma. Sin esa opción Release queda sin firmar.

```
.\gradlew.bat --no-configuration-cache --no-daemon -PsfOfficial=true :app:assembleRelease :app:bundleRelease
apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
jarsigner -verify -verbose -certs app/build/outputs/bundle/release/app-release.aab
zipalign -c -P 16 4 app/build/outputs/apk/release/app-release.apk
```

Para repetir el ensayo, calcular las huellas sobre los binarios firmados. Sembrar música de prueba, favoritos, una lista y ajustes en una instalación aislada de 4.0.1. Comparar identificadores, tablas, preferencias y acceso a la carpeta antes y después de actualizar sin desinstalar. El cliente consulta únicamente versiones públicas. Probar en laboratorio el contrato antes de publicar y confirmar el recorrido real tras la aprobación.

**Reversión.** Mantener el borrador sin publicar hasta aprobar los controles. Ante un problema posterior detener la promoción y crear una corrección con un código superior a 45 y el mismo certificado. Evitar desinstalar, bajar de versión o borrar datos. No modificar los activos históricos. Conservar el mapa R8 de cada versión firmada en almacenamiento privado.

Referencias · [firma de Android](https://developer.android.com/studio/publish/app-signing), [JCA en Android](https://developer.android.com/privacy-and-security/cryptography) y [GitHub Releases](https://docs.github.com/en/rest/releases/releases#get-the-latest-release).
