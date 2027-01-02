# Decisiones de producto

Comparación documental de funciones públicas. Los enlaces describen productos y configuraciones. El análisis no mide sus prestaciones acústicas ni infiere su implementación privada.

| Referencia | Controles y experiencia documentados | Decisión para SoundFlow |
| --- | --- | --- |
| [Poweramp](https://powerampapp.com/) y [cambio de ecualizador](https://forum.powerampapp.com/topic/27451-how-to-change-the-eq/) | Modos gráfico y paramétrico dentro del reproductor, preajustes y controles de sonido. | Dos vistas del mismo estado con edición avanzada bajo demanda. |
| [Poweramp Equalizer](https://play.google.com/store/apps/details?id=com.maxmpz.equalizer) | Bandas configurables, preamplificador, limitador y compresor, además de compatibilidad con reproductores externos. | Mantener la ruta local de música. Dar visibilidad al preamp y separar recorte de dinámica. |
| [Neutron](https://www.neutroncode.com/apps/player) y [protección de ganancia](https://forum.neutroncode.com/viewtopic.php?p=17525) | Controles paramétricos y opción de protección ante amplificación excesiva. | Exponer margen, preamp efectivo y recuento real por separado. |
| [USB Audio Player PRO](https://play.google.com/store/apps/details?id=com.extreamsd.usbaudioplayerpro) | Ecualización paramétrica opcional de ToneBoosters y opciones de salida USB. | Distinguir lo medido en la cadena digital de lo que alcanza los auriculares. |
| [AIMP Android](https://aimp.ru/?do=features&os=android) | Ecualizador de veinte bandas, normalización por pico y ReplayGain. | Separar la personalización espectral de la normalización entre canciones. |
| [Wavelet](https://pittvandewitt.github.io/Wavelet/Features/) | AutoEq, nueve bandas gráficas, atenuación automática conjunta y limitador configurable. | La corrección requiere una referencia adecuada. Estimar la suma de filtros y ofrecer una compensación independiente. |
| [Equalizer APO](https://sourceforge.net/p/equalizerapo/wiki/Configuration%20reference/) | Configuración declarativa de filtros, tipos, frecuencias, Q y preamp. | Usar tipos estables, validación y perfiles versionados. |
| [EasyEffects](https://github.com/wwmm/easyeffects/blob/master/src/presets_manager.cpp) | Gestión abierta de preajustes para múltiples procesadores. | Separar perfil guardado y activación de sesión, y evitar una segunda cadena concurrente. |

La curva de SoundFlow muestra la transferencia objetivo. No equivale a un espectro en tiempo real. Los perfiles de graves, voces, claridad y cálido son puntos de partida. Para comparar con el original conviene igualar la sonoridad percibida y moderar el volumen al salir de una configuración atenuada.
