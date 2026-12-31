# 08 · Git, mantenimiento y distribución

## Nota de entrega interna

Referencia 4.0.2, code 43, com.example.comarleyaetheraudio, min 24, target 35, compile 37. Contiene el diseño y avisos de la base d3b7577 con los defectos documentados. Los conceptos Prisma y el motor JNI solo están en el laboratorio. El APK no instala los parches experimentales ni constituye una nueva publicación. Soporta en el paquete bibliotecas para arm64-v8a, armeabi-v7a, x86 y x86_64. aapt confirmó los identificadores y apksigner verificó la firma. Las dos versiones de depuración locales comparten certificado, distinto del oficial.

|Objeto|SHA-256|
|---|---|
|APK debug 4.0.2 de referencia, 25.908.659 bytes|BAFA71F33E2BC31D2386E08E5F3F3BB2A31B7B08DD9A52AD067C80B569899F10|
|APK debug 4.0.1 reproducido desde el tag para el ensayo|EC72F503DEC45D579246063F22FD9BFE33A3C0DF64C6D7C7C642B3ADA2F56AFB|
|[APK público original](https://github.com/arleyjesus/SoundFlow/releases/tag/v4.0.1) validado separadamente|d7f18c6f47fb519f3d69fab6e13d6924eb6d71974f92c61bf0a616225b186a3e|
|Certificado público de la versión oficial, huella contrastada con herramienta local|31cbd14903f1fb7fe086efe8650d2465fbf7cfb6b9ffeaeef7adf01e1d91419b|

**Instalación interna.** Usar solamente un AVD vacío o un dispositivo de ensayo sin la instalación personal. Desde el directorio del paquete ejecutar `adb -s SERIAL install apk/SoundFlow-4.0.2-referencia-debug.apk` sustituyendo SERIAL por el de adb devices. Para repetir la actualización, empezar en otro AVD vacío con el APK 4.0.1 de pruebas, autorizar una carpeta y crear datos, luego `adb -s SERIAL install -r apk/SoundFlow-4.0.2-referencia-debug.apk`. Ver [protocolo](07-calidad.md). Si aparece INSTALL_FAILED_UPDATE_INCOMPATIBLE, detenerse y comparar certificados. No borrar datos ni desinstalar la aplicación que se desea conservar. El hash puede cambiar en una reconstrucción con otra firma debug. La coincidencia binaria entre máquinas queda sin demostrar.

## Reconstrucción

Clonar el repositorio oficial, seleccionar la rama de evolución y comprobar git rev-parse HEAD. El paquete incorpora también instantánea limpia de fuentes sin .git y los parches como archivos separados. Usar JDK 21, toolchain 17, SDK 37.0, build-tools 36.0.0, ANDROID_HOME apuntando al SDK. En Windows PowerShell, desde la raíz de la instantánea o del worktree, sin credenciales de release, ejecutar los comandos siguientes.

```powershell
git status --short
.\gradlew.bat --no-configuration-cache --max-workers=2 :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
.\gradlew.bat --no-configuration-cache --max-workers=2 :app:lintDebug
.\gradlew.bat :app:dependencies --configuration debugRuntimeClasspath
adb devices
.\gradlew.bat :app:connectedDebugAndroidTest
Get-FileHash app/build/outputs/apk/debug/app-debug.apk -Algorithm SHA256
```

Con el archivo de fuentes sin .git omitir git status. Para obtener la referencia seleccionar d3b7577 o comprobar que git diff d3b7577 -- app no devuelve cambios. Para experimentar seguir [instrucciones del laboratorio](../../experiments/sf01/README.md) en copia desechable. El Lint de la referencia falla deliberadamente sin ocultar la incidencia y las suites de Android requieren los ajustes documentados. Los scripts tools/Validate-SoundFlow.ps1, Collect-SoundFlowMetrics.ps1 y Prepare-SoundFlowRelease.ps1 son puntos de partida internos. Revisar sus salidas y no confundir un directorio de backups con un release.

## Rama y revisión

[Comparar con refactor/soundflow-4](https://github.com/arleyjesus/SoundFlow/compare/refactor/soundflow-4...evolution/soundflow-next). Conservar la rama de trabajo y usar PR por etapa. La [automatización](../../.github/workflows/evolution.yml) separa Rust y Android, permisos de lectura, sin publicación, sin acceso a almacenes de firma. Construye los APK de depuración, ejecuta JVM, comprueba parches, aplica en el runner y ejecuta Lint y recompilación de pruebas. Las suites de emulador, enlace NDK y medición JNI son locales. No se ha automatizado la firma. Añadir matriz ARM y ejecución instrumentada antes de una integración productiva.

**Borrador de PR para evaluación**
Título sugerido «Evaluación de SoundFlow 4.0.2 y laboratorio Kotlin/Rust». Base refactor/soundflow-4, cabeza evolution/soundflow-next. Objeto, evaluar búsqueda por lotes y alternativas de diseño sin tocar producto. Evidencia, [matriz y APK](07-calidad.md), [métricas](04-rust.md), [capturas](02-funciones-y-ux.md) y [propuesta](05-diseno.md). Pedir revisión de compatibilidad de firma, URI y orden de adopción de parches. Prohibir auto-merge. Reversión, retirar rama de consideración o revertir cambios documentales y de laboratorio. Para integrar parches, PR separado con la diferencia real y suite sobre ese commit.

## Firma y salida futura

1. Tratar el ZIP original como confidencial. Contiene un almacén privado fuera de seguimiento. No compartir el ZIP, .git, backups, firmas ni propiedades locales. Historial de la base sin rutas .jks, .keystore, signing.properties ni local.properties detectadas. Barrido por patrones limitado en 642 objetos de texto, sin coincidencias en el conjunto revisado. No demuestra ausencia de exposición previa. Mantener copia cifrada bajo control del propietario y revisar distribución previa del ZIP.
2. El APK release de la evolución requiere autorización posterior y acceso controlado a la clave original. No se abrió ese almacén ni se generó una identidad alternativa de release. Usar la configuración local excluida del repositorio, proteger permisos y comprobar que el certificado coincide. Confirmar código mayor que el de las instalaciones admitidas, ID intacto, aapt, apksigner, align de 16 KB, ABI y avisos de licencia. [Reglas Android para firmar](https://developer.android.com/studio/publish/app-signing).
3. Auditar [175 registros de POM](evidencia/licencias.csv). 171 declaran Apache 2.0 directamente y tres de Guava lo heredan de los POM padre [26.0](https://repo.maven.apache.org/maven2/com/google/guava/guava-parent/26.0-android/guava-parent-26.0-android.pom) y [33.3.1](https://repo.maven.apache.org/maven2/com/google/guava/guava-parent/33.3.1-android/guava-parent-33.3.1-android.pom). jaudiotagger declara LGPL. Son coordenadas de debug, no equivalen a un inventario binario completo ni sustituyen el análisis de avisos, redistribución y fuentes.
4. Ensayar actualización con firma oficial de 4.0.1 sobre equipo aislado, conservar copias comparables e inventario de permisos. Comprobar offline y online, instalación cancelada, archivo incorrecto, grant revocado y compatibilidad de datos. No generar AAB ni activar canal externo en esta etapa.
5. Tras aprobación, revisar notas, commit, scripts, acceso y certificado. Usar borrador con el único APK universal verificado. Comparar hash y tamaño tras carga. Solo entonces considerar hacer pública la versión y validar la respuesta de releases/latest. Después regenerar o retirar el JSON para consumidores antiguos previamente identificados. Ante error, detener anuncio y corregir con código mayor. Nada de force push o reemplazo de activos anteriores.
