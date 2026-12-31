# 06 · Plan de producto y registro de decisiones

**Recomendación para revisar.** Un 4.1 centrado en biblioteca fiable y acceso rápido, con Prisma Flow como aspecto de referencia y la densidad de Studio opcional. No reservar 5.0 hasta que exista una transformación validada por usuarios y una ruta de actualización real. Evitar otra aplicación, otra firma o una edición aparte que fragmente el historial. Nada aquí cambia los números de compilación.

## Alcance por valor

- **Esenciales.** Favoritos correctos, recuperación de carpeta, letras locales SAF, progreso y fallos comprensibles, exportación validada, continuidad de cola con recuperación explícita, permisos mínimos, modo sin red y texto grande. Desambiguar título editado y etiqueta física.
- **Diferenciadoras.** Orden de cola reversible, localizar versiones sin borrado, playlists inteligentes por reglas combinables, explorar por álbum, género, año y calidad observada. Smart Shuffle reproducible con límite de repeticiones por artista y razón de cada sugerencia de DJ. Contadores privados optativos y un inspector que distinga archivo, decodificador y salida.
- **Avanzadas.** M3U8 con coincidencias manuales, perfiles por dispositivo elegidos y reversibles, widgets y Android Auto tras validar catálogo y permisos. Medir reproducción sin pausas por formato, comparar ReplayGain de pista/álbum con margen de pico y evaluar transición de doble reproductor con control de foco y cancelación. No activar sobre archivos sin información suficiente.
- **Experimentales.** Búsqueda aproximada JNI en ARM, espectro de muestras reales, ecualización paramétrica, transferencia local de listas y evaluación USB. [Android admite investigar rutas USB compatibles](https://developer.android.com/media/platform/improve-audio-playback), pero la capacidad no demuestra por sí misma salida de bits idénticos. Exigir medición externa y DSP desactivado. Explorar marcadores privados por pasaje, un mapa de canciones inaccesibles y una vista de cambios antes de sincronizar.
- **No recomendadas.** Convertir el producto en streaming, subir catálogos por defecto, eliminar duplicados automáticamente, reescribir etiquetas originales sin respaldo, motor propio completo, animar permanentemente en segundo plano o etiquetar la salida como Hi-Res desde el nombre del archivo.

## Etapas tras aprobación

Estimación orientativa para una persona Android con acceso a equipos de prueba. Avanzar por criterios, sin convertir semanas en fechas comprometidas. Cada entrega usa una rama pequeña, revisión de diff y una ficha con versión, datos de entrada, resultado, dispositivo y regreso. Los experimentos se pueden abandonar sin afectar las demás etapas.

|Etapa / esfuerzo|Cambio y criterio de aceptación|Pruebas y documento|Reversión|
|---|---|---|---|
|E0 · actual|Reproducir 4.0.2, diagnóstico, laboratorio, conceptos y comparación. Elegir prioridades.|Este paquete, resultados crudos y acta de decisión del propietario pendiente.|Conservar d3b7577 y retirar solo la variante experimental.|
|E1 · 1–2 semanas|Revisar parches QA, corregir Favoritos y plurales, contraste y texto grande. Cero errores de Lint y suite estable en 35/37.|Prueba Inicio → Favoritos con 0/1/2 IDs, semántica y TalkBack. Actualizar auditoría y changelog.|Revertir commits de UI y runner independientemente.|
|E2 · 2–3 semanas|Exportar esquema v2, respaldar y restaurar un catálogo con comprobación previa. Revocar solo permisos huérfanos. Resolver LRC por SAF y optimizar cursor.|Actualización con firma original en dispositivo de ensayo, carpetas solapadas, URI revocada, duplicados, fallo a mitad. Documento de recuperación por esquema.|Conmutar al lector previo. Si cambia esquema, corrección hacia delante con código mayor y copia validada.|
|E3 · 1–2 semanas|Alinear KSP, DSL, Room y Compose de uno en uno. Extraer preparación de cola y normalización del ViewModel/controlador.|Cada PR compara dependencias, esquema, latencia y capturas con E2. Mantener aplicación y datos compatibles.|Volver al lock y fuentes previos de cada componente, sin bajar BD.|
|E4 · 2–4 semanas|Aplicar tokens aprobados al mini, reproductor, Inicio, biblioteca y paneles. Recuperar sesión y proteger cola al cambiar contexto.|Prueba de tareas de 5 personas como objetivo, dos tamaños, texto 200 %, sin movimiento y sin red. Especificación y capturas actualizadas.|Mantener componentes anteriores seleccionables sin duplicar estado.|
|E5 · 1–2 semanas|Piloto Rust de lote, control Kotlin, sin escritura y con interruptor. Decidir con p95, RAM y energía en ARM.|Repetir corpus diverso, entradas malformadas, cancelación y prueba APK 4/16 KB. Publicar benchmark y ADR.|Apagar motor y excluir SO del siguiente build si no aporta valor.|
|E6 · 2–3 semanas|Entregar primero exportación de listas, filtros y DJ comprensible. Perfiles, Auto, ReplayGain y USB son investigaciones independientes posteriores.|Fixtures M3U8 con caracteres especiales, listas sin URI válida, semilla y deshacer. Guía de uso y privacidad.|Operaciones idempotentes, opción de desactivar y conservar originales.|
|E7 · 1–2 semanas|Ensayo release con misma clave y código creciente. Ningún P0 abierto, aceptación del propietario y evidencia física.|Matriz de instalación, foco, fondo, RAM, batería, notas y hashes. Aprobación explícita independiente.|Parar publicación o retirar anuncio. Si ya se instaló, entregar corrección compatible de código mayor.|

## Registro de riesgos y responsables propuestos

|Riesgo|Nivel y señal de bloqueo|Tratamiento y responsable|
|---|---|---|
|Datos y firma|Crítico. Pérdida de un ID, permiso o firma incompatible.|Responsable de publicación verifica certificado y QA compara filas antes de instalar. Ninguna desinstalación como método de actualización.|
|Privacidad|Alto. Consulta remota inesperada o permiso persistente huérfano.|Android y producto revisan opt-in, revocación y pruebas con red controlada.|
|Dependencias|Alto. Incompatibilidad de runner, alfa, DSL en retirada o derechos sin revisar.|Ingeniería conserva un cambio por PR. Responsable de distribución revisa licencias y avisos.|
|Fluidez|Alto. Percentiles de frame y reproducción peores en release.|Android mide trazas de UI sin emulador y establece presupuesto por equipo.|
|FFI|Alto. Resultado divergente, caída nativa, ABI ausente o consumo extra.|Responsable nativo restringe tamaño, audita frontera y mantiene fallback.|
|DSP|Alto. Salida no contrastada o salto de volumen.|Audio valida con tonos y ruta física, inicio neutro, ninguna garantía de fidelidad no medida.|
|Distribución|Alto. JSON adelantado, APK ambiguo o ausencia de digest.|Responsable de publicación corta el anuncio antes de liberar y verifica el activo descargado.|
|Experiencia|Medio. Menú inaccesible o acción que cambia la cola sin aviso.|Diseño valida contraste, fuente, foco, confirmación y deshacer.|

**Decisiones abiertas.** Ratificar dirección visual, alcance de 4.1, dispositivos ARM disponibles, reglas de historial y preferencias de comunicación externa. La recomendación técnica es aprobar E1 y el diseño de E2 primero. La incorporación de Rust queda condicionada al piloto E5. El lanzamiento y cualquier integración a rama estable quedan fuera de esta etapa.
