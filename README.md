# XII · El Colgado

App Android para guardar con la voz, sin mirar la pantalla, una **duda** que revisar después o la **dirección** donde estás.

**Estado:** etapa 5. Graba, ubica, guarda, transcribe y clasifica; las notas se escuchan, corrigen, resuelven, ven en el mapa y envían a Claude o a El Carro. Se actualiza desde El Mazo.

«Colgar duda» y «Guardar dirección» tienen cada una su ícono, atajo, widget de 1×1 y mosaico de ajustes rápidos.

## Módulos

- `app`: todo lo que depende de Android.
- `logica`: reglas en Kotlin puro, con pruebas y mutación (PIT, mínimo 90 %).

## Compilar

Con el JDK de Android Studio en `JAVA_HOME`:

```powershell
.\gradlew.bat :logica:test :logica:pitest assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/`.

## Documentación

- [Arquitectura, amenazas y decisiones](docs/arquitectura/README.md)
- [Publicación y actualizaciones](docs/ota.md)
