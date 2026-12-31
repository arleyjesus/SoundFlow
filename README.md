<p align="center"><img src="docs/brand/cadencia/banner.png" width="870" alt="SoundFlow · Tu música local en Android"></p>

<p align="center">
  <a href="https://github.com/arleyjesus/SoundFlow/releases/latest"><img alt="Última versión publicada" src="https://img.shields.io/github/v/release/arleyjesus/SoundFlow?label=estable&amp;color=8649dc"></a>
  <a href="https://github.com/arleyjesus/SoundFlow/actions/workflows/evolution.yml"><img alt="Calidad en main" src="https://github.com/arleyjesus/SoundFlow/actions/workflows/evolution.yml/badge.svg?branch=main"></a>
  <a href="LICENSE"><img alt="Licencia MIT" src="https://img.shields.io/badge/licencia-MIT-574594"></a>
</p>

Elige carpetas del teléfono, organiza tus canciones y vuelve al punto donde dejaste de escuchar. SoundFlow reproduce archivos locales en Android 7 o posterior. La biblioteca y el historial opcional se guardan en el dispositivo.

**[Descargar la última versión estable](https://github.com/arleyjesus/SoundFlow/releases/latest)** · [Cambios de 4.1.1](docs/4.1.1/CAMBIOS.md) · [Validación y guía técnica](docs/4.1.1/README.md)

Las capturas muestran SoundFlow 4.1.1, código 46. [APK universal](https://github.com/arleyjesus/SoundFlow/releases/download/v4.1.1/SoundFlow-4.1.1.apk) · [Huellas SHA-256](https://github.com/arleyjesus/SoundFlow/releases/download/v4.1.1/SHA256SUMS.txt)

## Cuatro formas de escuchar

<p align="center">
<img src="docs/4.1.1/capturas/flow411.webp" width="23%" alt="Flow, portada amplia">
<img src="docs/4.1.1/capturas/hifi411.webp" width="23%" alt="Hi-Fi, disco y título">
<img src="docs/4.1.1/capturas/studio411.webp" width="23%" alt="Studio, formato e inspector">
<img src="docs/4.1.1/capturas/original411.webp" width="23%" alt="Original, controles clásicos">
</p>

En **Perfil → Apariencia** elige **Flow** para destacar la portada, **Hi-Fi** para verla en un disco, **Studio** para consultar formato y señal u **Original** para mantener los controles clásicos. Todos comparten la misma cola y posición.

## La biblioteca a tu manera

<p align="center">
<img src="docs/4.1.1/capturas/claro411.webp" width="23%" alt="Prisma claro">
<img src="docs/4.1.1/capturas/prisma411.webp" width="23%" alt="Prisma oscuro">
<img src="docs/4.1.1/capturas/solido411.webp" width="23%" alt="Transparencias desactivadas">
<img src="docs/4.1.1/capturas/playlist411.webp" width="23%" alt="Playlist Horizonte con tres canciones">
</p>

- **Carpetas y favoritos.** Autoriza una carpeta desde Perfil. Explora artistas, álbumes y canciones. Busca por título y marca favoritas.
- **Playlists.** Selecciona varias canciones, busca dentro de la lista y usa el menú de cada pista para cambiar su posición. Elige una portada o deja que el mosaico se ajuste al contenido.
- **Prisma.** Activa o desactiva Transparencias. Elige el color de portada, el tema claro, el oscuro o negro OLED.
- **Letras.** Usa letras locales e incrustadas compatibles. La sincronización requiere marcas de tiempo. Las consultas de red se gestionan en Ajustes.

## Escucha y control

<p align="center">
<img src="docs/4.1.1/capturas/iconos411.webp" width="23%" alt="Selector del icono de Android">
<img src="docs/4.1.1/capturas/ajustes411.webp" width="23%" alt="Recuperación de cola opcional">
<img src="docs/4.1.1/capturas/eqReinicio411.webp" width="23%" alt="Ecualizador con niveles confirmados">
<img src="docs/4.1.1/capturas/rust411.webp" width="23%" alt="Inspector de un fragmento en el canal uno">
</p>

**Perfil → Ajustes** permite cambiar el icono de inicio y recuperar la cola en pausa. Audio Lab guarda dos perfiles de efectos para dispositivos compatibles. En el reproductor, abre **Información del archivo** para medir pico, RMS y frecuencia dominante de un fragmento. La medición describe el archivo decodificado. La ruta al DAC y la calidad audible requieren otras pruebas.

## Instalar o actualizar

1. Para instalar, descarga el APK universal de [GitHub Releases](https://github.com/arleyjesus/SoundFlow/releases/latest). Comprueba su SHA-256 con el archivo de la publicación si está disponible.
2. Si ya usas SoundFlow, abre **Perfil → Ajustes → Buscar actualización ahora**. Si ya utilizas una candidata con el mismo código 46 o tu versión carece de esa opción, abre el APK oficial sobre la instalación existente.
3. Revisa los permisos y confirma la actualización en Android. **Conserva la instalación anterior.** Si Android informa un conflicto de firma, detente y comprueba el origen. Desinstalar elimina datos privados.
4. Para la primera escucha, añade una carpeta con música desde Perfil. El acceso a archivos externos depende de los permisos concedidos.

## Desarrollo

Kotlin y Jetpack Compose controlan la interfaz. Media3 mantiene la reproducción, Room el catálogo y DataStore las preferencias. El inspector usa **SoundFlow Core** en Rust para calcular la FFT. Las cuatro ABI se incluyen en cada compilación normal.

[Compilar y firmar](docs/4.1.1/INGENIERIA.md) · [Prisma y Cadencia](docs/brand/README.md) · [Actualizaciones](docs/4.1.1/DISTRIBUCION.md) · [Pruebas](docs/4.1.1/PRUEBAS.md) · [Historial](docs/4.1.1/CAMBIOS.md)

Código bajo [licencia MIT](LICENSE). Consulta los [avisos de terceros](docs/4.1.1/AVISOS-4.1.1.txt) y las [licencias de las bibliotecas Rust](docs/evolution-03/avisos).
