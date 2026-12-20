# ADR 0004: dos íconos, una captura

**Estado:** propuesta, a la espera de la prueba en el celular.

## Contexto

Cada opción necesita ícono, atajo, widget y mosaico, y debe poder abrirse por su nombre con el asistente. Las dos usan la misma `CapturaActivity`.

## Decisión

Dos `activity-alias` en el manifiesto, `ColgarDuda` y `GuardarDireccion`. Todas las formas de abrir la captura pasan por uno de ellos, y su nombre dice qué se guarda.

Si se toca un acceso mientras otra captura sigue abierta: cuando la anterior ya contestó, empieza una nueva; si no, sigue la que va.

## Consecuencias

- Los alias son exportados, como todo ícono: otra app puede abrir la captura, pero no pasarle datos ni recibir lo grabado.
- La app muestra tres íconos, pero el asistente de Google no los distingue: pide la entrada principal de la app (comprobado el 2026-12-19). Esa entrada es `EntradaActivity` (categoría `INFO`): si la abre el asistente, empieza «Colgar duda»; si la abre otra app, muestra la bandeja.
- Con la voz, una dirección se guarda empezando la nota con «dirección»: el clasificador ya lo entiende.
- Cambiar el nombre de un alias rompe los accesos ya puestos en la pantalla de inicio.
