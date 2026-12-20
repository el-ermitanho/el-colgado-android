# ADR 0001: transcribir desde un WAV propio

**Estado:** aceptada el 2026-12-19, con la prueba en un celular con Android 16.

## Contexto

La nota necesita el audio y el texto. `SpeechRecognizer` no entrega de forma fiable el audio que escucha, y dos grabaciones simultáneas del micrófono pueden quedar en silencio.

## Decisión

Grabar un WAV de 16 kHz mono con `AudioRecord` y, desde Android 13, pasarlo al reconocedor con `EXTRA_AUDIO_SOURCE`. Se usa el reconocedor del dispositivo, con el audio a ritmo real y por segmentos.

## Cómo se comprueba

Un reconocedor puede ignorar el archivo y abrir el micrófono. Por eso, mientras transcribe se dice en voz alta una frase distinta: si aparece, la prueba falla.

Un modo aprueba si, de 10 frases, al menos 9 devuelven el texto del WAV y 8 aciertan la primera palabra, que es la que clasifica la nota.

## Resultado

Las mismas 10 grabaciones, por cada modo del reconocedor del dispositivo (`es-US`). Se corrieron de forma automática, sin decir la frase distinta: el texto correcto solo podía salir del archivo.

| Modo | Textos bien | Primera palabra bien | Tiempo por frase |
|---|---|---|---|
| De golpe | 9 | 8 | 1,5 s |
| De golpe, por segmentos | 9 | 8 | 1,5 s |
| A ritmo real | 10 | 9 | lo que dura el audio + 1 s |
| **A ritmo real, por segmentos** | **10** | **9** | lo que dura el audio + 1 s |

Todos aprueban. A ritmo real acierta más, y por segmentos conserva el texto cuando hay pausas.

Lo que se aprendió:

- El resultado final puede llegar vacío aunque los parciales traigan el texto: hay que recoger ambos (`TextoOido`).
- El servicio ignora una sesión que empieza justo al cerrar la anterior: se transcribe una a la vez, con 1 s de pausa.
- Si el audio acaba en seco, se pierde la última palabra: se añade 1 s de silencio al enviarlo. Con eso también mejoró la primera palabra que fallaba.
- Escribir en la tubería se bloquea si nadie la lee: se escribe sin bloqueo para poder cancelar.

## Consecuencias

- El español del dispositivo puede no estar descargado: la app debe ofrecer la descarga y transcribir después.
- La primera palabra puede fallar (1 de 10): el tipo de la nota debe poder corregirse a mano.

- En Android 12 o anterior, o si el reconocedor no lo admite, la nota queda «sin transcribir», con su audio y texto editable.
- El audio nunca depende de que la transcripción funcione.
