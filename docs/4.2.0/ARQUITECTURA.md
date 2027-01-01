# SoundFlow 4.2.0 · Candidata privada de revisión

Base verificada en main y v4.1.3, 8caca06. Código 49 disponible al iniciar. Sin cambios al identificador, permisos de audio, certificado, canal público ni ABI de producción.

## Decisiones y pruebas por bloque

1. Comprobar las referencias, el APK público y la compilación con Rust obligatorio.
2. Ampliar Biblioteca inteligente. Reglas locales evaluadas fuera del hilo principal, revisión explícita de archivos y M3U sin acceso a la red. Probar orden, duplicados y cancelación.
3. Mantener Room v4 y el lector de respaldos antiguos. Verificar el sobre cifrado antes de resolver archivos por contenido. Probar cambio de ruta, ambigüedades y repetición.
4. Separar el ciclo de vida de vídeo del servicio musical. Solo documentos autorizados mediante SAF. Probar rotación, posición y formatos en el emulador.
5. Asociar estadísticas al consentimiento de historial existente. No atribuir fechas ni tiempo a las escuchas anteriores. Probar saltos y borrado.
6. Separar catálogo y reproducción de la interfaz del teléfono. No ampliar la superficie del servicio hasta validar clientes externos.
7. Medir sesión y estrés con respecto a 4.1.3, probar actualización sobre una instalación aislada y revisar Lint, JVM e instrumentación.
8. Verificar artefactos de Android Studio y preparar exclusivamente borradores. La decisión de publicación queda en manos del propietario.
