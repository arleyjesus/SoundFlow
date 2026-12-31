# Distribución de SoundFlow 4.1.1

**Canal** · [GitHub Releases](https://github.com/arleyjesus/SoundFlow/releases) · [Endpoint público](https://api.github.com/repos/arleyjesus/SoundFlow/releases/latest)

Versión 4.1.1 (46) sobre el identificador histórico `com.example.comarleyaetheraudio`. La huella SHA-256 del certificado de APK y AAB coincide con 3.7.0, 4.0.1 y 4.1.0.

```text
31cbd14903f1fb7fe086efe8650d2465fbf7cfb6b9ffeaeef7adf01e1d91419b
```

| Paquete | Bytes | SHA-256 |
|---|---:|---|
| APK universal | 5.588.704 | `a120e76aa857e0b5a8e93b2144963e8c1246a52241f05c250ce1f03692f85977` |
| AAB para tienda, local | 8.454.888 | `6658cda336d4d86ab2df1bcfa1d0336e4a821fee836e87256696474502054513` |
| APK Debug, local | 29.131.081 | `fca5aee1ba6d0830b6e08b7557d31a5d33642540301f502ee980788498ff5413` |

El APK 4.1.0 medía 5.546.255 bytes. El incremento neto fue de 42.449 bytes (0,77 %) con nuevos recursos y funciones. La variante Release mantiene R8, reducción de recursos y las cuatro arquitecturas. El DEX y las bibliotecas del APK y del bundle coinciden. El DEX coincide también con las salidas de control sin firmar. Se archivó un mapa R8 privado al comprobar que ambos mapas eran idénticos. El identificador de Debug coincide con el oficial y su certificado difiere. Solo usarlo en pruebas aisladas.

## Compatibilidad del cliente

- **3.6.0 y 3.7.0** conservan un destino de ejemplo en su consulta. Para esas instalaciones, usar la descarga oficial y la instalación encima de la app existente. La coincidencia del certificado de 3.7.0 no prueba todas sus migraciones.
- **4.0.0** apunta al endpoint correcto según el código. Falta una actualización instalada desde ese binario.
- **4.0.1 y 4.1.0** pasaron 19 casos cada una con respuestas de GitHub simuladas y metadatos del APK definitivo. Para 4.0.1 se probaron además 16 casos del instalador con HTTP y clases Android simuladas, lectura de APK con aapt2 y validación real de firmas. Se verificaron desconexión, redirecciones, truncamiento, cancelación, hash inválido, permisos, progreso y rechazo de paquetes incompatibles. El instalador del sistema se probó por separado en AVD. [Detalle por caso](validacion.json).
- **4.1.1** exige un único APK subido a la ruta oficial para la versión anunciada, hasta 150 MiB, con digest SHA-256 y longitud coincidente. Se valida la firma, el paquete, la versión superior y la ausencia de la marca Debug. La instalación queda sujeta a las autorizaciones de Android.

### Canal estable

La [versión v4.1.1](https://github.com/arleyjesus/SoundFlow/releases/tag/v4.1.1) usa un solo archivo instalable, SoundFlow-4.1.1.apk. SHA256SUMS.txt cubre el APK y los avisos. El manifiesto local incluye además el AAB y Debug. El cliente consulta releases/latest y descarta borradores y preliminares. El archivo app/update.json no interviene en este canal.

- En Perfil → Ajustes, pulsa «Buscar actualización ahora». Consulta las novedades y confirma la descarga e instalación. Android puede pedir autorización para instalar desde SoundFlow. Se puede revocar al terminar.
- Quien ya tenga la candidata de igual versión y código debe abrir el APK definitivo sobre la instalación anterior. La comparación automática exige una versión mayor. Comprobar la huella de la descarga, incluso si ambos APK pesan lo mismo.
- Antes de publicar, cotejar el árbol integrado con el commit de aplicación 1184f56, el certificado, las huellas de los adjuntos y los resultados de CI. Tras publicar, comprobar el endpoint anónimo, la descarga y la instalación en un entorno aislado.
- Ante regresión, detener la promoción, preservar los datos y emitir una corrección con código mayor. Evitar degradaciones y desinstalaciones.

### Registro de desarrollador Android

Android Studio advirtió que el paquete no figura registrado por un desarrollador verificado. La firma demuestra continuidad local. La verificación de identidad se gestiona por separado. Según la [guía oficial](https://developer.android.com/developer-verification/guides) y las [preguntas frecuentes](https://developer.android.com/developer-verification/guides/faq), la primera fase desde el 30 de septiembre de 2026 afecta a tiendas participantes en Brasil, Indonesia, Singapur y Tailandia en dispositivos certificados con Android 8 o posterior. Se prevé ampliación en 2027. No se identificó una fecha específica para Colombia ni una garantía universal para la instalación directa desde GitHub.

Para distribución amplia fuera de Play, el titular puede evaluar [Android Developer Console](https://developer.android.com/developer-verification/guides/android-developer-console). La modalidad limitada admite hasta 50 dispositivos. La [guía de alta](https://support.google.com/android-developer-console/answer/16604405?hl=en) indica un pago único de 25 USD para la cuenta completa. La modalidad limitada es gratuita para las personas que cumplan sus condiciones. Para distribución amplia, elegir el tipo de titular, verificar los datos de contacto solicitados y acreditar la identidad. Una organización debe preparar además sus datos legales, el identificador D-U-N-S y la verificación de su web cuando se soliciten. Registrar el identificador histórico y la huella de la clave de firma, comprobar la propiedad con el método que indique la consola y revisar el estado de registro. Confirmar los requisitos vigentes antes de pagar. Para una futura tienda Play comprobar por separado Play Console, API objetivo vigente, política de datos, pruebas y continuidad de la firma distribuida.

Si se solicita [prueba de titularidad](https://support.google.com/android-developer-console/answer/16640821?hl=en), elegir el paquete existente y el certificado público correcto. Generar el archivo de registro indicado por la consola únicamente en una compilación aislada, firmarla con el mismo asistente y entregar la prueba solo por el canal de la consola. No reutilizar esa compilación como versión pública. No se inició ningún registro, pago ni envío a tienda.
