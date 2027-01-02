# Ensayo digital reproducible

![Ocho transferencias medidas, error y conmutación](respuesta.svg)

Desde el repositorio, ejecutar `python docs/4.3/advanced-equalization/measure.py` con Rust, Cargo y NumPy instalados. La [rutina Python](measure.py) compila el [ejemplo de medida](../../../soundflow-core/examples/measure_eq.rs) y transmite señales sintéticas por entrada estándar. Usa la misma implementación de Chain que el puente Android. El cálculo independiente emplea prototipos analógicos y sustitución bilineal predeformada con la tangente del cociente entre frecuencia y muestreo. Nunca lee las tablas internas de Rust. [Valores sin redondear](medicion.json).

## Condiciones y tolerancias

Impulso de amplitud 1/16 y 65 536 muestras mono F32 a 48 kHz. El primer bloque de silencio estabiliza la transición. Los filtros individuales usan centro de 1 kHz y Q 0,8, con +6 dB en los tipos que aceptan nivel. La cascada combina dos campanas a 850 y 1150 Hz de +6 y +5 dB con Q 1,6 y 1,4 y un estante grave de −3 dB a 180 Hz con Q 0,71. La referencia de compensación calcula el máximo en 400 001 puntos y obtiene 9,158071 dB.

| Control | Límite | Observado |
| --- | ---: | ---: |
| Diferencia compleja máxima, incluida la muesca | 5 × 10⁻⁵ | 1,87 × 10⁻⁷ |
| Magnitud para referencia ≥ −60 dB | 0,002 dB | 0,000303 dB o menos |
| Fase para referencia ≥ −60 dB | 0,01° | 0,000610° o menos |
| Error de muestra en ruido, mezcla y barrido | 2 × 10⁻⁶ | 5,39 × 10⁻⁹ o menos |
| Silencio | salida nula | 0 |
| Salto máximo en DC al entrar y salir | 0,001 de escala completa | 0,000237 o menos |
| Armónicos 2 a 20 relativos al fundamental | 10⁻⁵ | 3,73 × 10⁻⁸ o menos |
| Bypass estable | igualdad binaria | coincidencia |

Los límites son criterios de regresión digital. Admiten el redondeo de F32 y el muestreo de la envolvente del margen. En los ceros profundos, la fase y el error relativo dejan de tener significado estable. Por eso se usa el error complejo absoluto en todos los bins. El umbral temporal de 2 × 10⁻⁶ es menor que una décima del paso PCM16. La prueba de salto usa DC 0,125 y exige menos de una milésima de escala por muestra para detectar una conmutación abrupta. No garantiza inaudibilidad. La prueba armónica establece un techo de −100 dB en amplitud. Usa el último segundo de dos de una senoide de 1 kHz y amplitud 0,09 en cinco tipos de filtro y la cascada sin compensar. Se excluye el cociente de la muesca porque elimina el fundamental.

Los vectores temporales usan ruido blanco, rosa con potencia inversa a la frecuencia, cuatro tonos y un barrido de 20 a 19 820 Hz. Incluyen comparación de las muestras con la convolución de referencia en frecuencia con relleno de ceros. Las [pruebas de Rust](../../../soundflow-core/tests/cascade.rs) añaden tasas entre 8 y 384 kHz, polos, mezcla, clips, extremos de Q, cancelación de bandas planas, edición rápida y aislamiento de canales en PCM16 y F32. Las [pruebas Android](../../../app/src/androidTest/java/com/example/comarleyaetheraudio/data/EqRendererTest.kt) comprueban el enlace JNI, alineación, memoria compartida, respuesta al cambio de frecuencia, ganancia, muesca, flush y bypass. La medición es digital y deja al DAC, los transductores y la percepción fuera de su alcance.
