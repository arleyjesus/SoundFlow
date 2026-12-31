# Preparación de la distribución

**Canal** · [GitHub Releases](https://github.com/arleyjesus/SoundFlow/releases) · [Endpoint público](https://api.github.com/repos/arleyjesus/SoundFlow/releases/latest)

Candidata 4.1.1 (46) sobre el identificador histórico `com.example.comarleyaetheraudio`. La huella SHA-256 del certificado de APK y AAB coincide con 3.7.0, 4.0.1 y 4.1.0.

```text
31cbd14903f1fb7fe086efe8650d2465fbf7cfb6b9ffeaeef7adf01e1d91419b
```

| Paquete | Bytes | SHA-256 |
|---|---:|---|
| APK universal | 5.588.704 | `104ae8515abc52028bdf89b4f4cf50ef6bd16159179fe143c74d087b0ae3bd12` |
| AAB para tienda, local | 8.453.769 | `330b3cc26b95036f60d4fb4a39554c8f293c17a1ecf38d65e94c3a6c0a27616d` |
| APK Debug, local | 29.131.081 | `e385f80e92e8faf66d70bbf91f12b11efb044cea9d68ff5eba5a57624b68d425` |

El APK anterior medía 5.546.255 bytes. El incremento neto fue de 42.449 bytes (0,77 %) con nuevos recursos y funciones. La variante Release mantiene R8, reducción de recursos y las cuatro arquitecturas. El DEX y las bibliotecas del APK y del bundle coinciden. El DEX coincide también con las salidas de control sin firmar. Se archivó un mapa R8 privado al comprobar que ambos mapas eran idénticos. El identificador de Debug coincide con el oficial y su certificado difiere. Solo usarlo en pruebas aisladas.

## Compatibilidad del cliente

- **3.6.0 y 3.7.0** conservan un destino de ejemplo en su consulta. Para esas instalaciones, usar la descarga oficial y la instalación encima de la app existente. La coincidencia del certificado de 3.7.0 no prueba todas sus migraciones.
- **4.0.0** apunta al endpoint correcto según el código. Falta una actualización instalada desde ese binario.
- **4.0.1 y 4.1.0** pasaron 19 casos cada una con respuestas de GitHub simuladas y metadatos del APK definitivo. Para 4.0.1 se probaron además 16 casos del instalador con HTTP y clases Android simuladas, lectura de APK con aapt2 y validación real de firmas. Se verificaron desconexión, redirecciones, truncamiento, cancelación, hash inválido, permisos, progreso y rechazo de paquetes incompatibles. El instalador del sistema se probó por separado en AVD. [Detalle por caso](validacion.json).
- **4.1.1** exige un único APK subido a la ruta oficial para la versión anunciada, hasta 150 MiB, con digest SHA-256 y longitud coincidente. Se valida la firma, el paquete, la versión superior y la ausencia de la marca Debug. La instalación queda sujeta a las autorizaciones de Android.

### Puerta de publicación

El único APK de la versión será `SoundFlow-4.1.1.apk`. Se adjuntan el inventario de terceros y un manifiesto SHA-256 exclusivo de los archivos de distribución. El manifiesto privado de entrega también contiene el AAB y Debug. Conservar aparte el borrador 4.1.0. El actualizador consulta releases/latest y descarta borradores y preliminares. El archivo app/update.json no es el origen de distribución.

1. Revisar el PR y obtener autorización explícita del titular. Antes de publicar, confirmar que la integración mantiene los árboles de app, Gradle y soundflow-core de ac651ef y que CI sigue válida.
2. Después de la autorización, integrar sin reescribir el historial y fijar v4.1.1 al código compilado. Revisar el destino del borrador antes de hacerlo estable. Comprobar el digest del único APK y que GitHub lo identifica como latest.
3. Desde un emulador con 4.0.1 pública comprobar en Ajustes el aviso, las novedades, descarga, permiso e instalación. Verificar datos, reproducción, inspector y que no se vuelve a ofrecer la misma versión. Esta prueba pública queda pendiente.
4. Ante regresión, detener la promoción, preservar los datos y emitir una corrección con código mayor. Evitar degradaciones y desinstalaciones.

### Registro de desarrollador Android

Android Studio advirtió que el paquete no figura registrado por un desarrollador verificado. La firma demuestra continuidad local. La verificación de identidad se gestiona por separado. Según la [guía oficial](https://developer.android.com/developer-verification/guides) y las [preguntas frecuentes](https://developer.android.com/developer-verification/guides/faq), la primera fase desde el 30 de septiembre de 2026 afecta a tiendas participantes en Brasil, Indonesia, Singapur y Tailandia en dispositivos certificados con Android 8 o posterior. Se prevé ampliación en 2027. No se identificó una fecha específica para Colombia ni una garantía universal para la instalación directa desde GitHub.

Para distribución amplia fuera de Play, el titular puede evaluar [Android Developer Console](https://developer.android.com/developer-verification/guides/android-developer-console). La cuenta completa tiene una tarifa de referencia de 25 USD y la modalidad limitada admite hasta 50 dispositivos. Revisar condiciones al iniciar el trámite. Para una futura tienda Play comprobar por separado Play Console, API objetivo vigente, política de datos, pruebas y continuidad de la firma distribuida.

Si se solicita [prueba de titularidad](https://support.google.com/android-developer-console/answer/16640821?hl=en), elegir el paquete existente y el certificado público correcto. Generar el archivo de registro indicado por la consola únicamente en una compilación aislada, firmarla con el mismo asistente y entregar la prueba solo por el canal de la consola. No reutilizar esa compilación como versión pública. No se inició ningún registro, pago ni envío a tienda.
