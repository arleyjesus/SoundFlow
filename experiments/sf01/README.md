# SF01 · Laboratorio aislado

No se incluye en settings.gradle.kts ni en el APK. Código Rust y Kotlin con datos deterministas. Es un proceso de pruebas, sin interfaz de usuario y sin permisos sobre la biblioteca. No requiere la clave privada.

## Repetir en PowerShell 7 desde el repositorio

JDK 21, toolchain Gradle 17, Android SDK con platform-tools, build-tools 36.0.0 y platforms/android-37.0. Cargar primero el compilador y sus componentes con el build de la app. El script toma los JAR de la caché estándar de Gradle del usuario. Usar la versión Rust 1.101.0, host x86_64-pc-windows-gnu, clippy, rustfmt y NDK r30. Establecer ANDROID_HOME y añadir platform-tools al PATH. Ajustar la ruta del NDK y el serial al AVD desechable x86_64.

```powershell
.\gradlew.bat --no-configuration-cache --max-workers=2 :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
Set-Location experiments/sf01
rustup target add aarch64-linux-android armv7-linux-androideabi i686-linux-android x86_64-linux-android
cargo fmt --check
cargo test --locked
cargo clippy --locked --all-targets -- -D warnings
.\benchmark.ps1
.\android.ps1 -Ndk C:\Android\android-ndk-r30
.\benchmark.ps1 -Device emulator-5586
```

D8 compila el mismo JAR Kotlin y su stdlib. El script usa /data/local/tmp/sf01 solo en el emulador indicado. Si el DEX anterior está marcado como solo lectura, usar un AVD limpio o reponer el permiso de escritura de ese archivo de laboratorio. No ejecutar con un teléfono personal. Si falta un JAR, confirmar la caché y coordenadas de benchmark.ps1. Los resultados no incluyen audio real y no son una medición de la app. Véase [método y resultados](../../docs/evolution-01/04-rust.md).

Modos 1 y 2 indican palabras y bloques de PCM. Tiempo en ns, memoria en B salvo VmHWM en KiB. El primer conteo de enteros incluye las longitudes y consulta. La columna hash sirve para comparar salidas, sin finalidad criptográfica. Las matrices se cotejan directamente. El modo 0 mide transportar las matrices. La biblioteca Rust solo depende de [jni-sys 0.3.0](https://crates.io/crates/jni-sys/0.3.0), MIT o Apache-2.0 según el manifiesto. Mantener licencia y avisos en la futura distribución.

## Ensayos independientes de Android

Desde la raíz de un worktree desechable de esta rama, verificar con `git apply --check experiments/sf01/qa.patch` y aplicar con `git apply experiments/sf01/qa.patch`. Repetir con `espresso.patch` si se quiere evaluar Espresso 3.7.0 junto a concurrent-futures 1.2.0 **solo en debug**. Construir APK debug, tests y ejecutar `:app:lintDebug` y `:app:connectedDebugAndroidTest` con un único AVD vacío. El APK de referencia se genera antes de aplicar parches. Revertir con `git apply -R` sobre cada parche aplicado en orden inverso tras comprobar que no hay otros cambios. Evitar confundir esta variante con el árbol publicado.
