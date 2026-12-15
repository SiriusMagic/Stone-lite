# Arquitectura de Stone-lite

Paquete base: `com.zirakusa.stone.nativeapp` (módulo `app`) y `com.zirakusa.stone.core` (módulo `core`, Kotlin puro sin Android).
La carpeta de cada archivo coincide con su `package`.

```text
core/                    Lógica pura y probada sin Android (letras, Song, idioma, ritmo…)
app/…/nativeapp/
├── MainActivity.kt      Única Activity
├── ui/                  Armazón de la app
│   ├── StoneApp.kt      Navegación
│   ├── theme/           Colores, tema y look personalizado
│   ├── components/      Piezas visuales compartidas
│   └── system/          Barras del sistema, sacudida, superposición de volumen
├── feature/             Pantallas, una carpeta por función visible
│   ├── library/         Biblioteca: pantalla, ViewModel, components/ y video/
│   ├── player/          Reproductor: pantalla, controles, lyrics/, sheets/, tags/, video/
│   ├── settings/        Ajustes: feedback/, look/
│   └── onboarding/
├── playback/            Reproducción (sin interfaz)
│   ├── StonePlaybackService.kt   Único dueño de la reproducción   ⚠ componente de Android
│   ├── StoneWidgetProvider.kt    Widget del escritorio             ⚠ componente de Android
│   ├── engine/          StonePlayer (interfaz) y ExoStonePlayer (ExoPlayer)
│   ├── control/         ViewModel, transiciones, modo de ahorro
│   ├── session/         Sesión de medios de Android
│   ├── audio/           Volumen, ecualizador, refuerzo, género
│   └── diagnostics/
└── data/
    ├── persistence/     Base de datos y ajustes
    └── library/
        ├── NotificationAlarmReceiver.kt   ⚠ componente de Android
        ├── scan/        Carpetas, formatos aceptados, metadatos (MediaInfo)
        ├── artwork/     Carátulas y fotogramas de video
        ├── lyrics/      Letras (archivos junto a la canción, LRCLIB)
        ├── tags/        Lectura de metadatos de video
        ├── user/        Listas, favoritos, borrado de archivos
        ├── web/         Peticiones a internet con pausa entre llamadas
        └── notifications/   Resúmenes de archivos nuevos y recordatorios
```

## Reglas

1. **Dependencias en una sola dirección:** `feature` → `playback` / `data` → `core`.
   `data` y `playback` nunca importan `feature` ni `ui`.
2. **Una carpeta por función visible.** Una pantalla nueva va en `feature/<función>/`; si crece, se divide por tema.
3. **Solo ExoPlayer reproduce.** Todo lo que toque la reproducción pasa por `StonePlayer`; las pantallas no hablan con ExoPlayer directamente.
4. **No mover ni renombrar** `MainActivity`, `StonePlaybackService`, `StoneWidgetProvider` ni `NotificationAlarmReceiver`:
   Android los recuerda por su nombre completo.
5. **Sin código oculto:** lo que la app no usa se borra. Nada de interruptores sin pantalla.
6. **Internet solo para** búsqueda de letras (LRCLIB), navegador de letras, informes que la persona envía y el enlace para calificar.
