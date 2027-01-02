# Audio Lab en el APK firmado

Capturas del emulador de Android 15 a partir del APK 4.3.0, código 50. Solo se ha reducido la resolución para documentación. El contenido visual y el audio de ensayo son sintéticos.

| Espera | Activo a −6 dB | Bypass |
|---|---|---|
| ![DSP desactivado](capturas/labOff.webp) | ![PCM16 mono activo](capturas/labRust.webp) | ![Ganancia omitida](capturas/labBypass.webp) |

## Horizontal

Las dos columnas se desplazan de forma independiente. Aquí se desplazó la primera para inspeccionar el estado del motor.

![Audio Lab horizontal](capturas/labH2.webp)

| Claro | OLED sin reflejos | Fuente 200 % |
|---|---|---|
| ![Tema claro](capturas/labLight.webp) | ![Negro OLED](capturas/labOled.webp) | ![Texto grande](capturas/labLarge.webp) |

Los interruptores del DSP usan filas de al menos 52 dp y rol de interruptor. La comprobación visual incluyó desplazamiento vertical de la sección ampliada hasta el control para volver a 0 dB. Queda por escuchar el recorrido de TalkBack y evaluar el control táctil en un dispositivo físico.

| Efectos Android reservados | Recuperación de la canción | Nuevo servicio |
|---|---|---|
| ![Reserva excluyente](capturas/eff50.webp) | ![Espiral en pausa a los doce segundos](capturas/reopen50.webp) | ![DSP al volver a abrir](capturas/reopenLab.webp) |

| MP4 local | Música en pausa al volver | Reanudación manual |
|---|---|---|
| ![Vídeo sintético](capturas/vidPlay.webp) | ![Pista en pausa](capturas/vidReturn.webp) | ![Vuelta al procesamiento](capturas/vidMusic.webp) |

[Capturas de biblioteca y limpieza de miniaturas](../cache-performance/resultados.md#cuota-y-limpieza)
