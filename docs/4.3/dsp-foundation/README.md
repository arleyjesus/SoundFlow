# SoundFlow DSP · SF-43-A

**Compilación privada 4.3.0 (50)** · [PR de desarrollo #5](https://github.com/arleyjesus/SoundFlow/pull/5) · [Versión estable 4.2.0](https://github.com/arleyjesus/SoundFlow/releases/tag/v4.2.0)

| Audio Lab | Tema claro | OLED |
|---|---|---|
| ![Preamplificación en Rust a menos seis](capturas/labRust.webp) | ![Tema claro](capturas/labLight.webp) | ![Negro OLED](capturas/labOled.webp) |

## Cómo probarlo

Abrir una canción local y entrar en **Perfil → Ecualizador & DSP → SoundFlow DSP**. Si están activos los efectos Android, apagarlos primero. Activar Procesar música, empezar en 0 dB y bajar a −6 dB. Bypass permite comparar con la señal sin ganancia. La activación es temporal. En espera no se afirma que estén llegando muestras. Si aparece saturación, reducir la ganancia.

El reproductor musical utiliza Media3 y un procesador Rust por bloques sin cambiar la frecuencia de la señal. Los filtros pasaaltos, pasabajos y de pico se validaron en laboratorio. No están encadenados a la escucha en este hito. Las carátulas pequeñas se reutilizan sin la espera fija de 105 ms. El control de almacenamiento está en Perfil → Ajustes.

| Evidencia | Contenido |
|---|---|
| [Arquitectura y decisiones](arquitectura.md) | Auditoría, diagrama, contratos, referencias, límites y próximas etapas |
| [Calidad digital](calidad.md) | Curvas, señales, tolerancias y costes Kotlin y JNI |
| [Escucha y estrés](reproduccion.md) | Indicadores, incidencias, sesión, controles y traspaso a vídeo |
| [Validación adicional](continuidad.md) | API 37, páginas de 16 KiB y medición sostenida |
| [Galería](galeria.md) | Capturas del APK Release en API 35, orientación, textos, vídeo y perfiles |
| [Imágenes y almacenamiento](../cache-performance/README.md) | Diagnóstico, decisiones y comparativa en 36 ventanas de desplazamiento |
| [Aceptación en POCO X7 Pro](POCO.md) | Volumen seguro, formatos, A/B, Bluetooth, autonomía y recuperación |

## Control de compilación

Se partió de main y v4.2.0 en 5b616005a70a723ad8243b3a7d0eed7ba8fb954f. La fuente de aplicación y CI de este bloque corresponde a **df14f556ac371e50deecba887c0d319787510000**. Los cambios posteriores de documentación y sondas externas no forman parte de los binarios. El instalador Release fue generado mediante el asistente de Android Studio en la copia activa. La versión estable, sus etiquetas y el canal del actualizador se mantienen intactos.

- 194 pruebas JVM locales sin fallos, 11 pruebas del núcleo Rust, formato y Clippy. [CI de código](https://github.com/arleyjesus/SoundFlow/actions/runs/53217216493) y [PR](https://github.com/arleyjesus/SoundFlow/actions/runs/53217242908). Lint Debug local informó cero errores y 53 advertencias, incluida UsableSpace. CI también ejecuta Lint Release.
- [Android 7 x86](https://github.com/arleyjesus/SoundFlow/actions/runs/53217216438) completó 117 pruebas en CI. Android 15 x86_64 completó 118 localmente y la comprobación de CI pasó. Se conserva el número por plataforma sin sumar las repeticiones.
- En Android 37 con páginas de 16 KiB se acreditaron el arranque firmado, doce pruebas focalizadas y un ensayo de cinco minutos sin bloques tardíos. Se conservan los incidentes de arranque, los máximos de la microprueba y el underrun de la serie combinada.
- La instrumentación adicional de laboratorio se entrega como código optativo en docs. No se ejecuta al instalar SoundFlow ni forma parte del umbral de la suite ordinaria.
- Los dos Release tienen el certificado histórico. Verificados con apksigner, jarsigner, keytool y bundletool. Coinciden el paquete com.example.comarleyaetheraudio, versión, código 50, DEX, mapa R8 y las cuatro bibliotecas nativas entre APK y AAB. El APK Debug usa la firma de desarrollo y el mismo identificador de aplicación. No se puede instalar sobre la versión firmada oficialmente.
- soundflow-core/check.py inspecciona los segmentos ELF y las entradas JNI en los tres archivos. ARM64, ARMv7, x86_64 y x86 están empaquetadas con alineación mínima de 16 KiB. También se comprobó zipalign -c -P 16 4 sobre ambos APK. Esto no implica ejecución física en ARM.
- SHA-256 del certificado público de los dos Release · `31cbd14903f1fb7fe086efe8650d2465fbf7cfb6b9ffeaeef7adf01e1d91419b`
- SHA-256 del mapa R8 compartido · `b1eec60a0a0b69dfb32973f07ce5f4418b2066289ae68ecda28c3e6e8d1dccea`

```text
1dd3b9b901c83c12be5d6f1c484480cb6509432ed9dfc65ec3c0ee895438d1a4  SoundFlow-4.3.0-debug.apk
34325f1041a3c2de75df93c4c6354a7bfa4acec1177a4f8fc104e1a8a1ae95b9  SoundFlow-4.3.0.aab
156f0b03cd4f003002fab84d05b35d985be359fef0ac839395be5fd30c679ef2  SoundFlow-4.3.0.apk
```

Los archivos se guardan en Releases/4.3.0 fuera de Git. La instalación privada sobre 4.2 sustituye la aplicación instalada y puede impedir volver al código 49 sin perder datos. Consultar la guía antes de probar. El diálogo inicial aún enumera novedades de la versión 4.2. Su actualización corresponde a la preparación editorial del lanzamiento. Esta entrega no publica ni etiqueta 4.3.
