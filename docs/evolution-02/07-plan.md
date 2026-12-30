# 07 · De 4.1 a 5.0

## 4.1 · Estabilizar la escucha local

Candidato inicial con navegación, restauración limitada, álbumes, cola, búsqueda literal rápida y aproximada Kotlin opcional. Prisma entra como elección reversible. Autorizar una entrega estable requiere decidir la licencia de lectura heredada, repetir en móviles de memoria limitada y verificar permisos, TalkBack, operación en segundo plano y actualización firmada fuera de este laboratorio.

## 5.0 · Portabilidad, sesiones y procesamiento real

Planificar la evolución de esquema solo después del ensayo de restauración en copia. Orden recomendado por dependencia. Cada fila concreta un contrato de entrada y una prueba que permitiría aceptar el siguiente incremento. La complejidad es relativa y no expresa una fecha.

|Módulo e intención|Beneficio|Dependencias y diseño|Coste y riesgo|Tecnología|Prueba de salida|Versión|
|---|---|---|---|---|---|---|
|Biblioteca inteligente y metadatos. Inventariar sin perder identidad|Álbumes y colecciones consistentes|SAF, identidad opaca, Room y lote de diferencias previo a aplicar|Alta por cambios de permiso y compilaciones|Kotlin y proveedor Android|Dos árboles solapados, reescaneo vacío, compilación con varios artistas y 50k|4.1 básico, reglas en 5.0|
|Colecciones y respaldo. Recuperar relaciones|Recuperación voluntaria sin duplicados|Room, SFC1 y vista previa. Para portabilidad, mapa de documentos, cifrado y migraciones verificadas|Alta por privacidad y reasignación incorrecta|Kotlin, SAF, Android Keystore para secretos locales|Daño, versión futura, falta de espacio, restauración repetida y rollback|4.1 mismo catálogo, 5.0 portable|
|Letras. Unificar LRC y metadatos|Lectura local aun sin conectividad|Resolver local acotado, sincronizador puro y fuente de red opcional|Media por formatos, nombres y proveedores lentos|Kotlin, evaluar lector Rust tras corpus|UTF-16, truncados, permisos revocados, offset y saltos|4.1 ID3, 5.0 formatos restantes|
|Prisma Themes. Compartir controles entre estilos|Cambiar presentación sin perder la reproducción|Compose, DataStore, línea de color, tokens y componentes únicos|Media por contraste y escalado|Kotlin y render nativo|320 dp, paisaje, fuente 200 %, movimiento reducido y TalkBack|4.1 reversible|
|Búsqueda inteligente. Encontrar aun con errores|Menos tecleo y resultados previsibles|Índice por catálogo, cancelación por revisiones y selección de estrategia|Alta por memoria y tiempo inicial|Kotlin. JNI permanece experimental|Igualdad ordenada, tamaño, p95 frío y cálido con bibliotecas heterogéneas|4.1 Kotlin, 5.0 solo si compensa|
|Smart DJ 2.0. Explicar selección y eliminación|Saber por qué aparece una canción|Reglas puras, historial optativo, previsualizar cola, exclusiones|Media por sesgo y repetición|Kotlin antes de procesar señal|Semilla reproducible, catálogo de un título, sin historial y cancelar|4.1 reglas actuales, 5.0 ampliación|
|Gestión de sesiones. Guardar contexto a petición|Retomar varias colas y marcadores|Media3 como autoridad, eventos y snapshot versionado de ID, orden, posición y modo|Alta por cambios externos y permisos|Kotlin y Room con migración aditiva|Cierre, cambio de carpeta, último ítem eliminado y arranque sin autoplay|4.1 cola visible, 5.0 sesiones|
|SoundFlow Replay. Resumen privado|Conocer hábitos sin transmitirlos|Contador y consentimiento antes de eventos fechados, agregación local y caducidad|Alta por trazabilidad personal|Kotlin y almacén local|Desactivar, borrar y contrastar sesiones cortas, zonas horarias y topes|5.0|
|Audio Lab e inspector. Separar fuente y ruta|Datos técnicos honestos y nivel previsible|MediaExtractor, cabecera FLAC, PCM de ensayo y resultados en caché por revisión|Alta por energía, clipping y exactitud|Kotlin para inspección. Rust opcional para lotes|Archivos patrón, formatos incompletos, pico verdadero y bypass|4.1 inspector, 5.0 análisis|
|Perfiles por salida. Recuperar ajuste elegido|Evitar aplicar ganancia incorrecta al cambiar de ruta|AudioDeviceCallback, efectos del sistema, perfil local por salida y neutro seguro|Alta por diferencias OEM y volumen|Android y Kotlin|Bluetooth a altavoz, DAC no reconocido, permiso denegado y desconexión|5.0|
|Visualizador. Mostrar energía real|Distinguir señal de adorno|Productor PCM acotado, búfer circular y consumidor de pantalla sin bloquear audio|Alta por latencia, offload y batería|Android para ruta, Kotlin o Rust para FFT medida|Silencio, bin patrón, pérdida de foco y tasa térmica|5.0|
|Integraciones y privacidad. Limitar exposición|Controles externos y consentimiento comprensible|MediaSession, AppWidget, política por cliente y permisos de red|Alta por superficie del servicio|Kotlin y Android|Cliente no autorizado no altera DSP, modo avión, bloqueo y Android Auto|4.1 auditoría, 5.0 expansión|

## Propuesta de encargo SF03

Primero estabilizar catálogo e interacción en dispositivos físicos. Usar dos teléfonos ARM de gamas distintas y un proveedor SAF no local, con datos consentidos. Registrar arranque frío, latencia de primer resultado por revisión y pico de memoria. Comparar carga incremental por lotes con la reconstrucción completa sin asignar trabajo al hilo de UI. El criterio de decisión sobre JNI será una mejora consistente extremo a extremo a igualdad de resultado y presupuesto de memoria.

Luego validar el lector de pantalla de Inicio hasta Letras y restauración. Evaluar con el propietario si se aprueban las proporciones de Flow, el disco de Hi-Fi y la densidad de Studio. Cerrar distribución de dependencias, diseño de copia cifrada y plan de migración reversible. Dejar firma, publicación y fusión como decisiones separadas.
