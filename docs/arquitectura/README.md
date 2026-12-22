# Arquitectura

## Visión

Dos opciones distintas con la misma captura por voz:

- **Colgar duda:** importa lo que se dice. Se responde y se resuelve después.
- **Guardar dirección:** importa el punto. La voz le pone nombre.

Primero se guarda el audio; el texto y la ubicación se completan después, si se puede.

## Hoy (etapa 5)

```mermaid
flowchart LR
    X[Íconos, atajos, widgets y mosaicos] -->|duda o dirección| C[CapturaActivity]
    B[BandejaActivity] -->|duda o dirección| C
    C --> VM[CapturaViewModel]
    VM --> M[Microfono] --> G[Grabadora]
    VM --> U[Ubicador]
    VM --> A[Avisos: pitido y voz]
    G --> W[(audio .wav)]
    VM --> N[Notas] --> D[(datos .nota)]
    U --> N
    Cola --> T[Transcriptor] --> R[[Reconocedor del celular]]
    W --> T
    Cola --> N
    B --> BVM[BandejaViewModel: lista, detalle, mapa y ajustes] --> N
    B -->|si la persona lo pide| E[[Claude y El Carro]]
    BVM -->|solo el mapa usa internet| O[[OpenStreetMap]]
```

1. La nota se crea en disco **antes** de grabar; el audio se escribe a medida que llega.
2. El texto y el punto la completan después, en cualquier orden.
3. Si la app se cierra a la mitad, al volver a abrir se repara el audio y se transcribe lo pendiente.

Las reglas (clasificar, fin por silencio, qué punto elegir, qué contestar, cuándo descartar) están en `logica`, con pruebas.

## Amenazas

| Amenaza | Qué se hace |
|---|---|
| El reconocedor envía la voz por internet | Solo se usa el del dispositivo ([ADR 0002](adr/0002-voz-solo-en-el-celular.md)) |
| El registro filtra lo dictado o la ubicación | Solo estados, tiempos y códigos. De los errores, tipo y lugar, nunca el mensaje. Sin logcat |
| El servidor del mapa sabe qué zona se mira | Solo se conecta al abrir el mapa, que lo avisa. Nunca recibe las notas |
| Alguien toma el celular bloqueado | La captura va en su propia tarea y nunca muestra lo dictado ni las notas |
| Otra app lee audios o notas | Almacenamiento interno y `allowBackup=false` |
| Otra app abre componentes exportados | La pantalla principal, «Enviar registro» (la usa El Mazo), los dos íconos de captura, la entrada del asistente y los mosaicos, que solo puede usar el sistema. Ninguno recibe datos |
| Otra app abre la captura sin que la persona quiera | Se ve y suena el pitido; lo grabado queda solo en esta app ([ADR 0004](adr/0004-dos-iconos-una-captura.md)) |
| Alguien publica un APK falso como actualización | Llave de firma solo en los secretos de GitHub; los PR no la reciben. El CI rechaza un APK sin firma o con la llave de depuración ([publicación](../ota.md)) |
| Se comparte más de lo que se quería | El texto sale solo al tocar el botón. La ubicación se pregunta y por defecto no va. Si falta Claude o El Carro, la persona elige la app |

## Decisiones

- [ADR 0001: transcribir desde un WAV propio](adr/0001-transcribir-desde-wav.md)
- [ADR 0002: la voz se transcribe solo en el celular](adr/0002-voz-solo-en-el-celular.md)
- [ADR 0003: una nota, dos archivos](adr/0003-una-nota-dos-archivos.md)
- [ADR 0004: dos íconos, una captura](adr/0004-dos-iconos-una-captura.md)
