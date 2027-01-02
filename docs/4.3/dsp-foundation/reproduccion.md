# Reproducción y convivencia con las carátulas

Se instaló con actualización in situ el APK 49 y luego el 50 en un entorno temporal con catálogo sintético. Ambas instalaciones se aceptaron con la misma firma. Se conservaron la lista Horizonte, el favorito y las seis pistas. Las [observaciones originales](sesiones.json) incluyen las series desfavorables.

## Muestras de Inicio

Misma pista inicial en el minirreproductor, una ventana de 15 s más el margen de captura. Pantalla encendida, AVD 35 sin salida física, escala normal. PSS del proceso tras la ventana. La observación con DSP a −6 dB incluye la navegación previa por Audio Lab y la actualización desde 4.2. Las anteriores arrancaron desde la misma imagen 47 con el APK correspondiente. No son mediciones aisladas del coste aritmético.

| Versión | Equipo | CPU % de un núcleo | PSS KiB | GfxInfo tardíos / total | P95 ms |
|---|---|---:|---:|---:|---:|
| 4.2.0 | Batería | 17,7 | 63.133 | 32 / 32 | 44 |
| 4.2.0 | Corriente | 15,3 | 84.603 | 32 / 32 | 23 |
| 4.3.0 apagado | Corriente | 17,1 | 72.492 | 32 / 32 | 42 |
| 4.3.0 activo | Corriente | 13,3 | 84.986 | 31 / 31 | 46 |

En Inicio casi estático hubo muy pocos dibujos y gfxinfo clasificó todos como tardíos, incluidos los de 4.2. Los P95 en corriente empeoraron en esta muestra. No usarla como ensayo de animación sostenida ni concluir que Rust reduce CPU. La ventana válida de desplazamiento tiene muchos más dibujos y se presenta en [rendimiento de la caché](../cache-performance/resultados.md). No hay estimación energética ni medida de la calidad acústica.

## Estrés y continuidad

- **Audio Lab.** PCM16 mono a 44.100 Hz confirmado sobre los MP3. Se observó el cambio entre espera, proceso y bypass. Con efectos Android activos, un toque en Procesar música no habilitó la segunda cadena. En sentido inverso los efectos se deshabilitaron mientras se usaba el DSP.
- **Serie combinada.** Diez ciclos de siguiente y anterior, dos toques de ganancia, dos de bypass y pausa y reanudación. Cuatro ciclos de rotación horizontal y vertical, además del giro de inspección. Se comprobó al terminar la misma sesión con seis pistas, el mismo PID, reproducción activa y el indicador de Rust. Son entradas enviadas, no un recuento garantizado de cada estado intermedio.
- **Incidente conservado.** El contador de AudioTrack 27 del UID de la app en media.metrics llegó a 1 al consultar los eventos de cierre en STATE_FLUSHED tras la serie combinada. Varias líneas repetían el mismo contador. No identifican la muestra que lo causó ni demuestran un corte audible. No corresponde a un fallo de una aserción de tiempo de bloque.
- **Contraste.** Se repitieron diez pares de teclas 87 y 88 con pausas de 250 ms y espera final de 2 s en Audio Lab. Con Rust se observaron 20 pistas cerradas entre los puertos 29 y 48, en 9,55 s. Con bypass se observaron 20 entre 49 y 68, en 9,53 s. Todos esos contadores quedaron en cero, igual que la pista en curso al terminar. Ambas series terminaron en PLAYING sin ANR o caída registrada. No descartan el incidente combinado.
- **Salto y avance automático.** Se adelantó Bruma al segundo 116 de 125 y se comprobó el paso a Ladera sur con portada actualizada y PCM activo. Tras enviar Inicio y apagar pantalla, Android indicó Asleep y PLAYING. La posición pasó de 29,35 a 56,44 s entre dos lecturas con el mismo identificador de pista y cero underruns en el indicador activo de AudioFlinger. No es un ensayo de Doze prolongado.
- **Vídeo.** Se importó por el selector del sistema un MP4 sintético anterior, 480 × 270. Al comenzar el vídeo la sesión de música pasó de PLAYING a PAUSED en 59.085 ms con su cola de seis. Al salir permanecía pausada y al reanudar manualmente se confirmó de nuevo Rust a −1 dB. El vídeo usa su ruta independiente.
- **Sesión.** Tras pausar Espiral en 12.062 ms se cerró el proceso. Al abrir de nuevo se recuperó la misma canción en pausa a 00:12. Se comprobó el DSP apagado. La ganancia del servicio anterior no se aplica automáticamente.

Las pruebas de la aplicación musical cubren varios minutos de interacción. Quedan pendientes la reproducción sostenida a escala de horas, el cambio físico de dispositivo, la recepción por Bluetooth, los cortes audibles, el uso de batería y la comparación a volumen igualado en el [POCO](POCO.md). No se acredita la ausencia universal de underruns.
