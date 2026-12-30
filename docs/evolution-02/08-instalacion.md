# 08 · APK y guía de revisión

Versión experimental 4.1.0-sf02, código 44, paquete `com.example.comarleyaetheraudio`. El piloto añade el sufijo de versión `-jni`. Ambos comparten ID y firma debug local de pruebas y se instalan por turnos. Mantener la versión publicada en el teléfono del propietario. No se usó el almacén de producción, no hay actualización pública y no se cambió la rama estable.

|Archivo en apk/|Bytes|SHA-256|
|---|---:|---|
|SoundFlow-4.1.0-sf02-debug.apk|26.386.044|cec6d9b618e3b5fa4705e51af3b0451556387d265f01df4e9d2f6787e506b419|
|SoundFlow-4.1.0-sf02-jni-debug.apk|27.518.621|df29fe9a853f846f37f898d666ec673b8a52ecac43410cc19dc937c5694be1d2|

## Instalación en laboratorio

1. Extraer el ZIP completo y comprobar la huella del archivo elegido con `Get-FileHash -Algorithm SHA256 -LiteralPath .\apk\SoundFlow-4.1.0-sf02-debug.apk`. El manifiesto SHA256SUMS.txt cubre el resto.
2. Crear un emulador aislado o perfil de prueba sin datos del propietario. Elegir la serie con `adb devices` y comprobar que `adb -s SERIAL_DE_PRUEBA shell pm path com.example.comarleyaetheraudio` no devuelve instalación en el perfil previsto.
3. Instalar desde la carpeta extraída con `adb -s SERIAL_DE_PRUEBA install apk/SoundFlow-4.1.0-sf02-debug.apk`. Para el piloto en un emulador vacío, sustituir por el APK jni-debug. Para generar estímulos, usar tonos sintéticos propios y una carpeta Music propia con un archivo LRC del mismo nombre que el MP3.
4. Abrir Perfil → Carpetas. Añadir el árbol que contiene los archivos de prueba y confirmar el acceso. Para no usar los tres servicios opcionales, desactivarlos en Perfil → Ajustes antes de cargar la colección. Para aislamiento total usar un emulador sin conectividad. Escoger presentación desde Perfil → Apariencia.
5. Solo para actualizar una instalación de prueba ya identificada, comparar ID, código e identidad de firma con `apksigner verify --print-certs` sobre los dos archivos. En una instalación existente obtener su APK base por la ruta devuelta por pm path, exclusivamente en el entorno de prueba autorizado. Si la identidad es distinta o incierta, detener esa actualización y usar otro AVD. No desinstalar la copia existente ni borrar su almacenamiento.
6. Si ambos APK pertenecen al mismo ensayo y la firma coincide, `adb -s SERIAL_DE_PRUEBA install -r apk/SoundFlow-4.1.0-sf02-jni-debug.apk`. Para volver a Kotlin basta seleccionar Literal o Aproximada en Buscar. La sustitución entre APK del mismo código requiere firma coincidente. No degradar a 43 sobre datos existentes.

## Construcción y repetición

Trabajar en fuentes. El SDK Android debe proporcionar compile 37 y Build Tools 36.0.0. Usar JDK 17 para la toolchain y JDK compatible con el wrapper para Gradle. La primera ejecución requiere acceso a repositorios oficiales. No crear signing.properties para esta prueba.

```powershell
.\gradlew.bat --no-configuration-cache --no-daemon --max-workers=2 :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug
```

Conservar el APK de desarrollo antes del siguiente paso. Para JNI, instalar Rust 1.101.0 con Clippy, rustfmt, NDK y los targets correspondientes. El script usa el NDK indicado, exige el símbolo JNI y comprueba los segmentos de las cuatro ABI. El directorio generado se crea dentro de app/build. Volver a generarlo después de clean.

```powershell
rustup target add aarch64-linux-android armv7-linux-androideabi i686-linux-android x86_64-linux-android
Push-Location experiments/sf01
cargo fmt --check
cargo clippy --locked --all-targets -- -D warnings
cargo test --locked
Pop-Location
.\experiments\sf01\android.ps1 -Ndk 'C:\ruta\al\android-ndk-r30'
.\gradlew.bat --no-configuration-cache --no-daemon --max-workers=2 -PsfRust=true :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest
```

En Linux, ejecutar `bash experiments/sf02/android.sh` con ANDROID_NDK_HOME antes de Gradle. Para evaluar la suite, instalar app/build/outputs/apk/debug/app-debug.apk y app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk correspondientes a la misma construcción en un emulador de prueba dedicado. Ejecutar `adb -s SERIAL_DE_PRUEBA shell am instrument -w com.example.comarleyaetheraudio.test/androidx.test.runner.AndroidJUnitRunner`. Las pruebas separadas de rendimiento se describen en [búsqueda](04-rust.md). No ejecutar una orden indiscriminada de instalación en todos los dispositivos conectados.

El paquete de fuentes conserva los parches históricos de SF01 solo como referencia. Estos cambios ya están incorporados. Los resultados locales pueden diferir en bytes si cambia la clave de depuración, el entorno o el NDK.
