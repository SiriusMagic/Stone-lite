# Trabajo sobre Stone-lite

- Lee primero `ARQUITECTURA.md` y abre solo los archivos que necesites. Si un archivo pasa de ~200 líneas, busca la función con grep.
- Carpetas según `ARQUITECTURA.md` (carpeta = package). Evita archivos monolíticos.
- Reproducción: todo pasa por `StonePlayer` (`playback/engine`). Solo el servicio posee el reproductor.
- No añadir formatos propios ni motores de conversión. Stone-lite reproduce lo que Android decodifica, tal como está.
- Editar etiquetas (nombre, artista, álbum, artista del álbum, género, año, pista y carátula) está permitido por decisión del dueño (1.0.0): solo en el sitio con jaudiotagger, sin recodificar el audio, siempre con confirmación (diálogo de Android o pregunta de la app) y con «Deshacer». Toda escritura pasa por `SafeFileReplace` (copia, marca, verificación y recuperación al abrir).
- No añadir MCP, IPC, conexiones con asistentes ni claves de servicios.
- No dejar código ni ajustes que la app no muestre: si no se usa, se borra.
- Texto visible en `res/values/strings.xml`; colores compartidos en `ui/theme`.
- No iniciar escaneos desde un temporizador periódico. Conservar el índice anterior si un escaneo falla.
- Pruebas: `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`. Deben pasar todas; no desactivar ninguna.
- Un aviso de lint solo se suprime con motivo escrito junto a la supresión, y solo en el punto exacto.
- Textos legales en `app/src/main/assets/legal/`: si cambia lo que la app hace con datos o internet, actualízalos en español e inglés.
