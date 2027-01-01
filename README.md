<p align="center"><img src="docs/brand/cadencia/banner.png" width="870" alt="SoundFlow · Tu música local en Android"></p>

<p align="center">
  <a href="https://github.com/arleyjesus/SoundFlow/releases/latest"><img alt="Última versión publicada" src="https://img.shields.io/github/v/release/arleyjesus/SoundFlow?label=estable&amp;color=8649dc"></a>
  <a href="https://github.com/arleyjesus/SoundFlow/actions/workflows/evolution.yml"><img alt="Calidad en main" src="https://github.com/arleyjesus/SoundFlow/actions/workflows/evolution.yml/badge.svg?branch=main"></a>
  <a href="LICENSE"><img alt="Licencia MIT" src="https://img.shields.io/badge/licencia-MIT-574594"></a>
</p>

Elige carpetas del teléfono, organiza tus canciones y vuelve al punto donde dejaste de escuchar. SoundFlow reproduce archivos locales en Android 7 o posterior. La biblioteca y el historial opcional se guardan en el dispositivo.

**[Vista previa de 4.2.0](docs/4.2.0/CAMBIOS.md)** · [Recorrido y validación](docs/4.2.0/PRUEBAS.md) · [Arquitectura](docs/4.2.0/ARQUITECTURA.md)

La rama de revisión incorpora listas inteligentes, respaldo portable, vídeo local opcional e Insights. Cada vídeo recuerda la posición, la velocidad, el audio elegido y el documento de subtítulos. La distribución pública sigue en 4.1.3. Consulta la [comparativa de fluidez y las pruebas de actualización](docs/4.2.0/ESTABILIZACION.md) y la [guía de validación en el POCO X7 Pro](docs/4.2.0/POCO.md).

**[Descargar la última versión estable](https://github.com/arleyjesus/SoundFlow/releases/latest)** · [Cambios de 4.1.3](docs/4.1.3/CAMBIOS.md) · [Validación y guía técnica](docs/4.1.3/README.md)

**SoundFlow 4.1.3 · código 48** [APK universal](https://github.com/arleyjesus/SoundFlow/releases/download/v4.1.3/SoundFlow-4.1.3.apk) · [Huellas SHA-256](https://github.com/arleyjesus/SoundFlow/releases/download/v4.1.3/SHA256SUMS.txt)

## Cuatro formas de escuchar

En **Perfil → Ajustes → Apariencia**, compara los cuatro estilos con la misma portada y toca tu preferido.

<p align="center">
<img src="docs/4.1.3/capturas/vFlow.webp" width="23%" alt="Flow, portada amplia">
<img src="docs/4.1.3/capturas/vHifi.webp" width="23%" alt="Hi-Fi, disco y título">
<img src="docs/4.1.3/capturas/vStudio.webp" width="23%" alt="Studio, formato e inspector">
<img src="docs/4.1.3/capturas/vOriginal.webp" width="23%" alt="Original, controles clásicos">
</p>

En **Perfil → Apariencia** elige **Flow** para destacar la portada, **Hi-Fi** para verla en un disco, **Studio** para consultar formato y señal u **Original** para mantener los controles clásicos. Todos comparten la misma cola y posición.

Al girar el teléfono puedes leer la letra junto a los controles. [Compara las dos orientaciones](docs/4.1.3/PANTALLAS.md) con el mismo tema y las cuatro presentaciones.

<p align="center">
<img src="docs/4.1.3/capturas/hFlow.webp" width="48%" alt="Flow horizontal con la portada junto a los controles">
<img src="docs/4.1.3/capturas/hStudio.webp" width="48%" alt="Studio horizontal con modo de inspección y audio">
</p>

## La biblioteca a tu manera

La biblioteca abre el catálogo guardado mientras recupera fechas en segundo plano. Usa **Últimas añadidas** para ver incorporaciones a SoundFlow o **Fecha de modificación** para ordenar por cambios de archivo. Al actualizar una carpeta se conserva la fecha de incorporación.

<p align="center">
<img src="docs/4.1.2/capturas/bGrid.webp" width="23%" alt="Cuatro vistas previas de la canción">
<img src="docs/4.1.3/capturas/vBiblioteca.webp" width="23%" alt="Biblioteca con filtros y orden">
<img src="docs/4.1.2/capturas/bSearch.webp" width="23%" alt="Búsqueda por categoría">
<img src="docs/4.1.2/capturas/bCards.webp" width="23%" alt="Tus playlists">
</p>

<p align="center">
<img src="docs/4.1.2/capturas/bLight.webp" width="23%" alt="Prisma claro">
<img src="docs/4.1.3/capturas/vInicio.webp" width="23%" alt="Prisma oscuro">
<img src="docs/4.1.2/capturas/bSolid.webp" width="23%" alt="Transparencias desactivadas">
<img src="docs/4.1.2/capturas/bDetail.webp" width="23%" alt="Playlist Horizonte con tres canciones">
</p>

- **Carpetas y favoritos.** Autoriza una carpeta desde Perfil. Explora artistas, álbumes y canciones. Busca por título y marca favoritas.
- **Playlists.** Selecciona varias canciones, busca dentro de la lista y usa el menú de cada pista para cambiar su posición. Toca la portada para personalizarla o recuperar el mosaico.
- **Prisma.** Activa o desactiva Transparencias. Elige el color de portada, el tema claro, el oscuro o negro OLED.
- **Letras.** Usa letras locales e incrustadas compatibles. La sincronización requiere marcas de tiempo. Las consultas de red se gestionan en Ajustes.

## Escucha y control

<p align="center">
<img src="docs/4.1.2/capturas/bIcons.webp" width="23%" alt="Selector del icono de Android">
<img src="docs/4.1.2/capturas/bSettings.webp" width="23%" alt="Recuperación de cola opcional">
<img src="docs/4.1.2/capturas/bEQ.webp" width="23%" alt="Ecualizador con nivel confirmado">
<img src="docs/4.1.2/capturas/bRust.webp" width="23%" alt="Inspector de un fragmento en el canal uno">
</p>

**Perfil → Ajustes** permite cambiar el icono de inicio y recuperar la cola en pausa. Audio Lab guarda dos perfiles de efectos para dispositivos compatibles. En el reproductor, abre **Información del archivo** para medir pico, RMS y frecuencia dominante de un fragmento. La medición describe el archivo decodificado. La ruta al DAC y la calidad audible requieren otras pruebas.

Las capturas de los reproductores, Inicio oscuro y Biblioteca son de 4.1.3. Las demás vistas ilustran las funciones de 4.1.2.

## Instalar o actualizar

1. Para instalar, descarga el APK universal de [GitHub Releases](https://github.com/arleyjesus/SoundFlow/releases/latest). Comprueba su SHA-256 con el archivo de la publicación si está disponible.
2. Si ya usas SoundFlow, abre **Perfil → Ajustes → Buscar actualización ahora**. Si tu versión carece de esa opción, abre el APK oficial sobre la instalación existente.
3. Revisa los permisos y confirma la actualización en Android. **Conserva la instalación anterior.** Si Android informa un conflicto de firma, detente y comprueba el origen. Desinstalar elimina datos privados.
4. Para la primera escucha, añade una carpeta con música desde Perfil. El acceso a archivos externos depende de los permisos concedidos.

## Desarrollo

Kotlin y Jetpack Compose controlan la interfaz. Media3 mantiene la reproducción, Room el catálogo y DataStore las preferencias. El inspector usa **SoundFlow Core** en Rust para calcular la FFT. Las cuatro ABI se incluyen en cada compilación normal.

[Compilar y firmar](docs/4.1.2/README.md#compilación-y-distribución) · [Prisma y Cadencia](docs/brand/README.md) · [Actualizaciones](docs/4.1.1/DISTRIBUCION.md) · [Pruebas](docs/4.1.3/PRUEBAS.md) · [Historial](docs/4.1.3/CAMBIOS.md)

Código bajo [licencia MIT](LICENSE). Consulta los [avisos de terceros](docs/4.1.3/AVISOS-4.1.3.txt) y las [licencias de las bibliotecas Rust](docs/evolution-03/avisos).
