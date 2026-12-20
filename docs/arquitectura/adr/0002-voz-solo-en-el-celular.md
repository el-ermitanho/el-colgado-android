# ADR 0002: la voz se transcribe solo en el celular

**Estado:** propuesta, a la espera de que el usuario la confirme.

## Contexto

El encargo prefiere el reconocedor del dispositivo y pide avisar si el del sistema puede usar la red. El del dispositivo acertó 10 de 10 frases ([ADR 0001](0001-transcribir-desde-wav.md)).

## Decisión

Usar únicamente el reconocedor del dispositivo. No hay respaldo con el del sistema, que podría enviar la voz por internet.

## Consecuencias

- Funciona en modo avión y la voz no sale del celular.
- Si falta el español, la nota espera con su audio y la app ofrece descargarlo.
- En Android 12 o anterior las notas quedan «sin transcribir».
