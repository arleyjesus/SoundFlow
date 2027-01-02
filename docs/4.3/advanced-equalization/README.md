# SoundFlow 4.3.0 · Audio Lab

**SF-43-B · código 50 · candidata de evaluación privada**

[PR #5 en borrador](https://github.com/arleyjesus/SoundFlow/pull/5) · [Versión pública 4.2.0](https://github.com/arleyjesus/SoundFlow/releases/tag/v4.2.0) · [Prueba en el POCO X7 Pro](POCO.md)

La referencia es la música decodificada a unidad. Los ajustes son voluntarios y el motor musical Rust arranca apagado al crear un servicio nuevo. Esta entrega conserva la base [SF-43-A](../dsp-foundation/README.md) y el almacenamiento de carátulas. El usuario comunicó una evaluación general satisfactoria de A. B queda para su evaluación física.

| Respuesta objetivo | Edición por banda | Perfiles de música |
| --- | --- | --- |
| ![Respuesta de la cadena activa](capturas/rust.webp) | ![Banda ocho, ganancia, Q y frecuencia](capturas/b8adjust.webp) | ![Perfiles y acciones](capturas/saved.webp) |

## Escucha y comparación

Abre una canción y entra en **Perfil → Ecualizador & DSP**. Desactiva los efectos Android si están activos. En Gráfico ajusta las ganancias de seis bandas iniciales. Paramétrico permite cambiar la cantidad de una a ocho, seleccionar la banda desde el dibujo o sus botones y editar frecuencia, tipo, Q y ganancia cuando proceda. Ambos paneles utilizan una sola cadena. Los estilos visuales del reproductor se eligen aparte.

Elige A y B para alternar dos ajustes de la sesión. Usa Perfiles para aplicar, guardar, reemplazar, duplicar o eliminar. Los perfiles de fábrica son ejemplos. Bypass conserva el ajuste y vuelve a la señal seca. Restablecer vuelve a Plano. Sin efectos apaga la ruta propia y permite acceder a los efectos anteriores de Android. La compensación requiere activación explícita. Compara con volumen moderado y revisa la advertencia de recorte antes de subir niveles.

## Evidencias

- [Arquitectura, principios de fidelidad y contratos para los bloques posteriores](arquitectura.md)
- [Comparación documental de ocho herramientas](referentes.md)
- [Gráficas, tolerancias y referencia matemática](calidad.md)
- [Tiempo por bloque, presión de memoria, caché y desplazamiento](rendimiento.md)
- [Galería y pruebas del APK firmado](galeria.md)

Se aprobaron 197 pruebas JVM y 16 pruebas Rust, formato y Clippy. Lint Debug local registró cero errores y 53 advertencias sin supresiones nuevas. El [trabajo para API 24](https://github.com/arleyjesus/SoundFlow/actions/runs/53228917052) aprobó 120 pruebas y el [trabajo del PR para API 35](https://github.com/arleyjesus/SoundFlow/actions/runs/53228921538) aprobó 121. Ambos comprueban el registro de ANR y cierres de la aplicación. La [ejecución de la rama](https://github.com/arleyjesus/SoundFlow/actions/runs/53228917096) también terminó correctamente. Los resultados por plataforma se mantienen separados de las repeticiones locales.

## Distribución local

Compilación de [bf4f609](https://github.com/arleyjesus/SoundFlow/commit/bf4f609f923a20af5460e3b7927d062f720aaa78). Los cambios documentales posteriores no alteran el código compilado. Se almacenan en Releases/4.3.0/SF-43-B fuera de Git. No se publica etiqueta, APK ni AAB. No hay cambio de canal público.

El APK Release pasó apksigner, firma v2 y zipalign con páginas de 16 KiB. El AAB pasó jarsigner y bundletool. Se verificaron paquete, variante, versión, integridad ZIP y segmentos ELF de 16 KiB o mayores. Los cuatro binarios de Rust están presentes para arm64-v8a, armeabi-v7a, x86 y x86_64 con las entradas JNI esperadas. APK y AAB Release comparten DEX, bibliotecas y mapa R8. Debug tiene su certificado de desarrollo. El manifiesto local VERIFICACION.json conserva huellas desglosadas.

Certificado histórico SHA-256

    31cbd14903f1fb7fe086efe8650d2465fbf7cfb6b9ffeaeef7adf01e1d91419b

Huellas SHA-256 de B

    857ea0dd041fa9c2a086ab6f6ed5173b52b5ec6297f678666e6bb8e7ae31b4c3  SoundFlow-4.3.0-debug.apk
    88c2b46acc68920120bb4c6d57485ac9e929de7403cceda9672d435200e2330e  SoundFlow-4.3.0.aab
    603fe6dee3af6a4b1069cdb8eb108221222de3f40801d9c72182f2c4d077128b  SoundFlow-4.3.0.apk
