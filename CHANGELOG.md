# Stone Lite 1.0.0

- **Editar etiquetas** (decisión del dueño): nombre, artista, álbum, artista del álbum, género, año, pista y carátula de
  archivos MP3, M4A, FLAC y OGG, escritos dentro del archivo sin tocar el audio (jaudiotagger, LGPL 2.1). Antes de
  cambiar nada pregunta Android (canciones del índice del teléfono, Android 11+) o la app (canciones de una carpeta
  elegida). «Deshacer el último cambio» devuelve los valores anteriores con la misma confirmación. En Android 8–10 solo
  se editan las canciones de una carpeta elegida. Se abre con el lápiz del menú de la canción o de la selección.
- **Copia de seguridad local** (Ajustes › Copia de seguridad): guarda en un archivo que eliges listas, favoritas,
  reproducciones, letras, archivos ocultos, ecualizador y ajustes; restaurar pregunta antes de reemplazar. Nada sale a
  internet.
- **Ocultar audios cortos o pequeños** (Ajustes › Escanear): duración mínima y tamaño mínimo; lo oculto se ve y se
  devuelve en Archivos ocultos.
- **Listas**: orden manual de las canciones y «Guardar la cola como lista» en la cola.
- **Ecualizador**: todos los preajustes tienen valores nuevos y propios, explicados en `ECUALIZADOR.md`. Quien ya tenía
  barras guardadas las conserva hasta que toque otro preajuste.
- **Video**: fotograma de vista previa al arrastrar la barra de tiempo (el candado táctil ya existía).
- **Escritorio**: widget nuevo de 4×1 (además del 4×2) y acceso directo «Mezclar todo» al mantener pulsado el icono.
- **Textos legales** (es/en): copia local, edición de etiquetas y licencia de jaudiotagger.
- **Firma**: la misma que 0.2.0, así que se actualiza encima sin desinstalar.

# Stone Lite 0.2.0

- **Nombre en la pantalla de inicio:** el icono ahora dice «Stone Lite» (antes «Stone»), en los 61 idiomas.
- **Grabaciones ocultas:** las grabaciones de voz y de llamadas (carpetas como Recordings, Call, Grabaciones o notas de
  voz de WhatsApp, nombres como «Grabación 001» o «PTT-…-WA…», y lo que Android 12+ marca como grabación) ya no aparecen
  en la biblioteca. El archivo sigue en el teléfono.
- **Ocultar:** el menú de la canción tiene «Ocultar», encima de «Borrar», para lo que el filtro no detecte.
- **Ajustes › Archivos ocultos:** lista lo oculto (con su número) y «Mostrar» lo devuelve a la biblioteca; una grabación
  que muestras no se vuelve a ocultar sola.

# Stone Lite 0.1.0

- **Primera versión en la Tienda:** el reproductor ligero de música y video de la familia, con ExoPlayer (Media3) y
  los formatos que Android ya decodifica (MP3, M4A/AAC, FLAC, OGG/Opus, WAV; MP4, MKV, WebM, MOV…), sin convertir nada.
- **Se instala junto a Stone:** su identificador es `com.zirakusa.stonelite`, así que no toca la biblioteca ni los ajustes de Stone.
- **Sin MCP ni asistentes:** no se conecta con Arka ni con ningún servicio.
