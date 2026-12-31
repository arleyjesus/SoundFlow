# SoundFlow 4.1.0 · Evolución 03

**Código 45, Android 7 o superior.** El APK y el AAB ya tienen firma de producción. Se comprobó la actualización en un emulador aislado desde la versión pública 4.0.1. La candidata continúa en borrador. Consultar la [adenda de firma y distribución](06-firma-410.md) para los resultados posteriores al PDF.

[Informe visual en PDF](SoundFlow-Evolution-03.pdf) · [Comparador para abrir localmente](index.html) · [Cambios de versión](CHANGELOG.md)

|Documento|Contenido|
|---|---|
|[Prisma 3.0](01-prisma.md)|Identidad, tipografía, materiales, iconos, cuatro estilos y movimiento reducido|
|[Datos y actualización](02-datos-y-actualizaciones.md)|Colecciones cifradas, alcance del respaldo, privacidad, contrato de GitHub, firma y reversión|
|[SoundFlow Rust Core](03-rust-core.md)|Análisis espectral bajo demanda, JNI, portabilidad, bibliotecas evaluadas y ampliaciones|
|[Música local](04-alcance.md)|Recorridos, límites de cada función, siguiente encargo y roadmap hacia 5.0|
|[Validación](05-validacion.md)|Resultados, incidentes, accesibilidad, coste de Prisma, búsqueda y licencias|
|[Archivos de ensayo](evidencia/comparacion-apk.csv)|Tamaños y SHA-256 de las referencias y la candidata|

## Cómo probar

1. Descomprimir la entrega y abrir index.html. Comparar el estilo claro y oscuro de cada reproductor, Prisma y opaco, OLED y el cambio desde SF02. Las 49 imágenes son capturas de Android, seis de ellas de referencia. La aplicación usa Compose.
2. Para probar en un emulador aislado sin SoundFlow instalado, seleccionar **solo** el APK Debug del directorio apk. El piloto usa el mismo paquete y añade la búsqueda JNI. Ambos incluyen el analizador Rust. Usar una segunda instancia vacía si se desea comparar. No instalar sobre una aplicación oficial. Ante un conflicto de firma, detenerse y conservar la instalación existente.
3. Autorizar una carpeta de audio de ensayo, abrir Biblioteca y una pista. Desde Perfil → Apariencia alternar Transparencias, estilo y color. En Studio pulsar Inspector y Analizar fragmento. Con una canción y un LRC local de igual nombre, comprobar la lectura y el salto a una línea.
4. Seleccionar varias canciones para una playlist, modificar la búsqueda, confirmar y comprobar que no se duplican. Mover una canción en la cola, guardar sesión y cerrar el proceso. Recuperarla desde Inicio. Debe quedar en pausa.
5. Probar la copia de colecciones con una frase que se pueda recuperar por separado. Leer la vista previa en el mismo catálogo. Las copias de colecciones no sustituyen a un respaldo completo del teléfono.

## Reproducción de la compilación

La matriz Linux ejecutable está en [evolution.yml](../../.github/workflows/evolution.yml) y [legacy-android.yml](../../.github/workflows/legacy-android.yml). Configurar JDK 17 y 21, SDK Android con plataforma 37 y Build Tools 36.0.0, NDK reciente, Python 3 y Cargo. Definir ANDROID_HOME y ANDROID_NDK_HOME. Si python3 no está en PATH, definir SF_PYTHON con el ejecutable. Desde la raíz del proyecto, en Bash, ejecutar cada variante por separado y archivar sus resultados antes de construir la siguiente.

~~~sh
rustup toolchain install 1.101.0 --profile minimal -c rustfmt,clippy
rustup override set 1.101.0
rustup target add aarch64-linux-android armv7-linux-androideabi i686-linux-android x86_64-linux-android
(cd soundflow-core && cargo fmt --check && cargo clippy --locked --all-targets -- -D warnings && cargo test --locked)
bash gradlew --no-configuration-cache :app:testDebugUnitTest :app:lintDebug :app:lintRelease :app:assembleDebug :app:assembleDebugAndroidTest
bash gradlew --no-configuration-cache :app:assembleRelease :app:bundleRelease
python3 soundflow-core/check.py app/build/outputs/apk/release/app-release-unsigned.apk
python3 soundflow-core/check.py app/build/outputs/bundle/release/app-release.aab
bash experiments/sf02/android.sh
bash gradlew --no-configuration-cache -PsfRust=true :app:assembleDebug :app:assembleDebugAndroidTest
~~~

Para repetir la serie de búsqueda instalar el piloto y su APK de instrumentación en un emulador de ensayo. Fijar ANDROID_SERIAL exclusivamente a ese emulador. El comando es el siguiente.

~~~sh
adb -s "$ANDROID_SERIAL" shell am instrument -w -e sf02Large true -e class com.example.comarleyaetheraudio.presentation.SearchFlowTest com.example.comarleyaetheraudio.test/androidx.test.runner.AndroidJUnitRunner
adb -s "$ANDROID_SERIAL" logcat -d -v raw -s SF02BENCH:I
~~~

El código fuente se puede reconstruir siguiendo estas tareas. No se comprobó reproducibilidad binaria bit a bit entre máquinas. Los certificados Debug, versiones de herramientas y marcas de construcción pueden variar. La distribución requiere la [validación del certificado y del instalador](02-datos-y-actualizaciones.md).

## Trazabilidad

Se mantiene [PR #1](https://github.com/arleyjesus/SoundFlow/pull/1) hacia evolution/soundflow-next. El [PR #2](https://github.com/arleyjesus/SoundFlow/pull/2) parte de [7166cac](https://github.com/arleyjesus/SoundFlow/commit/7166cac) y apunta a evolution/sf02-foundation. Así se puede revisar solo la diferencia de SF03. Resolver primero el destino del #1 y después reorientar o integrar el #2 con revisión expresa del propietario y CI del nuevo destino. Ningún PR se fusionó automáticamente.

- [6f25a42](https://github.com/arleyjesus/SoundFlow/commit/6f25a42) integra RustFFT, compilación híbrida y R8.
- [701b9fb](https://github.com/arleyjesus/SoundFlow/commit/701b9fb) introduce Prisma, identidad y curva del ecualizador.
- [cc1d877](https://github.com/arleyjesus/SoundFlow/commit/cc1d877) protege copias, consultas y actualizaciones.
- [5db88b7](https://github.com/arleyjesus/SoundFlow/commit/5db88b7) incorpora índice, filtros y selector de playlists.
- [2d08fcb](https://github.com/arleyjesus/SoundFlow/commit/2d08fcb) integra los cuatro estilos, letras, cola y sesión.
- [511e7ce](https://github.com/arleyjesus/SoundFlow/commit/511e7ce) comprueba la lectura del respaldo antes de confirmar.
- [2ee4831](https://github.com/arleyjesus/SoundFlow/commit/2ee4831) estabiliza la prueba de Compose y ajusta recursos y ventanas. Este es el código de aplicación del borrador privado v4.1.0.
- [9257239](https://github.com/arleyjesus/SoundFlow/commit/9257239) añade la ejecución independiente de Android 7.

El borrador de GitHub contiene un único APK universal de producción, SHA256SUMS.txt y avisos de terceros. El AAB permanece en la entrega privada. El paquete inicial con Debug, piloto y binarios sin firmar queda como referencia de la etapa anterior. Permanecen abiertas las comprobaciones físicas, la aprobación visual y la revisión de distribución.
