# 08 · APK y guía de revisión

Versión experimental 4.1.0-sf02, código 44, paquete `com.example.comarleyaetheraudio`. El piloto añade el sufijo de versión `-jni`. Ambos comparten ID y firma debug local de pruebas y se instalan por turnos. Mantener la versión publicada en el teléfono del propietario. No se usó el almacén de producción, no hay actualización pública y no se cambió la rama estable.

|Archivo en apk/|Bytes|SHA-256|
|---|---:|---|
|SoundFlow-4.1.0-sf02-debug.apk|26.386.044|9bbb8789f788390aec0ea99ce63f2763229a9b9f48626329be0078c8eeefaf13|
|SoundFlow-4.1.0-sf02-jni-debug.apk|27.518.621|19c17981d439c811ff6f03332ebb9e5f418178c5f6e38fa9de4dbf44d62f10b9|

## Identidad comprobada en la reanudación

El certificado público Android Debug (C=US, O=Android, CN=Android Debug) tiene la huella SHA-256 `159fa6ca3fbe495c75851850e1b0a9930aa9149f2aa67801f7967c60249612b6`. Se verificó el esquema de firma APK v2 en las dos compilaciones. La referencia debug 4.0.2 del laboratorio tiene la misma huella. No se inspeccionó la firma de la instalación del propietario.

Los dos manifiestos declaran mínimo 24, objetivo 35 y compilación con 37. Ambos paquetes contienen bibliotecas de AndroidX para arm64-v8a, armeabi-v7a, x86 y x86_64. Solo el piloto añade libsflab.so para esas cuatro ABI. Comprobar [Kotlin](evidencia/badging-false.txt) y [JNI](evidencia/badging-true.txt). La alineación de los ZIP se comprobó con zipalign -c -P 16 -v 4. Las tablas de carga y símbolos del puente se verificaron con el NDK r30. Se mantienen pendientes las ABI físicas indicadas en [búsqueda](04-rust.md).

## Instalación en laboratorio

1. Extraer el ZIP completo y comprobar la huella del archivo elegido con `Get-FileHash -Algorithm SHA256 -LiteralPath .\apk\SoundFlow-4.1.0-sf02-debug.apk`. El manifiesto SHA256SUMS.txt cubre el resto.
2. Crear un emulador aislado o perfil de prueba sin datos del propietario. Elegir la serie con `adb devices` y comprobar que `adb -s SERIAL_DE_PRUEBA shell pm path com.example.comarleyaetheraudio` no devuelve instalación en el perfil previsto.
3. Instalar desde la carpeta extraída con `adb -s SERIAL_DE_PRUEBA install apk/SoundFlow-4.1.0-sf02-debug.apk`. Para el piloto en un emulador vacío, sustituir por el APK jni-debug. Para generar estímulos, usar tonos sintéticos propios y una carpeta Music propia con un archivo LRC del mismo nombre que el MP3.
4. Abrir Perfil → Carpetas. Añadir el árbol que contiene los archivos de prueba y confirmar el acceso. Para no usar los tres servicios opcionales, desactivarlos en Perfil → Ajustes antes de cargar la colección. Para aislamiento total usar un emulador sin conectividad. Escoger presentación desde Perfil → Apariencia.
5. Solo para actualizar una instalación de prueba ya identificada, comparar ID, código e identidad de firma con `apksigner verify --print-certs` sobre los dos archivos. En una instalación existente obtener su APK base por la ruta devuelta por pm path, exclusivamente en el entorno de prueba autorizado. Si la identidad es distinta o incierta, detener esa actualización y usar otro AVD. No desinstalar la copia existente ni borrar su almacenamiento.
6. Si ambos APK pertenecen al mismo ensayo y la firma coincide, `adb -s SERIAL_DE_PRUEBA install -r apk/SoundFlow-4.1.0-sf02-jni-debug.apk`. Para volver a Kotlin basta seleccionar Literal o Aproximada en Buscar. La sustitución entre APK del mismo código requiere firma coincidente. No degradar a 43 sobre datos existentes.

## Construcción y repetición

Trabajar en fuentes. Para repetir la comprobación de procedencia, extraer el ZIP en dos ubicaciones sin salidas Gradle previas y mantener las versiones de herramientas y la misma identidad de depuración. En esta reanudación se compiló sin conexión con la caché ya preparada. Se ejecutó primero el script nativo, después assembleDebug y assembleDebugAndroidTest con -PsfRust=false y por último las mismas dos tareas con -PsfRust=true. Se preservó cada pareja antes de cambiar de variante. Los informes JVM y Lint se generaron en una ejecución separada. Ver el [cotejo de los cuatro APK](evidencia/reconstruccion.txt). El SDK Android debe proporcionar compile 37 y Build Tools 36.0.0. Usar JDK 17 para la toolchain y JDK compatible con el wrapper para Gradle. La primera ejecución requiere acceso a repositorios oficiales. No crear signing.properties para esta prueba.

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
