# Stone-lite

Reproductor de música y video para Android, hecho con Kotlin y Jetpack Compose. Reproduce los archivos que ya están en tu teléfono con **ExoPlayer (Media3)** y los formatos normales que Android decodifica, tal como son, sin convertir nada.

Stone-lite es una versión separada de Stone: no tiene MCP, ni conexión con asistentes, ni motor propio, ni formatos propios, ni conversor. Su identificador es `com.zirakusa.stonelite` y se instala junto a Stone sin tocar sus datos.

## Formatos

- **Audio:** MP3, M4A/AAC, FLAC, OGG/Opus, WAV.
- **Video:** MP4, M4V, MKV, WebM, MOV, 3GP.

Lo que Android no decodifica no se reproduce.

## Abrir y compilar

Abre esta carpeta en Android Studio con JDK 21 y Android SDK 35 (Build Tools 35.0.0). No necesita Node, Rust ni un servidor.

```sh
./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

En Windows usa `gradlew.bat`. El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

Para la Tienda de la familia: `./gradlew :app:assemblePreview` (firma de la familia) y copia
`app/build/outputs/apk/preview/app-preview.apk` a `StoneLite-<versión>.apk` en la raíz (borra el anterior; Git LFS lo
guarda). Anota la versión en `CHANGELOG.md`; la Tienda la toma de `main` sola.

Las pruebas no usan internet. `lintDebug` debe terminar sin avisos nuevos (hoy solo queda el aviso `SelectedPhotoAccess` del manifiesto, que ya existía).

## Organización

```text
core/                 Modelos y reglas en Kotlin puro, sin Android; pruebas JVM
app/src/main/java/com/zirakusa/stone/nativeapp/
├── MainActivity.kt   Entrada de Android
├── data/             Carpetas, metadatos, carátulas, letras, ajustes
├── feature/          Pantallas: biblioteca, reproductor, ajustes
├── playback/         Servicio de reproducción, ExoPlayer y sesión de Android
└── ui/               Armazón de la app y tema
```

Más detalle en [`ARQUITECTURA.md`](ARQUITECTURA.md). Las reglas para trabajar en el código están en [`AGENTS.md`](AGENTS.md).

## Estado

Stone-lite es una primera versión. Está comprobado con pruebas unitarias y compilación, pero **aún no se ha probado la reproducción en un teléfono real**. Pendiente de verificar en dispositivo:

- reproducción de cada formato listado;
- ecualizador y refuerzo de volumen sobre la sesión de ExoPlayer;
- consumo de memoria.

Funciones que Stone tenía y Stone-lite no tiene: editar etiquetas dentro del archivo (Android no escribe etiquetas de MP3 o FLAC), leer letras embebidas, cortar tonos, avisos de música nueva por el catálogo, conversión a formatos propios y todo lo relacionado con MCP o asistentes.

## Licencia

Pendiente de definir para este repositorio.
