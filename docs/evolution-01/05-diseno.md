# 05 · El disco y la mano

Propongo **Prisma Flow** por la continuidad entre miniatura, álbum y reproducción. Conservaría la S ondulada violeta como firma de SoundFlow. Del manual local de Prisma Shop tomo el contraste de grafito con superficies claras, espacio y una función por color. El acento de escucha cambia con la portada sobre una base estable. Reservo el naranja comercial para una variante de Studio. Ninguna marca de la tienda entra al producto.

La herramienta de diseño sugirió OLED y una vitrina comercial. Descarté el patrón de venta y la pareja festiva de fuentes. En el ensayo inicial tres tarjetas de portada del mismo tamaño no ayudaban a elegir. Los esquemas siguientes cambian la acción prioritaria y la densidad. Se usan las mismas seis ilustraciones procedurales y los mismos datos ficticios.

```
Hi-Fi                    Flow                       Studio
↓   Ahora suena   ≡      ↓     Cordillera    ≡       ↓   Sesión local  ≡
┌──── carpeta ────┐      [ paisaje al borde ]        [arte]  título    ♡
└─────────────────┘      [                  ]        archivo / salida
   título    ♡           título grande     ♡         barras de posición
  archivo · datos        artista                     tiempo y transporte
  ———●————  tiempo       ———●————   tiempo           a continuación
   ‹    ▶    ›             ‹    ▶    ›               01 · siguiente
```

| Decisión | Prisma Hi-Fi | Prisma Flow | Prisma Studio |
|---|---|---|---|
| Uso | Escucha larga y consulta del archivo | Reconocer música de un vistazo | Preparar una sesión sin perder la cola |
| Fondo / panel / acción en oscuro | #080D14 / #15212D / #71E5C0 | #171428 / #2D2841 / #FFB9A7 inicial | #101B28 / #1D3042 / #FFAB68 |
| Fondo / panel / acción en claro | #F3F8F8 / #DFEDEB / #00634E | #FFF6F4 / #F2E3E8 / #922E4B | #F1F6FB / #DBE8F1 / #8C3900 |
| Tipo | Título editorial Georgia en web, serif del sistema en Android. Tiempo tabular | Sans redondeada de sistema en negrita, título izquierdo de 30 sp | Sans compacta y cifras monoespaciadas de 13 sp |
| Iconos y componentes | Trazo fino, portada cuadrada, botón circular | Línea redonda, ventana panorámica y transporte ancho | Línea geométrica, radios cortos, escala segmentada |
| Navegación y mini | Barra inferior, mini en una banda tonal con archivo | Barra inferior, mini flotante con carátula | Barra inferior, mini recto con índice |
| Inicio y biblioteca | Destaca el álbum y lista completa | Paisaje principal y mosaico de portadas | Pista en curso, orden de sesión y filas numeradas |
| Reproductor | Arte centrado y archivo consultable | Arte a sangre, color limitado al área de escucha | Arte pequeño, datos y lista siguiente |
| Ecualizador | Cinco bandas neutras y valores | Curva de color con cinco bandas | Cinco lecturas precisas y escala |
| Personalización | Modo claro y OLED, detalle técnico | Color fijo o paleta segura, tema y movimiento | Tema, fondo OLED y movimiento reducido |
| Transición propuesta | Disolver portada en 180 ms | Expandir portada en 240 ms | Cambio de selección en 120 ms |
| Ventaja / coste | Legibilidad, menos temas a la vista | Reconocimiento, requiere controlar recorte y contraste | Acciones rápidas, mayor carga visual |

## Contrato Compose propuesto

Respetar los roles del MASTER raíz. Fondo, superficie, contenido primario, contenido secundario, acción, sobreAcción y error se resuelven antes de dibujar. Texto claro #F8FAFF en bases oscuras y #142032 en claras. Elegir de una paleta validada por luminancia, con color fijo si falla la extracción. Verificar 4,5:1 para texto y 3:1 para controles, incluido sobre fotografía con velo. Mantener el recorte exclusivamente decorativo y permitir ver el original en el inspector. El prototipo selecciona colores preparados por ilustración. El teléfono deberá muestrear una miniatura en IO y recordar el resultado, nunca recalcularlo a cada avance.

Escala 4/8/12/16/24/32 dp. Titulares 26–30, sección 18, pista 16, apoyo 14 y cifras 13 sp. Filas de al menos 64 dp, objetivos de 48 dp, transporte central de 64–72 dp. Con fuente grande permitir altura adicional, navegación adaptable y controles envueltos. Probar 320 dp y 200 %. Foco en título, artista, transporte, avance, cola. Proporcionar nombre, rol y estado, acciones sin arrastre y anuncio al cambiar la selección. Cubrir estados sin permiso, vacío, carga parcial, portada ausente, error recuperable, archivo inaccesible, pausado y activo. Mantener la pista al cambiar de pestaña.

El HTML simula transporte, posicionamiento, filtros, favoritos y ajustes en memoria. La lectura de audio es ficticia y la gráfica es decorativa. Ninguna consulta ni recurso remoto. Contrastar la elección con tres tareas cronometradas en un teléfono, localizar un favorito, volver a una cola y distinguir archivo de salida. Probar a ciegas el orden de los conceptos, recoger errores antes de preguntar preferencias y ofrecer al propietario combinación de componentes. La decisión de identidad permanece abierta.
