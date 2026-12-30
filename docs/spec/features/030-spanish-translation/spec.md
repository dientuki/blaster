---
title: Spanish Translation
spec_version: 0.2.1
created_at: 2026-12-27
last_updated: 2026-12-27
status: Approved
---

# SPEC: Spanish Translation (`spec.md`)

## Context & Goal

Every text of Blaster is in English, whatever the language of the phone. Article VI of the constitution kept each one
in a resource so that deciding the language later would be a translation and not a rewrite. The user decided it on
2026-12-27: Blaster speaks two languages, English and Latin American Spanish, and follows the phone's.

Once this ships, a phone in Spanish, of any country, shows Blaster in Spanish everywhere it has text: the app, the lock
screen, the widget, the notifications and what TalkBack reads. Any other phone shows it in English, as today. The Spanish
addresses the user with the voseo of the Río de la Plata ("Tocá el corazón"), by the user's choice.

A second language was not in the "Scope" of `docs/discovery.md`: this widens it, on purpose. The user wants to be able to
publish on Google Play, so the translation follows Android's own rules for localization. Publishing itself is not part of
this: Article IV still says that the app is installed by hand, and `docs/play-store.md` lists what it would take. No
screen, control or navigation changes, so spec `002` keeps its requirements; only its note that the UI language is not
decided, like the same words in Article VI, `CLAUDE.md`, spec `023`, the spec template and the mockup's README, stops
being true.

## Requirements

### Functional Requirements

- [ ] **REQ-1 (The phone's language)**: Must be in Spanish when the phone is in Spanish, whatever the country (Argentina,
      Mexico, Spain, United States…), with the same text for all of them. When the phone is in any other language it must
      be in English. Where the phone holds a list of languages, the first one that Blaster speaks decides.
- [ ] **REQ-2 (Everything Blaster writes)**: Must be translated wherever it is seen or heard: every screen, dialog, sheet
      and notice, Blaster's lock screen, the widget, its name and its description in the launcher's list, the notifications and the
      names of their channels in Android's settings, and the descriptions TalkBack reads. No screen may mix the two
      languages.
- [ ] **REQ-3 (Names Blaster gives)**: "Unknown artist", "Unknown album", "Various artists", Favorites and the names of the
      mixes must be translated too, also where they reach the media notification, a watch or the title of a queue.
- [ ] **REQ-4 (What is not translated)**: Must stay as written: the app's name, the user's playlists, everything read from
      the files (titles, artists, albums, genres, the names and values of the tags in Information), folder paths, format
      names, units, the licence and the address of the source.
- [ ] **REQ-5 (Changing the language)**: After the phone's language changes, Blaster must be wholly in the new one the next
      time it is seen, with nothing to restart by hand. This includes the names of REQ-3, the widget and the channel names.
      What was already written to a notification may wait for the next song.
- [ ] **REQ-6 (Plurals and numbers)**: Counts must use the plural forms Spanish has, that of the exact millions where
      Android knows it ("1.000.000 de canciones"). Android 11 does not, and there a million reads "1.000.000 canciones":
      the user accepted it on 2026-12-27. Numbers and dates must be written as the phone's region does, in all of Blaster alike.
- [ ] **REQ-7 (Lists in order)**: Names with accents or ñ must keep their place and heading in the lists: the order of the
      user's music must not depend on the language.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Nothing lost by a change of language)**: Changing the language must keep Favorites, the playlists, History,
      the mixes' record, the last queue with its position, the folders and every choice of Settings. Music that sounds must
      not stop.
- [ ] **NFR-2 (Songs without tags)**: A song with no artist or album must behave the same in both languages: its options
      offer no artist or album to go to, it is left out of radios and mixes where it is today, and a queue saved in one
      language is brought back in the other.
- [ ] **NFR-3 (A playlist named as Favorites)**: A playlist the user already has whose name is that of Favorites in the other
      language ("Favoritos") must be kept with its songs and its name after the change. Only a new playlist is refused the
      name Favorites has at that moment.
- [ ] **NFR-4 (No third language)**: No text brought in by a library may appear in a language other than English or Spanish:
      on a phone in French, all of Blaster is in English.
- [ ] **NFR-5 (Nothing forgotten)**: A text added later in one language only must be caught by `bin/lint`, which must fail.
      So must a translation whose placeholders do not match, or that lacks a plural form. A text that is the same in every
      language must be marked as not translatable.
- [ ] **NFR-6 (It fits)**: Spanish runs longer. On the phone of record, at Android's default font size, no label of the
      bottom bar, of the tabs, of a button or of the headings of Home may be cut or overlap, in portrait or landscape.
- [ ] **NFR-7 (Offline)**: Both languages must travel inside the APK: nothing is downloaded (Article III).

## Android Surface Delta

None. No permission, component or dependency changes, and nothing above API 30 is called: following the phone's language
is what Android 11 does by itself.

## User-Facing Text

No English text changes. The tables hold the Spanish of every resource of `strings.xml`. The words chosen for each idea
are kept throughout: *canción* (song, track), *lista* (playlist), *cola* (queue), *carpeta* (folder), *agregar* (add),
*quitar* (remove, nothing is deleted), *eliminar* (delete), *escuchar* (play, by the user), *reproducir* (play, by the app).
Only the first word of a title takes a capital, as Spanish asks.

### Navigation, lists and options

| Resource name | English | Spanish |
| :-- | :-- | :-- |
| `action_play` | `Play` | `Reproducir` |
| `action_pause` | `Pause` | `Pausar` |
| `action_previous` | `Previous` | `Anterior` |
| `action_next` | `Next` | `Siguiente` |
| `action_back` | `Back` | `Atrás` |
| `action_sort` | `Sort` | `Ordenar` |
| `action_show_grid` | `Show as grid` | `Ver en cuadrícula` |
| `action_show_list` | `Show as list` | `Ver en lista` |
| `action_show_queue` | `Show queue` | `Ver la cola` |
| `action_shuffle` | `Shuffle` | `Aleatorio` |
| `action_after_queue` | `When the queue ends` | `Al terminar la cola` |
| `action_song_options` | `Options for %s` | `Opciones de %s` |
| `action_collection_options` | `Options for %s` | `Opciones de %s` |
| `action_remove_folder` | `Remove %s` | `Quitar %s` |
| `action_search` | `Search` | `Buscar` |
| `action_close_search` | `Close search` | `Cerrar la búsqueda` |
| `nav_home` | `Home` | `Inicio` |
| `nav_library` | `Library` | `Biblioteca` |
| `nav_playlists` | `Playlists` | `Listas` |
| `nav_settings` | `Settings` | `Ajustes` |
| `tab_artists` | `Artists` | `Artistas` |
| `tab_albums` | `Albums` | `Álbumes` |
| `tab_genres` | `Genres` | `Géneros` |
| `tab_tracks` | `Tracks` | `Canciones` |
| `queue_title` | `Queue` | `Cola` |
| `queue_now_playing` | `Now playing` | `Sonando ahora` |
| `queue_up_next` | `Up next` | `A continuación` |
| `after_stop` | `Stop` | `Detener` |
| `after_album` | `Continue with the album` | `Seguir con el álbum` |
| `after_similar` | `Similar songs` | `Canciones parecidas` |
| `after_random_album` | `Random album` | `Álbum al azar` |
| `after_repeat` | `Repeat the queue` | `Repetir la cola` |
| `option_play` | `Play` | `Reproducir` |
| `option_play_radio` | `Play song radio` | `Reproducir radio de la canción` |
| `option_play_album_radio` | `Play album radio` | `Reproducir radio del álbum` |
| `option_play_artist_radio` | `Play artist radio` | `Reproducir radio del artista` |
| `option_play_next` | `Play next` | `Reproducir a continuación` |
| `option_add_to_queue` | `Add to queue` | `Agregar a la cola` |
| `option_add_to_playlist` | `Add to playlist` | `Agregar a una lista` |
| `option_go_to_artist` | `Go to artist` | `Ir al artista` |
| `option_go_to_album` | `Go to album` | `Ir al álbum` |
| `option_add_to_favorites` | `Add to favorites` | `Agregar a favoritos` |
| `option_remove_from_favorites` | `Remove from favorites` | `Quitar de favoritos` |
| `option_information` | `Information` | `Información` |
| `sort_name` | `Name` | `Nombre` |
| `sort_year` | `Year` | `Año` |
| `sort_added` | `Date added` | `Fecha de agregado` |
| `sort_no_year` | `No year` | `Sin año` |
| `sort_a_to_z` | `A to Z` | `De la A a la Z` |
| `sort_z_to_a` | `Z to A` | `De la Z a la A` |
| `sort_newest_first` | `Newest first` | `Más nuevos primero` |
| `sort_oldest_first` | `Oldest first` | `Más antiguos primero` |
| `search_artists` | `Search artists` | `Buscar artistas` |
| `search_albums` | `Search albums` | `Buscar álbumes` |
| `search_genres` | `Search genres` | `Buscar géneros` |
| `search_tracks` | `Search songs` | `Buscar canciones` |
| `search_nothing` | `Nothing found for “%s”.` | `No se encontró nada para “%s”.` |
| `playback_position` | `%1$s of %2$s` | `%1$s de %2$s` |
| `disc_number` | `Disc %d` | `Disco %d` |

### Home, playlists and information

| Resource name | English | Spanish |
| :-- | :-- | :-- |
| `home_recently_played` | `Recently played` | `Escuchado hace poco` |
| `home_for_you` | `For you` | `Para vos` |
| `home_recently_added` | `Recently added` | `Agregado hace poco` |
| `home_random` | `Random` | `Al azar` |
| `mix_because_you_played` | `Because you played %s` | `Porque escuchaste %s` |
| `mix_never_played` | `Never played` | `Nunca escuchadas` |
| `mix_genre` | `%s mix` | `Mix de %s` |
| `mix_decade` | `%02ds mix` | `Mix de los %02d` |
| `mix_artist_of_the_day` | `Artist of the day` | `Artista del día` |
| `mix_together` | `Together` | `Juntos` |
| `mix_not_heard` | `Not heard in a while` | `Hace rato que no suenan` |
| `mix_on_repeat` | `On repeat` | `En repetición` |
| `playlist_favorites` | `Favorites` | `Favoritos` |
| `playlist_new` | `New playlist` | `Nueva lista` |
| `playlist_name` | `Name` | `Nombre` |
| `playlist_create` | `Create` | `Crear` |
| `playlist_cancel` | `Cancel` | `Cancelar` |
| `playlist_add` | `Add` | `Agregar` |
| `playlist_already_there` | `Already added` | `Ya agregada` |
| `playlist_added` | `Added to %s.` | `Se agregó a %s.` |
| `playlist_remove_song` | `Remove from playlist` | `Quitar de la lista` |
| `playlist_move_song` | `Move %s` | `Mover %s` |
| `playlist_delete` | `Delete playlist` | `Eliminar lista` |
| `playlist_delete_title` | `Delete %s?` | `¿Eliminar %s?` |
| `playlist_delete_text` | `Your music files are not touched.` | `Tus archivos de música no se tocan.` |
| `playlist_delete_confirm` | `Delete` | `Eliminar` |
| `unknown_artist` | `Unknown artist` | `Artista desconocido` |
| `unknown_album` | `Unknown album` | `Álbum desconocido` |
| `various_artists` | `Various artists` | `Varios artistas` |
| `info_format` | `FORMAT` | `FORMATO` |
| `info_bitrate` | `BITRATE` | `TASA DE BITS` |
| `info_songs` | `SONGS` | `CANCIONES` |
| `info_discs` | `DISCS` | `DISCOS` |
| `info_duration` | `DURATION` | `DURACIÓN` |
| `info_size` | `SIZE` | `TAMAÑO` |
| `info_more` | `Info for geeks` | `Info para nerds` |

### Settings

| Resource name | English | Spanish |
| :-- | :-- | :-- |
| `settings_appearance` | `Appearance` | `Apariencia` |
| `settings_playback` | `Playback` | `Reproducción` |
| `settings_home_screen` | `Home screen` | `Pantalla de inicio` |
| `home_drag_hint` | `Drag a section to change its order on Home.` | `Arrastrá una sección para cambiar su orden en Inicio.` |
| `settings_lock_screen` | `Lock screen` | `Pantalla de bloqueo` |
| `lock_style_system` | `System` | `Sistema` |
| `settings_crossfade` | `Crossfade` | `Fundido entre canciones` |
| `settings_crossfade_duration` | `Duration` | `Duración` |
| `settings_crossfade_albums` | `Off for albums` | `Desactivado en álbumes` |
| `crossfade_off` | `Off` | `Desactivado` |
| `crossfade_summary_albums` | `%d s, off for albums` | `%d s, desactivado en álbumes` |
| `crossfade_use` | `Use crossfade` | `Usar fundido` |
| `crossfade_albums_text` | `Songs of an album play without crossfade` | `Las canciones de un álbum suenan sin fundido` |
| `folders_title` | `Folders` | `Carpetas` |
| `folder_connected` | `Connected` | `Conectada` |
| `folder_add` | `Add folder` | `Agregar carpeta` |
| `folder_remove_title` | `Remove %s?` | `¿Quitar %s?` |
| `folder_remove_text` | `Blaster will stop using this folder. Your music files are not touched.` | `Blaster va a dejar de usar esta carpeta. Tus archivos de música no se tocan.` |
| `folder_remove_confirm` | `Remove` | `Quitar` |
| `folder_remove_cancel` | `Cancel` | `Cancelar` |
| `location_internal` | `Internal storage` | `Almacenamiento interno` |
| `location_sd_card` | `SD card` | `Tarjeta SD` |
| `song_count_unknown` | `Song count not known yet` | `Todavía no se sabe cuántas canciones hay` |
| `settings_history` | `History` | `Historial` |
| `settings_rescan` | `Rescan library` | `Volver a escanear la biblioteca` |
| `scan_searching` | `Looking for songs…` | `Buscando canciones…` |
| `scan_progress` | `Reading %1$,d of %2$,d songs` | `Leyendo %1$,d de %2$,d canciones` |
| `scan_last` | `Last scan: %s` | `Último escaneo: %s` |
| `scan_never` | `Not scanned yet` | `Sin escanear todavía` |
| `settings_errors` | `Errors` | `Errores` |
| `errors_none` | `No errors` | `Sin errores` |
| `settings_export` | `Export` | `Exportar` |
| `export_summary` | `Playlists and Favorites` | `Listas y Favoritos` |
| `export_text` | `Save a copy of your Favorites and playlists outside Blaster. Your music is not included.` | `Guardá una copia de tus Favoritos y listas fuera de Blaster. No incluye tu música.` |
| `settings_about` | `About` | `Acerca de` |
| `about_version` | `Version %s` | `Versión %s` |
| `about_your_library` | `Your library` | `Tu biblioteca` |
| `about_songs` | `Songs` | `Canciones` |
| `about_app` | `App` | `Aplicación` |
| `about_plays` | `Plays` | `Reproduce` |
| `about_license` | `License` | `Licencia` |
| `about_source` | `Source` | `Código fuente` |

### Outside the app

| Resource name | English | Spanish |
| :-- | :-- | :-- |
| `playback_channel_name` | `Playback` | `Reproducción` |
| `lock_channel_name` | `Lock screen` | `Pantalla de bloqueo` |
| `lock_swipe` | `Swipe to unlock` | `Deslizá para desbloquear` |
| `widget_name` | `Player` | `Reproductor` |
| `widget_description` | `Cover and playback controls` | `Portada y controles de reproducción` |

### Empty states and failures

| Resource name | English | Spanish |
| :-- | :-- | :-- |
| `player_empty` | `Nothing playing` | `No suena nada` |
| `playlists_empty` | `No playlists yet.` | `Todavía no hay listas.` |
| `playlist_no_songs` | `This playlist has no songs yet.` | `Esta lista todavía no tiene canciones.` |
| `favorites_empty` | `No favorites yet. Tap the heart in the options of a song or album.` | `Todavía no hay favoritos. Tocá el corazón en las opciones de una canción o un álbum.` |
| `folders_empty` | `No folders yet. Add the one that holds your music.` | `Todavía no hay carpetas. Agregá la que tiene tu música.` |
| `history_empty` | `Nothing played yet.` | `Todavía no escuchaste nada.` |
| `library_no_songs` | `No songs in your folders.` | `No hay canciones en tus carpetas.` |
| `song_unavailable` | `Not available` | `No disponible` |
| `playlist_name_taken` | `You already have a playlist with that name.` | `Ya tenés una lista con ese nombre.` |
| `playlist_save_failed` | `The change could not be saved.` | `No se pudo guardar el cambio.` |
| `favorites_save_failed` | `Favorites could not be changed.` | `No se pudieron cambiar los favoritos.` |
| `folder_unavailable` | `Unavailable` | `No disponible` |
| `folder_access_lost` | `Access lost. Add it again` | `Se perdió el acceso. Agregala de nuevo` |
| `folder_overlaps` | `Not added: it overlaps with %s, already in the list.` | `No se agregó: se superpone con %s, que ya está en la lista.` |
| `folder_already_added` | `%s is already in the list.` | `%s ya está en la lista.` |
| `folder_not_local` | `Not added: only folders on the phone or an SD card can be used.` | `No se agregó: solo se pueden usar carpetas del teléfono o de una tarjeta SD.` |
| `folder_add_failed` | `This folder could not be added.` | `No se pudo agregar esta carpeta.` |
| `play_song_failed` | `A song could not be played.` | `No se pudo reproducir una canción.` |
| `play_folder_unavailable` | `Paused: the folder %s is not available.` | `En pausa: la carpeta %s no está disponible.` |
| `radio_nothing_similar` | `No similar songs found.` | `No se encontraron canciones parecidas.` |
| `scan_failed` | `The scan could not finish. Tap to try again.` | `El escaneo no pudo terminar. Tocá para reintentar.` |
| `export_failed` | `The copy could not be made.` | `No se pudo hacer la copia.` |

### Plurals

*Many* is the form Spanish uses for the exact millions; English does not have it, and Android 11 does not use it (REQ-6).

| Resource name | English (one / other) | Spanish, one | Spanish, many | Spanish, other |
| :-- | :-- | :-- | :-- | :-- |
| `album_count` | `%,d album` / `%,d albums` | `%,d álbum` | `%,d de álbumes` | `%,d álbumes` |
| `song_count` | `%,d song` / `%,d songs` | `%,d canción` | `%,d de canciones` | `%,d canciones` |
| `playlist_added_several` | `Added to %d playlist.` / `Added to %d playlists.` | `Se agregó a %d lista.` | `Se agregó a %d de listas.` | `Se agregó a %d listas.` |
| `scan_unreadable` | `%,d file could not be read` / `%,d files could not be read` | `No se pudo leer %,d archivo` | `No se pudieron leer %,d de archivos` | `No se pudieron leer %,d archivos` |
| `home_sections_shown` | `%d section shown` / `%d sections shown` | `%d sección visible` | `%d de secciones visibles` | `%d secciones visibles` |

### The same in both languages

Marked as not translatable, with their text unchanged: `app_name` (also Soundwave's, in the debug build),
`lock_style_blaster`, `widget_song`, `artist_counts`, `detail_separator`, `genre_separator`, `crossfade_seconds`, `info_format_opus`,
`info_format_mp3`, `info_format_flac`, `info_format_m4a`, `info_kbps`, `about_formats`, `about_license_name`,
`about_source_url` and `preview_time`.

## Data Model Changes

None.

## Acceptance Criteria

Changing the phone's language is a setting of the user's phone: only the user does it (Article XV).

- [ ] **AC-1**: Given the phone in Spanish of Argentina, when every screen, sheet and dialog of Blaster is opened, then all of
      its text is that of the tables above, with nothing in English but what REQ-4 names.
- [ ] **AC-2**: Given the phone in Spanish of Spain or Mexico, when Blaster is opened, then it shows the same Spanish text.
- [ ] **AC-3 (failure)**: Given the phone in French alone, a language Blaster lacks, then Blaster is in English everywhere,
      with no French word in it, dates aside.
- [ ] **AC-4**: Given a song playing and the phone in English, when the user changes it to Spanish and returns to Blaster, then
      the music has not stopped, the app is in Spanish, and so is the widget, which the launcher's list calls
      "Reproductor". Android's settings show the channels as
      "Reproducción" and "Pantalla de bloqueo".
- [ ] **AC-5**: Given Favorites, a playlist, History and a last queue made in English, when the phone changes to Spanish and
      Blaster is closed and opened, then all of them are there with their songs, and the queue at its position.
- [ ] **AC-6 (failure)**: Given a song with no artist or album tags in the last queue, when the language changes, then it
      shows "Artista desconocido", its options offer neither the artist nor the album, and the queue still holds it.
- [ ] **AC-7 (failure)**: Given a playlist named "Favoritos" made in English, when the phone changes to Spanish, then it is
      still there with its songs, beside Blaster's Favoritos; and creating another "Favoritos" is refused with "Ya tenés una
      lista con ese nombre."
- [ ] **AC-8**: Given a library of more than 1,000 songs and the phone in Spanish of Argentina, then its count is written with
      the same separator in Folders and in About. `bin/test` passes a test of the Spanish text for 1, 2 and 1,000,000 songs.
- [ ] **AC-9**: Given the phone in Spanish at the default font size, in portrait and landscape, then no label of NFR-6 is cut.
- [x] **AC-10**: Given the phone in Spanish, with TalkBack or in a `uiautomator dump`, then the descriptions of the buttons of
      Now playing are in Spanish.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-11**: Given the phone in Spanish, locked, with music playing and Lock screen set to Blaster, then it says "Deslizá
      para desbloquear".
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-12 (failure)**: When one Spanish text is taken out, `bin/lint` fails and names it; when a `%s` is taken out of
      one, it fails too. Both are put back.
- [x] **AC-13**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **Choosing the language inside Blaster.** It follows the phone, by the user's decision on 2026-12-27.
- **Blaster in Android 13's list of languages per app.** Android 11 has no such setting, and Article IV forbids giving a
  newer phone what the phone of record does not get.
- **Another Spanish.** One text serves every country, with voseo also in Mexico or Spain. A neutral one, or one per region,
  can be added later as another translation.
- **A third language.** The user asked for two for now.
- **Publishing on Google Play, and the texts of its listing.** They stay in `docs/play-store.md`; publishing needs an
  amendment of Article IV first.
- **Translating genres or tag names.** They come from the files and are shown as written (Article V).
- **The exported copy.** Its fields and format do not change (spec `024`). An artist with no name goes into it as Blaster
  shows it, in the language of that moment.
- **The repository's documents and the mockup.** They stay in English (Article VI).
