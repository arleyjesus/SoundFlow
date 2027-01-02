# Recorrido del APK Release firmado

Android 15 x86_64 en un emulador aislado, seis MP3 sintéticos y un MP4 de pruebas. Capturas del dispositivo reducidas para documentación. La galería representa observaciones focalizadas. No sustituye una prueba de escucha ni una auditoría de TalkBack.

![Dos paneles independientes en horizontal](capturas/rot2.webp)

En horizontal se puede desplazar la respuesta de forma independiente de los parámetros. El minirreproductor reduce la altura visible. La vuelta a vertical conservó la octava banda de 120 Hz, +5 dB y Q 3,55, la canción y la reproducción. Con anchura extrema de 288 dp y texto al 200 %, la navegación inferior no cabe completa de una vez. Conviene comprobar el acceso por desplazamiento y lector de pantalla en hardware.

| Inicio de Audio Lab | Bypass activo | Nueva sesión sin DSP |
| --- | --- | --- |
| ![Inicio de Audio Lab](capturas/neutro.webp) | ![Bypass activo](capturas/byp.webp) | ![Nueva sesión sin DSP](capturas/postrestart.webp) |

| Aviso de recorte | Compensación a −4 dB | Margen combinado tras reabrir |
| --- | --- | --- |
| ![Aviso de recorte](capturas/margen.webp) | ![Compensación a −4 dB](capturas/auto.webp) | ![Margen combinado tras reabrir](capturas/reopened.webp) |

| Ganancias en Gráfico | Seis tipos | Teclado al guardar |
| --- | --- | --- |
| ![Ganancias en Gráfico](capturas/graphic.webp) | ![Seis tipos](capturas/menu.webp) | ![Teclado al guardar](capturas/type.webp) |

| Perfil guardado | Perfil actualizado a ocho bandas | Sesión recuperada en pausa |
| --- | --- | --- |
| ![Perfil guardado](capturas/saved.webp) | ![Perfil actualizado a ocho bandas](capturas/postprofile.webp) | ![Sesión recuperada en pausa](capturas/retomar.webp) |

| Tema claro | OLED sin transparencias | Fuente al 200 % |
| --- | --- | --- |
| ![Tema claro](capturas/light.webp) | ![OLED sin transparencias](capturas/oled.webp) | ![Fuente al 200 %](capturas/large.webp) |

| 288 dp con fuente al 200 % | Cambio de pista | Vídeo de ensayo |
| --- | --- | --- |
| ![288 dp con fuente al 200 %](capturas/compact.webp) | ![Cambio de pista](capturas/stress.webp) | ![Vídeo de ensayo](capturas/video.webp) |

## Comportamiento observado

- Instalación con actualización del APK A al B, ambos código 50. Persistieron la vista de seis canciones, un favorito, la playlist Horizonte de tres pistas y la sesión de seis. Es una verificación funcional acotada.
- Cambio entre Gráfico y Paramétrico con el mismo perfil Voces, intercambio A/B, creación de Prueba43, duplicación y eliminación de la copia. Al reemplazar el original por ocho bandas, reiniciar el proceso y aplicarlo a mano, volvieron la curva y el objetivo de −6,1 dB. La sesión nueva inició con los efectos propios apagados.
- El estante grave de 121 Hz y +4 dB produjo un aviso con preamp manual de −3 dB. La compensación explícita pasó a −4 dB y después a −6,1 dB al superponer la nueva campana. Se comprobó el selector de filtros, sus cambios, los pasos de frecuencia, el control de Q y el conmutador individual.
- Ráfaga de 20 órdenes anterior y siguiente, pausa, reanudación, salto a 1:12, cambio de pista con aleatorio y selección de repetición. La sesión mantuvo seis elementos. Tras apagar la pantalla en segundo plano se observó PLAYING a 5839 ms y posteriormente PAUSED a 14269 ms por orden explícita. No se midió la latencia de cada orden ni el consumo físico.
- Al abrir el MP4 de prueba la sesión musical pasó de PLAYING a PAUSED en Espiral a 99 211 ms. Al cerrar el vídeo y pulsar reproducción se observó PLAYING a 102 236 ms, cola de seis y DSP activo. El contador de eventos de cierre y ANR de la aplicación permaneció a cero en las comprobaciones. El emulador carece de un enlace Bluetooth físico.

![Audio Lab tras reanudar música](capturas/postVideo.webp)
