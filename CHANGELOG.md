# Stone Lite 1.0.1

Solo correcciones (versionCode 4), traídas del guardado seguro de Stone 1.9.1 sin nada de MCP.

- **Guardar etiquetas, cuando falla todo:** si no se puede guardar y tampoco devolver el archivo a como estaba, ahora
  lo dice («Stone Lite guarda su copia de seguridad y lo devolverá al volver a abrirse») y conserva la copia y la marca
  para la próxima apertura, en vez de dar el archivo por devuelto. Si escribir la marca falla, la copia de seguridad se
  borra y el archivo no se toca.
- **Archivo que no se puede recuperar:** si una edición se cortó y su copia de seguridad ya no existe, Stone Lite lo
  dice con el nombre del archivo; tras «Entendido» se puede volver a editar. Hasta entonces, un guardado nuevo de ese
  archivo se rechaza con un mensaje claro en vez de escribir encima.
- **Limpieza al abrir:** las copias de seguridad sin marca (la app se cerró entre copiar y marcar; el archivo no se
  tocó) se borran; una copia cuya marca existe se conserva aunque esa marca no se pueda leer. La limpieza y la
  recuperación van fuera del hilo principal, la limpieza primero, y nunca borran la copia de un guardado en curso.
- **Mensajes de error claros** al guardar etiquetas: sin espacio, devuelto como estaba, pendiente de devolver o edición
  anterior a medias, en los 61 idiomas.
- **«Guardar copia» encima de un archivo que ya existía:** lo que tenía se guarda un momento en la caché privada y se
  vuelve a escribir si la copia nueva falla; el mensaje dice si se conservó o se perdió. Si ese archivo no se pudo leer
  antes, no se da por vacío: el mensaje avisa de que su contenido anterior puede haberse perdido. Un archivo de más de
  20 MB no se reemplaza. La copia se comprueba entera en memoria (formato, versión y cada dato) antes de escribirla.
- **Privacidad (es/en):** la copia editada temporal, la copia de seguridad del archivo y lo que se guarda un momento al
  reemplazar una copia.
- Todo lo que escribe en un archivo de la persona (etiquetas y su «Deshacer») pasa por el guardado seguro; las letras
  dentro del archivo solo se leen.
- **No probado en un teléfono real:** nada de 1.0.1. Las pruebas son unitarias y Robolectric (fallos simulados en cada
  paso, cierre a mitad, recuperación, marca ilegible, archivo no legible, archivo demasiado grande) y lint.

# Stone Lite 1.0.0

- **Editar etiquetas** (decisión del dueño): nombre, artista, álbum, artista del álbum, género, año, pista y carátula de
  archivos MP3, M4A, FLAC y OGG, escritos dentro del archivo sin tocar el audio (jaudiotagger, LGPL 2.1). Antes de
  cambiar nada pregunta Android (canciones del índice del teléfono, Android 11+) o la app (canciones de una carpeta
  elegida). «Deshacer el último cambio» devuelve los valores anteriores con la misma confirmación. En Android 8–10 solo
  se editan las canciones de una carpeta elegida. Se abre con el lápiz del menú de la canción o de la selección.
  Guardar nunca deja el archivo roto: antes de tocarlo comprueba que hay espacio y hace una copia en el espacio privado
  de la app; escribe, comprueba tamaño y huella (SHA-256) y solo entonces borra la copia. Si algo falla devuelve el
  original al momento; si la app se cierra a mitad, al abrirla de nuevo lo devuelve (y pide otra vez el permiso si
  Android lo quitó). «Deshacer» se apunta solo cuando el guardado salió bien; guarda la carátula anterior si no pasa de
  2 MB y el historial ocupa como mucho 20 MB.
- **Copia de seguridad local** (Ajustes › Copia de seguridad): guarda en un archivo que eliges listas, favoritas,
  reproducciones, letras, archivos ocultos, ecualizador y ajustes; restaurar pregunta antes de reemplazar. Nada sale a
  internet. La copia se prepara entera en memoria antes de escribir el archivo, y si no se puede guardar lo dice. Las
  carpetas elegidas y las imágenes propias no viajan (son de esta instalación). Las canciones se guardan con su
  dirección en el teléfono (`content://`): en el mismo teléfono vuelven a encontrarse; en otro, las que no estén se
  saltan sin dar error.
- **Ocultar audios cortos o pequeños** (Ajustes › Escanear): se ocultan los audios que duran el mínimo o menos, o que
  pesan menos del tamaño mínimo; lo oculto se ve y se devuelve en Archivos ocultos. Los videos no se filtran.
- **Listas**: orden manual de las canciones y «Guardar la cola como lista» en la cola.
- **Ecualizador**: todos los preajustes tienen valores nuevos y propios, explicados en `ECUALIZADOR.md`. Quien ya tenía
  barras guardadas las conserva hasta que toque otro preajuste; con «Según el género» encendido, cada canción sigue
  recibiendo el preajuste de su género (ya con los valores nuevos).
- **Video**: fotograma de vista previa al arrastrar la barra de tiempo, y «Cambiar encuadre» suma 16:9 y 4:3 (el
  candado táctil ya existía).
- **Letras**: «Importar archivo .lrc o .txt» en el editor de letras (UTF-8, UTF-16 o Latin-1), y se leen las letras
  guardadas dentro del archivo (MP3, M4A, FLAC, OGG) cuando la canción no tiene otras.
- **Escritorio**: widget nuevo de 4×1 (además del 4×2) y acceso directo «Mezclar todo» al mantener pulsado el icono.
- **Textos legales** (es/en): copia local, edición de etiquetas y licencia de jaudiotagger.
- **Firma**: la misma que 0.2.0, así que se actualiza encima sin desinstalar.
- **Limpieza**: fuera restos heredados (conversor, «recomendada del día», contenedor propio de video y textos de MCP).
  Android puede seguir pidiendo «reproducir desde la búsqueda» (lo usa «Mezclar todo»); se resuelve en el teléfono.
- **No probado en un teléfono real:** la edición de etiquetas con el diálogo de Android y archivos reales (las pruebas
  automáticas usan archivos MP3, M4A, FLAC y OGG mínimos y fallos simulados), la recuperación tras un cierre a mitad de
  guardado, las letras dentro del archivo, el widget 4×1, la vista previa al buscar en video, la escala 16:9/4:3,
  arrastrar canciones en una lista, los diálogos de guardar y abrir (copia y letras), el filtro en una biblioteca real
  y cómo suenan los preajustes nuevos. Solo hay pruebas unitarias, Robolectric y lint.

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
