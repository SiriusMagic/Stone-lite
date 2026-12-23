# Mapa de código de Stone (Android)

Generado por `tools/update_map.py`. Lee este mapa, abre solo el archivo que necesitas y,
si es grande, busca con grep la función antes de leerlo entero.

## app/
- `MainActivity.kt` (123) Volume keys drive Stone's own overlay;

## app/data/library
- `FieldRules.kt` (44) Pure rules (no Android) of the fields people type in Stone, so the error can show right under the field and the Guardar / Crear button stays off while
- `NotificationAlarmReceiver.kt` (21) Fires the scheduled summary / reminder, and restores the alarms after a reboot or update.

## app/data/library/artwork
- `ArtworkLoader.kt` (154) Portadas y fotogramas:
- `CoverDownloader.kt` (78) Downloads a cover image from the internet (https only) and returns it as a JPEG of at most 1600 px, ready to embed in a file.

## app/data/library/lyrics
- `EmbeddedLyrics.kt` (47) Lyrics stored inside the song file (ID3 USLT, MP4 ©lyr, Vorbis/FLAC LYRICS), read with jaudiotagger only when the song is shown and only when the file
- `LrcLibClient.kt` (66) Lyrics found online:
- `LyricsIndex.kt` (54) Which songs have lyrics, for the "LETRAS" badge, the "Con letras" list and sorting.
- `LyricsMatcher.kt` (61) What to search for a song:
- `LyricsOverrides.kt` (39) User-entered lyrics are durable data and intentionally live outside the disposable library cache.
- `LyricsTextCleaner.kt` (27) Cleans lyrics copied from a web page:

## app/data/library/notifications
- `NewFilesNotifier.kt` (96) "Notificación de nuevos archivos":
- `NotificationScheduler.kt` (51) Ajustes › Notificaciones:

## app/data/library/scan
- `DeviceMediaScanner.kt` (102) Runtime permission needed to read every song and video indexed by Android.
- `FolderScanner.kt` (80) Uses Stone's selected SAF folder;
- `LibraryCache.kt` (67) Disposable index only;
- `LibraryFormats.kt` (29) Formatos que la biblioteca acepta (regla pura, sin Android).
- `LibraryRepository.kt` (126) [unreadable]:
- `MediaInfo.kt` (52) Ficha de un archivo normal (MP3, M4A, FLAC, MP4…) leída con las APIs de Android:
- `NotMusic.kt` (16) Files other apps leave in Android's media index that are not music, such as their automatic backups ("AutoBackup_20261115_205503821", album "All data
- `SongJson.kt` (59) Stable representation shared by the library cache and legacy app-private media index.

## app/data/library/tags
- `AudioTagWriter.kt` (208) What the editor shows of a file:
- `EditJournal.kt` (83) What a tag edit (fields and cover) replaced, so «Deshacer» can write it back.
- `MediaFileIo.kt` (188) Acceso a archivos para el editor de etiquetas:
- `SafeFileReplace.kt` (211) Replaces the bytes of a person's music file without ever leaving it broken (a tag edit or its undo):
- `TagSuggestions.kt` (34) A possible set of tags for a song, with how sure Stone is that it is the same song (0-1).
- `TagWriteConsent.kt` (20) Who confirms a tag edit before the file changes.
- `TitleCleaner.kt` (43) Leaves only the real song title in names copied from YouTube and similar sites:
- `VideoMetadata.kt` (215) Comma separated keywords, stored as the MP4 `keyw` tag.

## app/data/library/user
- `LibraryUserStore.kt` (78) Manual order (drag in the list):
- `PlaylistCoverStore.kt` (72) Copies selected playlist artwork into app-private storage so it remains available later.
- `RenameTemplate.kt` (50) Values a rename template can use for one item.
- `SongActions.kt` (69) Shares several songs or videos in one chooser.
- `SongDispositionStore.kt` (32) Ids whose file was removed from the device;
- `SongFileDeleter.kt` (30) Removes the physical media file.

## app/data/library/web
- `WebPacer.kt` (83) The service said "too many requests" (HTTP 429);

## app/data/persistence
- `CrashLog.kt` (43) Keeps the last crash on the phone ("Stone se detuvo"), so it can be read and sent from Ajustes › Diagnóstico.
- `LookImages.kt` (42) Private copies of images chosen in Personalizado (background, avatar, shortcut icon).
- `PlaybackDataStore.kt` (52) Optional extracted cover used to rebuild system media artwork after restart.
- `SafeDocumentWrite.kt` (65) Writes a finished copy into a document the person chose, which may already hold something (an older copy):
- `StoneBackup.kt` (106) Local copy of the person's data (Ajustes › Copia de seguridad):
- `StoneDatabase.kt` (99) Versioned source of truth for user-created Stone data.
- `StoneLanguages.kt` (83) Languages with a complete translation in res/values-xx (Spanish, res/values, is the default), named in their own language and in the order of Android'
- `StoneSettings.kt` (140) Last custom duration chosen in the sleep timer (minutes).

## app/feature/library
- `FolderLabel.kt` (10) Nombre corto de una carpeta elegida con el selector de Android (p.
- `LibraryOrdering.kt` (60) Ascending:
- `LibraryScreen.kt` (263) Folds the search bar while the list moves down and brings it back when it moves up (or is pulled at the top).
- `LibraryViewModel.kt` (236) Leyendo el índice guardado al abrir Stone:
- `LibraryViewState.kt` (17) Library order shared by the sort sheet and the library, so both stay in sync.
- `QuickActions.kt` (32) "Herramientas rápidas":

## app/feature/library/components
- `AlbumCard.kt` (57)
- `ArtistCard.kt` (54)
- `GenreCards.kt` (44) Card colours;
- `GenreSort.kt` (43) The orders of «Géneros»:
- `HiddenFilesSheet.kt` (70) Ajustes › Archivos ocultos:
- `HomeNavigationRail.kt` (75) Landscape rail, as clean as the portrait header:
- `LandscapeLibraryHeading.kt` (35)
- `LayoutSelector.kt` (68) Order of the single layout button:
- `LibraryContent.kt` (244) Callbacks used by long-press selection in the library lists.
- `LibraryEmptyState.kt` (28) Nothing in the library yet:
- `LibraryHeader.kt` (55) On top:
- `LibraryLayoutFrame.kt` (27) One content call site keeps the library alive when its surrounding layout changes.
- `LibrarySearch.kt` (44)
- `LibrarySelection.kt` (114) "N seleccionado" header with back and select-all, shown after a long press.
- `LibrarySheets.kt` (64)
- `LibrarySongRow.kt` (104) Songs sit straight on the background;
- `LibraryTabs.kt` (86) Videos holds every video;
- `PlaylistCards.kt` (93) Icon and tint in front of a smart playlist title.
- `PlaylistDetail.kt` (226) How the songs of one playlist are listed (the order they were added in is the default).
- `PlaylistEditor.kt` (174) What the playlist screens ask of the library (create returns the new id, or null when the name is blank).
- `PlaylistLibrary.kt` (149) How each automatic list fills up, for its empty state.
- `QuickToolsSheet.kt` (87) The header's wave button:
- `RecentlyDeletedSheet.kt` (172) Trash:
- `SelectionBadge.kt` (120) Medidas de un check de selección:
- `SelectionIcons.kt` (54) "Compartir":
- `SongGridCard.kt` (34) Song card of the "Grande" layout:
- `TrashFlight.kt` (121) Dónde está la papelera en pantalla.
- `TrashFlightRules.kt` (52) Una burbuja que viaja en curva desde el botón «Borrar» hasta la papelera.

## app/feature/library/video
- `VideoGridCard.kt` (208)
- `VideoLibraryContent.kt` (133)
- `VideoLibraryLayout.kt` (16) Presentation used by the portrait video library.
- `VideoSelection.kt` (53) Long-press selection for video grids/lists (Videos, Shorts, Movies).

## app/feature/onboarding
- `OnboardingScreen.kt` (91) First launch, drawn over the app so the library underneath is already loading:

## app/feature/player
- `ActivityLookup.kt` (13) The Activity behind a Compose context (rotation, brightness, picture-in-picture).
- `CompactPlayerControls.kt` (89)
- `JetFlight.kt` (143) Time the jet takes to go round Play;
- `JetFlightPath.kt` (55) Route of the jet that leaves the previous or next button when it is tapped:
- `LandscapePlayerPanel.kt` (89)
- `LandscapeVinylPlayer.kt` (193) One full turn of the record moves the song this far (like scratching a real vinyl).
- `LibraryPlaybackPane.kt` (80)
- `MiniPlayer.kt` (149)
- `MiniPlayerOptionsPanel.kt` (70) Right-side options panel used only by the horizontal mini player.
- `PlayerArtwork.kt` (63) Cover in the portrait player, in the shape chosen in Ajustes › Personalizado:
- `PlayerBackdrop.kt` (65) Two colours of a cover:
- `PlayerBarIcons.kt` (58) The two icons of the player's bottom bar, drawn to match the reference:
- `PlayerProgress.kt` (110) Where the thumb is while it is dragged (ms), then null:
- `PlayerScreen.kt` (228) Horizontal swipe changes tracks;
- `PlayerTransport.kt` (90) Shuffle · previous · PLAY · next · repeat.
- `SongTint.kt` (32) Colour taken from the current song's artwork, used by the queue and option sheets.

## app/feature/player/lyrics
- `LyricPhrase.kt` (45) One phrase on a single line, left aligned (or centred, in the player's glass pill).
- `LyricsAutoSearch.kt` (77) "Buscar automáticamente":
- `LyricsClock.kt` (97) The song's lyrics:
- `LyricsSearchBrowser.kt` (128) Search engines offered as chips;
- `LyricsSheet.kt` (245)
- `LyricsWebExtractor.kt` (60) Finds the lyrics on the page open in the lyrics browser.
- `PlayerLyricChip.kt` (86) Compact lyric window under the player controls:

## app/feature/player/sheets
- `PlayerSheetsHost.kt` (101) Shared by the full player and the home dock;
- `PlayerSheetsState.kt` (37) Item whose shared options menu is open;
- `PlayerToolsSheets.kt` (369) Song currently played as audio only;
- `QueueSheet.kt` (262) «Guardar la cola como lista»:
- `RecommendationsSheet.kt` (80) Songs to play after [current]:
- `SleepTimerSheet.kt` (134) Preset durations offered in the sheet (0 = off).

## app/feature/player/tags
- `AudioTagEditorSheet.kt` (184) «Editar etiquetas» of a song (MP3, M4A, FLAC, OGG):
- `MediaWriteGate.kt` (35) Runs a write action on a media file, first asking Android for write consent when the file comes from the device-wide MediaStore index (Android 11+).
- `TagEditorParts.kt` (101) Full-screen editor frame:
- `TagSafetyHost.kt` (80) When the screen starts, on a background thread:
- `TagSuggestDialog.kt` (91) Results of "Completar etiquetas":
- `VideoTagEditorSheet.kt` (163) "Editar información de video":

## app/feature/player/video
- `LandscapeVideoChrome.kt` (162) Which right-hand panel is open over the landscape video.
- `LandscapeVideoPreviewPanel.kt` (299) Video-specific preview used by the horizontal library layout.
- `PortraitVideoChrome.kt` (119) Portrait video controls:
- `StoneVideoView.kt` (109) Donde el motor pinta el video:
- `VideoControlPreferences.kt` (77) Secondary actions that can be shown below a video preview or player.
- `VideoControlRow.kt` (98) Renders the user-configurable secondary video actions in their saved order.
- `VideoGestures.kt` (221) Handles vertical brightness/volume adjustments and horizontal track changes.
- `VideoOptionsSheet.kt` (129) Video ⋮ menu.
- `VideoPlayers.kt` (82) Controls stay visible;
- `VideoPreferences.kt` (79) How the video is fitted inside its available bounds.
- `VideoSidePanels.kt` (146) ⋮ menu of the landscape video:
- `VideoTimeline.kt` (178) The frame under the thumb while the seek bar is dragged.

## app/feature/settings
- `AudioLevelSettings.kt` (115) The «in range» green of the loudness readings.
- `BackupHost.kt` (133) Which of the two buttons of Ajustes › Copia de seguridad was tapped;
- `LegalScreens.kt` (59) Where "Calificarnos" sends people until Stone is on Google Play.
- `LibraryScanSettings.kt` (63) Whole-device scanning (MediaStore + permission) and automatic rescans on open.
- `NotificationSettings.kt` (109) Ajustes › Notificaciones, in one place:
- `ReorderButton.kt` (72) A tap moves once;
- `ScanFilterSettings.kt` (49) Ajustes › Escanear › «Ocultar audios cortos o pequeños» ([ScanFilter]):
- `SettingsMiscDetails.kt` (74)
- `SettingsParts.kt` (42)
- `SettingsPlaybackDetails.kt` (191)
- `SettingsScreens.kt` (267) Languages Stone ships complete translations for (names in their own language).
- `SystemDiagnosticsDetail.kt` (227)
- `TransitionSettings.kt` (40) Reproducción sin pausas and Crossfade switches;
- `VideoControlSettings.kt` (80)

## app/feature/settings/feedback
- `CrashReportCard.kt` (41) Ajustes › Diagnóstico:
- `FeedbackFormParts.kt` (117) Visual pieces of the feedback form;
- `FeedbackReport.kt` (167)
- `ReportScreenshot.kt` (58) Captures what the user is looking at when they ask to report a problem, so they don't have to take a screenshot and attach it from the gallery.

## app/feature/settings/look
- `LookArtworkShape.kt` (64) The three shapes offered;
- `LookBackgroundEditor.kt` (68) Background photo options:
- `LookColorChoice.kt` (73) Two choices instead of a row of presets:
- `LookColorEditor.kt` (61) Mixer for the free accent colour:
- `LookColorPalette.kt` (51) Touch palette:
- `LookPreview.kt` (69) Live preview at the top of Personalizado:
- `LookSettings.kt` (175) Ajustes › Temas y personalización:
- `LookSettingsParts.kt` (73) Small building blocks shared by the Personalizado screens.
- `ThemeExtras.kt` (58) Top of "Temas y personalización":

## app/playback
- `ExternalOpen.kt` (55) «Abrir con Stone» from another app (Luma, a file manager):
- `ShuffleShortcut.kt` (43) «Mezclar todo» in the launcher's long-press menu on Stone's icon:
- `StonePlaybackService.kt` (442) Sole owner of playback:
- `StoneWidgetProvider.kt` (135) Home-screen player (4×2):
- `StoneWidgetStripProvider.kt` (5) Home-screen player as a 4×1 strip (cover, title, previous / play / next / favourite);
- `WidgetLook.kt` (49) Colours and states of the home-screen widget, kept apart from RemoteViews so they can be tested.

## app/playback/audio
- `AndroidVolumeMapper.kt` (33) Conversion between Android's discrete STREAM_MUSIC levels and Stone's native 0..100% display.
- `AudioGenreAnalyzer.kt` (35) Género y duración de una canción, desde las etiquetas del archivo (sin cargar el audio).
- `GenreEqualizer.kt` (48) Equalizer by genre:
- `PlaybackEqualizer.kt` (89) Read-only state used by the audio investigation;
- `PlaybackVolumeBoost.kt` (164) A percentage above 100 maps to a logarithmic gain;

## app/playback/control
- `PlaybackViewModel.kt` (669) [gain] is a software attenuation applied on top of Android's volume.
- `RequestedItemGuard.kt` (26) Keeps the song the user just tapped as the current one while the player loads the new list.
- `StoneEcoEngine.kt` (97) Lightweight playback policy.
- `SystemArtworkOverlay.kt` (108) Builds the artwork sent to Android's media controls without changing the artwork embedded in, or next to, the user's media file.
- `TrackTransitions.kt` (104) Song-to-song transitions on Stone's single player (no second decoder):

## app/playback/diagnostics
- `AudioDiagnostics.kt` (211) Read-only audio tracing used while investigating volume changes.
- `DiagnosticsReportExporter.kt` (33)
- `PerformanceDiagnostics.kt` (88) /proc exposes this count without allocating a stack trace for every thread.

## app/playback/engine
- `ExoStonePlayer.kt` (217) [StonePlayer] sobre ExoPlayer (Media3).
- `MediaKinds.kt` (13) Qué es un archivo según su tipo o su extensión.
- `PlaybackSpeed.kt` (13) Velocidad guardada por la persona;
- `StonePlayer.kt` (121) Una canción o un video de la cola:

## app/playback/session
- `StoneMediaSession.kt` (162) La cara de Stone hacia el sistema, sin Media3:

## app/ui
- `StoneApp.kt` (508) Mini player button:

## app/ui/components
- `BurstHeart.kt` (133) Un corazoncito del estallido:
- `RtlMirror.kt` (16) Flips a direction icon (back arrow, chevron) in right-to-left languages (العربية, עברית, فارسی, اردو, پنجابی) for the icons that have no `Icons.AutoMi
- `SegmentBar.kt` (107) Reglas puras de la barra de segmentos (sin Compose), con pruebas.
- `SleepTimerIndicator.kt` (101) Shows the active sleep timer using the sun by day and the moon by night.
- `StoneArtwork.kt` (44) [seed] picks the placeholder's colours (usually the title), so each song keeps its own.
- `StoneAvatar.kt` (17) The chosen mascot (same as the home-screen icon), or the image the user picked in Personalizado.
- `StoneIcon.kt` (63) Stone's own icons, all from one family (Material Outlined:
- `StoneStates.kt` (234) What a screen is showing:

## app/ui/system
- `ImmersiveSystemBarsController.kt` (416) The single owner of system-bar visibility for Stone's Activity and Compose dialog windows.
- `ShakeDetector.kt` (53) Detects a deliberate shake from linear acceleration, not from the constant pull of gravity.
- `StoneConnectivity.kt` (58) Whether the phone has internet, for «Sin conexión».
- `VolumeOverlay.kt` (110) Compact volume card.

## app/ui/theme
- `LauncherIcon.kt` (73) Stone's mascots.
- `StoneBackdrop.kt` (64) Theme backdrop:
- `StoneLook.kt` (150) Accent colour that replaces Stone's gold everywhere (lines, highlights, active icons).
- `StoneTheme.kt` (110) Depth by tone:

## core/
- `AudioTags.kt` (88) «Editar etiquetas» of a song (owner's decision, 1.0.0):
- `BackupRules.kt` (40) What a local copy (Ajustes › Copia de seguridad) carries:
- `EqualizerPresets.kt` (56) Stone Lite's own equalizer presets (since 1.0.0), for the 10 bars of the screen:
- `GenreOrder.kt` (37) The «Géneros» grid:
- `Hidden.kt` (24) What the library shows.
- `HomeLayout.kt` (39) Pure window policy:
- `Language.kt` (25) The language of a song, from its tag:
- `LyricTimeline.kt` (33) Where playback is inside the lyrics:
- `Lyrics.kt` (106) One word of an enhanced LRC line (`<mm:ss.xx>word`);
- `LyricsFile.kt` (31) A loose lyrics file (`.lrc` or `.txt`) the person picks with Android's file picker, read as text for the lyrics editor.
- `PlaylistMoves.kt` (21) Manual order of a playlist (drag in the list, or `playlist_reorder`).
- `Recordings.kt` (31) Voice recordings, call recordings and voice notes that Android indexes as audio:
- `RefreshPolicy.kt` (21) Event-triggered only.
- `ScanFilter.kt` (23) Ajustes › Escanear › «Ocultar audios cortos o pequeños»:
- `Song.kt` (32) Optional artwork extracted from a Stone package.
- `VoicePlay.kt` (32) What to play for Android's standard «play from search» order (which the «Mezclar todo» shortcut also uses):
