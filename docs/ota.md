# Publicación OTA

Cada push a `main` prueba, firma y publica El Colgado. El Mazo lee [`versions.json`](https://el-ermitanho.github.io/versions.json) y ofrece la actualización.

- APK: <https://github.com/el-ermitanho/el-ermitanho.github.io/releases/download/el-colgado-ultima/el-colgado.apk>
- `versionCode` es el número de commits de `main`; `versionName` se cambia a mano en `app/build.gradle.kts`.
- En un PR no se firma ni se publica nada.
- En el PC, el release queda sin firmar.

## Secretos

En el repo, Settings → Secrets and variables → Actions:

| Secreto | Qué es |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | El archivo `.jks` en base64 |
| `RELEASE_KEYSTORE_PASSWORD` | Contraseña del archivo |
| `RELEASE_KEY_ALIAS` | Alias de la llave |
| `RELEASE_KEY_PASSWORD` | Contraseña de la llave |
| `PAGES_PUSH_TOKEN` | Token con `Contents: Read and write` solo sobre `el-ermitanho/el-ermitanho.github.io` |

Si falta alguno, la publicación falla y dice cuál.

## La llave

Debe ser siempre la misma: si se pierde o se cambia, hay que desinstalar la app y se borran las notas. Guarda una copia fuera del PC y nunca la subas al repo.

Por lo mismo, pasar de un APK de prueba al publicado exige desinstalar una vez.
