# SoundFlow 4.1 · Foundation & Architecture

[Comparación nativa de 12 capturas](estilos/index.html) · [Informe ejecutivo](SoundFlow-Evolution-02.pdf) · [Comparación local](prototipos/index.html) · [Revisión propuesta](https://github.com/arleyjesus/SoundFlow/pull/1) · [Cambios acumulados](https://github.com/arleyjesus/SoundFlow/compare/evolution/soundflow-next...evolution/sf02-foundation)

La rama `evolution/sf02-foundation` parte del [cierre de SF01](https://github.com/arleyjesus/SoundFlow/commit/f8ec0b2cbf1a4434615cf4a65a94463d63b1aa5f). Es una versión experimental. El propietario puede revisar Flow, Hi-Fi y Studio en el mismo reproductor y volver al estilo Original. Mantener Kotlin literal de inicio y comparar la variante JNI en un AVD dedicado. La copia experimental combina colecciones en el catálogo de origen.

|Documento|Qué revisar|
|---|---|
|[01 · Prisma](01-prisma.md)|Reflejos, estilos, botones, escalado y acciones de los prototipos|
|[02 · Ingeniería](02-ingenieria.md)|Decisiones de arquitectura, versiones, licencias y límites|
|[03 · Persistencia](03-persistencia.md)|Actualización, bytes protegidos y contrato de la copia|
|[04 · Búsqueda](04-rust.md)|Paridad, latencia, mediciones en ARM y Compose|
|[05 · Audio Lab](05-audio-lab.md)|FFT de ensayo y decisiones sobre procesamiento|
|[06 · Backlog](06-backlog.md)|Matriz de 62 capacidades|
|[07 · Plan](07-plan.md)|Módulos, riesgos, 4.1, 5.0 y encargo siguiente|
|[08 · Instalación](08-instalacion.md)|Huella de cada APK, actualización y pruebas|
|[09 · Calidad](09-calidad.md)|Recorrido, fallos corregidos, observaciones y evidencias|

Para abrir el prototipo sin conexión, conservar también el directorio hermano evolution-01 con sus ilustraciones. Los APK de depuración se incluyen exclusivamente en la entrega local.

## Reanudación y cierre

En [f68ede4](https://github.com/arleyjesus/SoundFlow/commit/f68ede453258cab7783ac67210dd73afcd5375ba) se reanudó el trabajo pendiente después de [8f32d04](https://github.com/arleyjesus/SoundFlow/commit/8f32d04). El [registro](09-calidad.md) contiene las dos ejecuciones satisfactorias de Actions, el cotejo de las compilaciones y el alcance de cada prueba. La entrega conserva las 42 capturas del recorrido de desarrollo y añade doce del APK reconstruido.

## Historial técnico

- Estabilización y exportación de esquema en [395eb90](https://github.com/arleyjesus/SoundFlow/commit/395eb90). Room y KSP en [0564c45](https://github.com/arleyjesus/SoundFlow/commit/0564c45). BOM y resolución en [fe554f9](https://github.com/arleyjesus/SoundFlow/commit/fe554f9).
- Favoritos y letras en [ab0f542](https://github.com/arleyjesus/SoundFlow/commit/ab0f542). Respaldo en [a741dd7](https://github.com/arleyjesus/SoundFlow/commit/a741dd7). Búsqueda en [1f486da](https://github.com/arleyjesus/SoundFlow/commit/1f486da) y [134e7de](https://github.com/arleyjesus/SoundFlow/commit/134e7de).
- Prisma nativo en [b746642](https://github.com/arleyjesus/SoundFlow/commit/b746642). Contraste y medición en [aa13fc8](https://github.com/arleyjesus/SoundFlow/commit/aa13fc8). Comparador en [703c977](https://github.com/arleyjesus/SoundFlow/commit/703c977). Ajustes de superficie en [2dde91b](https://github.com/arleyjesus/SoundFlow/commit/2dde91b) y [5cf0fd6](https://github.com/arleyjesus/SoundFlow/commit/5cf0fd6).
- Automatización en [3e2d867](https://github.com/arleyjesus/SoundFlow/commit/3e2d867) y [d492877](https://github.com/arleyjesus/SoundFlow/commit/d492877). [Todos los commits de la revisión](https://github.com/arleyjesus/SoundFlow/pull/1/commits).
