# Compilación y arquitectura

## Entorno de referencia

Gradle Wrapper 9.7.0, AGP 9.3.1, Kotlin 2.2.10, JDK 21 para Gradle, bytecode Java 17, plataforma Android 37, herramientas 36.0.0, mínimo 24 y objetivo 35. Room 2.7.2. En el equipo de firma se usó NDK r30 (30.0.16248370). CI prepara Java 17 y 21, Rust 1.101.0 y la revisión exacta de [ndk.version](../../soundflow-core/ndk.version). Gradle lee Pkg.Revision de source.properties y rechaza otra versión. La igualdad verificada de DEX y bibliotecas en esta entrega no garantiza reconstrucciones bit a bit en otro entorno.

1. Instalar SDK, NDK, JDK, Python 3 y Rust mediante los proveedores oficiales. Configurar el SDK en Android Studio. Declarar ANDROID_NDK_HOME y, si hace falta, CARGO_HOME, RUSTUP_HOME y SF_PYTHON en el entorno o local.properties privado. El entorno tiene prioridad. En Windows usar barras compatibles con archivos Properties.
2. Desde la raíz del proyecto ejecutar los comandos siguientes. En Windows usar gradlew.bat en lugar de ./gradlew. El código de CI está en [el flujo principal](../../.github/workflows/evolution.yml) y [la regresión Android 7](../../.github/workflows/legacy-android.yml).

```sh
rustup toolchain install 1.101.0 --profile minimal -c rustfmt,clippy
rustup override set 1.101.0
rustup target add aarch64-linux-android armv7-linux-androideabi i686-linux-android x86_64-linux-android
cargo fmt --manifest-path soundflow-core/Cargo.toml --check
cargo clippy --manifest-path soundflow-core/Cargo.toml --locked --all-targets -- -D warnings
cargo test --manifest-path soundflow-core/Cargo.toml --locked
./gradlew --no-configuration-cache :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest
./gradlew --no-configuration-cache :app:lintDebug :app:lintRelease :app:assembleRelease :app:bundleRelease
python3 soundflow-core/check.py app/build/outputs/apk/debug/app-debug.apk
python3 soundflow-core/check.py app/build/outputs/apk/release/app-release-unsigned.apk
python3 soundflow-core/check.py app/build/outputs/bundle/release/app-release.aab
```

Para instrumentar, usar un emulador desechable como en CI. Debug comparte el identificador oficial y usa una firma diferente. Evitar instalarlo en equipos con la aplicación del usuario.

## SoundFlow Core

- Kotlin administra estado Compose, búsqueda, cancelación, medios, Room, DataStore, permisos y acceso a los proveedores de documentos. Se conserva la búsqueda en Kotlin por los resultados de las pruebas ARM anteriores y el coste de cruzar JNI. Se retiraron sfRust, RUST_ENABLED y el puente del piloto del producto normal.
- [Gradle](../../app/build.gradle.kts) ejecuta buildSoundFlowCore y verifyCore antes de compilar. [android.py](../../soundflow-core/android.py) usa Cargo con bloqueo, enlaza para Android 24, comprueba la exportación JNI y la alineación de los segmentos ELF. La ausencia de cualquiera de las cuatro bibliotecas detiene la compilación. [check.py](../../soundflow-core/check.py) inspecciona los paquetes resultantes y rechaza la biblioteca piloto.
- Media3 conserva la reproducción. Para la inspección solicitada por el usuario Android abre la URI local y decodifica un fragmento PCM16 al inicio o desde la mitad. Pasa hasta 16 ventanas del primer canal. La hora efectiva depende del decodificador. La aplicación muestra el tramo real.
- El [núcleo](../../soundflow-core/src/lib.rs) usa RustFFT 6.4.1, ventanas Hann de 2.048 muestras y 32 bandas logarítmicas. Devuelve pico, RMS, frecuencia dominante y magnitudes. La frontera JNI valida entradas y longitud de los arreglos. Los cálculos permanecen separados de la salida de audio. [Diseño y límites del puente](../evolution-03/03-rust-core.md).
- Las cuatro ABI son arm64-v8a, armeabi-v7a, x86 y x86_64. Se mantiene compatibilidad con teléfonos de 32 y 64 bits y con emuladores. Se comprobaron símbolos y alineación en los archivos y ejecución real en emuladores x86. Sin nueva medición ARM física.

## Control de la sesión

Android necesita descubrir el servicio de Media3 para los controles del sistema. El aviso ExportedService sigue visible. [SoundFlowMediaService](../../app/src/main/java/com/example/comarleyaetheraudio/data/player/SoundFlowMediaService.kt) aplica la decisión en onConnect. Solo el mismo UID recibe los comandos de edición de la cola y efectos. Se comprueba el UID también al atender el comando de efectos. Los demás controladores necesitan la confianza de Android y carecen de CHANGE_MEDIA_ITEMS y SET_MEDIA_ITEM. Los clientes externos sin confianza se rechazan. Una aplicación de control sin autorización del sistema puede dejar de conectarse.

[SessionAccessTest](../../app/src/androidTest/java/com/example/comarleyaetheraudio/data/SessionAccessTest.kt) comprueba la política de comandos para los tres tipos de conexión. La prueba de reproducción emplea el APK Release y teclas multimedia del emulador. El emparejamiento y la salida por Bluetooth requieren equipo real.

## Datos durables

La migración explícita de Room comprueba la identidad conocida del esquema 2, añade sortIndex e inicializa el orden desde la secuencia de inserción anterior. No se habilitan migraciones destructivas. El esquema 3 se versiona junto al 2. Las portadas personalizadas se vuelven a codificar en el almacenamiento privado y se escriben de forma atómica.

SessionJournal toma una instantánea al cambiar pista, posición, orden, pausa o modos y cada 15 segundos mientras hay reproducción. Una cola de capacidad limitada conserva el estado más reciente para escritura en E/S. La recuperación automática es voluntaria y empieza en pausa. Si Android mata el proceso antes de la escritura, puede faltar el tramo más reciente. Audio Lab guarda los perfiles A y B y verifica frecuencias, capacidades y rangos antes de aplicar ganancias.

La copia de colecciones sigue vinculada al catálogo de origen. Para hacerla portable se propone un manifiesto versionado cifrado, sin copiar permisos, con reasignación de carpetas por SAF y conciliación previa por archivos equivalentes. Separar coincidencias únicas, ambiguas y ausentes en una vista previa. No inventar correspondencias y confirmar el cambio en una transacción reversible. El procedimiento entre dispositivos queda como investigación, sin activarlo en producción.

## Firma y próxima actualización

Mantener el almacén y el proyecto de recuperación en su ubicación protegida. En Android Studio abrir el proyecto consolidado y elegir **Build → Generate Signed App Bundle or APK**. Seleccionar app, el almacén existente y su alias histórico. Continuar solo cuando el asistente complete ambos campos protegidos. Elegir únicamente release y una salida privada vacía fuera del repositorio. Generar APK y Android App Bundle por separado. El IDE recuerda destinos independientes. La compilación ordinaria de Gradle no sustituye esa firma.

No copiar credenciales a comandos o archivos versionados. Mantener desactivada la caché de configuración para este flujo. Si falla el autocompletado, detener la operación y recuperar acceso con el titular mediante el IDE. Conservar copias protegidas independientes y ensayar recuperación antes de mover el entorno histórico. El uso de una infraestructura de firma dedicada exigiría custodia separada y validación del certificado.

Para una nueva versión reservar un código superior, alinear manifiesto y notas, revisar el cambio, probar en CI y validar actualizaciones aisladas. Comprobar apksigner, aapt2, zipalign -c -P 16 4, jarsigner, bundletool validate y check.py. Comparar DEX, archivos nativos y mapas. Archivar de forma privada el mapa R8 correspondiente a cada versión y publicar únicamente tras la revisión del titular.
