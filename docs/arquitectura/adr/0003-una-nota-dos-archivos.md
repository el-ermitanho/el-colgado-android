# ADR 0003: una nota, dos archivos

**Estado:** aceptada.

## Contexto

Lo más importante es no perder una nota, aunque la app se cierre mientras graba. Serán cientos de notas, no miles.

## Decisión

Cada nota es `<id>.nota` (texto, formato `Properties` de Java) y `<id>.wav`, en el almacenamiento interno. Se escribe en un temporal y se renombra, así nunca queda a medias. Sin base de datos.

## Consecuencias

- Una nota dañada no afecta a las demás, y se omite sin borrarla.
- Se prueba en la JVM, sin celular.
- Todas las notas se leen al abrir. Si algún día fueran miles, habría que pasar a una base de datos.
