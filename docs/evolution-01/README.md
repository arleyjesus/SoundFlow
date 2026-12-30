# SOUNDFLOW-EVOLUTION-01

## Qué decidir ahora

**Recomiendo Prisma Flow**, con la vista técnica de Studio como opción. Mantener el icono de SoundFlow, reparar primero el acceso a favoritos, las letras de carpetas autorizadas y la navegación con texto grande. Preparar un 4.1 si se valida el alcance. La versión y la dirección visual siguen abiertas a elección del propietario.

[Informe visual de ocho páginas](SoundFlow-Evolution-01.pdf) · [Prototipos locales](prototipos/index.html) · [Rama de evaluación](https://github.com/arleyjesus/SoundFlow/tree/evolution/soundflow-next)

Abrir el HTML desde una carpeta extraída, conservando ui.css, ui.js y arte. En escritorio se comparan tres teléfonos y los controles superiores cambian la pantalla de todos. Cada teléfono conserva sus propios ajustes. En móvil deslizar o tocar el nombre de la propuesta. Usar el control de minimizar para volver a Inicio, el archivo para ver el inspector y el corazón para probar favoritos. El HTML simula la escucha sin transmitir ni reproducir audio.

## Resultados y lectura

- [Ingeniería y versiones](01-ingenieria.md). El ZIP coincide con el desarrollo 4.0.2 / 43. Última publicación 4.0.1 / 42. Mantener separada la rama principal.
- [Funciones y experiencia actual](02-funciones-y-ux.md). Veintiuna capturas reales de 4.0.2 y dos del antecedente. Evidencia del acceso incorrecto a Favoritos y los límites de accesibilidad.
- [Comparativa](03-comparativa.md). Catorce aplicaciones y 62 capacidades priorizadas con fuentes. Los datos de terceros son documentales.
- [Rust y arquitectura](04-rust.md). En Android 37 la búsqueda de 50.000 palabras pasó de 12,47 a 7,68 ms incluyendo JNI. Mantener el cálculo de picos en Kotlin. Hacer piloto ARM antes de integrar. [Código y reproducción](../../experiments/sf01/README.md).
- [Tres conceptos y sistema visual](05-diseno.md). Diferencias de uso, color, tipografía, composición y movimiento. Las ilustraciones y pistas ficticias sirven solo para la evaluación.
- [Roadmap y riesgos](06-plan.md). Objetivos, criterios, pruebas y regreso por etapa.
- [Calidad](07-calidad.md). Base con 164 JVM aprobadas, error de Lint y fallos instrumentados. Variante experimental con 74/74 casos en API 35 y 37. Actualización debug controlada sin diferencias en las tablas protegidas. Prueba física y de firma de producción pendientes.
- [Distribución y mantenimiento](08-distribucion.md). APK interno de referencia, evidencias, instalación, protocolo de recuperación y borrador de PR. El APK no se subió al repositorio.

## Integración continua

El [primer intento](https://github.com/arleyjesus/SoundFlow/actions/runs/52672337971) no encontró sdkmanager. Se corrigió su ruta y se fijaron las acciones a revisiones concretas. [Ejecución verificada](https://github.com/arleyjesus/SoundFlow/actions/runs/52672550820) sobre 75944b6 con ambos trabajos correctos. La CI hace Lint sobre los parches aislados. El resultado no convierte el Lint de 4.0.2 original en una prueba superada.

No se ha aprobado ni realizado integración en la aplicación, en main o en refactor/soundflow-4. No se publicó una nueva versión.
