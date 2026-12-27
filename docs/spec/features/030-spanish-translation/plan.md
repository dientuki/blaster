---
title: Spanish Translation — Implementation Plan
spec_version: 0.2.0
last_updated: 2026-12-27
status: Approved
---

# PLAN: Spanish Translation (`plan.md`)

## Approach

Most of it is one file: `res/values-es/strings.xml`. Android picks it for any Spanish, whatever the country, and goes back to
`res/values/` for every other language. The activities are created again when the language changes, so the screens need no code.

What needs code is the text that Blaster reads once and keeps. "Unknown artist" is not only shown: it is written into the
`Library` and into the songs of the queue, compared in the options of a song, in radios and in mixes, and saved as the origin of an
artist radio. Changed halfway, the pieces stop matching and nothing fails out loud. Five changes:

1. **The language is a value that is watched.** `BlasterApplication` keeps the phone's list of languages in a `StateFlow`, set in
   `onConfigurationChanged`. A rotation or the dark theme leaves it equal, so nothing happens.
2. **The library is built again** when it changes: `LibraryStore` adds it to what it already combines. The songs and albums keep their
   ids. The one id made from a text, that of the album of a song with no album, uses the artist of the file and not the shown name.
3. **The unnamed are known in both languages.** `unnamedArtists`, today read once in one language, holds "Unknown artist" and
   "Various artists" in English and in Spanish. `Library.artist` finds the unknown artist by its name in either, so an open screen and a
   saved radio still find it.
4. **The queue is renamed.** The songs with no artist that are already in the player get their new name in one
   `replaceMediaItems` over the whole queue. Media3 1.11.2 changes the items in place when their address is the same (read in
   `ProgressiveMediaSource.canUpdateMediaItem`), so the sound goes on and the shuffled order stays. With no service running, the paused
   queue in `nowPlaying` is renamed instead.
5. **The channels are named by the app**, on opening and on each change. Media3 only makes sure that its channel exists, so its name
   would stay in the first language for ever. Creating a channel again with the same id changes only its name.

The build keeps the English and Spanish of the libraries and drops the rest (`localeFilters`). This is more than size: with the French of
Material inside, a phone in French would mix languages (NFR-4), and one in French and then Spanish could get English.

**Reused**: `LibraryStore.build`, `UnknownNames`, `mediaItem` in `PlaybackService`, `PlaybackBench` of spec `026`, and
the activities' own state, which already survives being created again.

**Rejected**:

- *An empty name in the library, and the text put in when drawing.* The cleanest idea, but the unknown artist is also sorted,
  searched, listed and sent to the notification: some twenty places to touch, and its place in the lists would change.
- *`values-b+es+419`, Latin American Spanish alone.* A phone in Spanish of Spain would get English.
- *Ending the process when the language changes.* It cuts the music.
- *A `LOCALE_CHANGED` receiver.* A new component in the manifest, which the spec does not have.

**Needs spec `011` built first.** It brings the texts `widget_name` and `widget_song`, the receiver's label, and a widget that writes "title - artist":
an unknown artist is seen there too, so its text must change with the language like the rest. `PlayerWidget.kt` is taken as `011` leaves it.

## New Concepts

- **Resource qualifiers (`values-es/`)**: like `locales/es.json` in `i18next`, with `values/` as the `fallbackLng`. The system chooses the
  file; `stringResource` stays the same.
- **`<plurals>` with `many`**: the `_one`, `_many`, `_other` keys of `i18next`, with the rules of each language.
- **`Application.onConfigurationChanged`**: a `window.addEventListener('languagechange', …)` for the whole app.
- **`LocaleList`**: `navigator.languages`; two lists with the same languages are equal.
- **`createConfigurationContext`**: `i18n.getFixedT('es')`: reads a text in a given language, whatever the current one.
- **`localeFilters`**: a build option that drops the languages of the libraries, like leaving locales out of a bundle.
- **`translatable="false"`**: tells lint that a text has no translation on purpose.
- **`replaceMediaItems`**: updates entries of the player's queue without stopping it, like a `setState` that changes one field of an item and
  keeps its `key`.

## Files

In `app/src/main/java/com/dientuki/blaster/` unless a path is given.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `app/src/main/res/values-es/strings.xml` | New | The Spanish of the spec, 169 resources, in the order of the English file |
| `app/src/main/res/values/strings.xml`, `app/src/debug/res/values/strings.xml` | Modified | `translatable="false"` on the 16 of the spec, and on Soundwave's name |
| `app/build.gradle.kts` | Modified | `androidResources.localeFilters` with `en` and `es`; the translation checks of lint as errors |
| `Language.kt` | New | The languages of Blaster, a text in all of them, the renaming of songs, and the names of the channels |
| `BlasterApplication.kt` | Modified | The watched language; `unknownArtists` and `unnamedArtists` in both; what is done when it changes |
| `LibraryStore.kt` | Modified | Builds again when the language changes |
| `LibraryBuilder.kt`, `Library.kt` | Modified | The id of the album of a song with no album; `artist` finds the unknown one by either name |
| `SongOptions.kt` | Modified | Leaves out the unknown artist in either language |
| `PlaybackService.kt` | Modified | Renames the songs of the queue when the library changes |
| `LockScreenNotifier.kt` | Modified | Its channel is created in `Language.kt` |
| `PlayerWidget.kt` | Modified | Draws again when the language changes |
| `app/src/test/java/com/dientuki/blaster/TranslationTest.kt` | New | The texts against each other, and the plurals |
| `app/src/test/java/com/dientuki/blaster/LanguageChangeTest.kt` | New | A change of language with a queue, on `PlaybackBench` |
| `LibraryBuilderTest.kt`, `PlaybackBench.kt` | Modified | The new cases; songs with no artist, and fake sources that take a new item in place, as the real ones do |
| `docs/constitution.md` | Modified | Article VI: the UI languages are decided. A PATCH, through `/constitution` |
| `docs/discovery.md`, spec `002`, `docs/spec/features/_templates/spec.md`, `docs/mockup/README.md`, `CLAUDE.md`, `docs/pending.md` | Modified | The two languages in the scope; the "not decided yet" that stop being true; the state |

## Steps

1. `values-es/strings.xml`, the marks of `translatable`, `localeFilters` and lint. Then AC-12 by hand: take out one text and one `%s`,
   see `bin/lint` fail each time, and put them back. **`bin/lint`, `bin/build`**
2. `TranslationTest.kt`. **`bin/test`** (AC-8, the plurals)
3. `Language.kt` with the names in both languages; `unknownArtists`, `unnamedArtists`, `SongOptions.kt`, `Library.artist` and
   the id of the album, with their tests in `LibraryBuilderTest.kt`. **`bin/test`**
4. The watched language, `LibraryStore`, and the renaming in `nowPlaying` and in the service, with `LanguageChangeTest.kt`.
   **`bin/test`**
5. The names of the channels and the widget. **`bin/test`** for the channels; the widget, **phone**
6. The pass on the phone in English, over `adb`: nothing changed. **Phone**
7. The pass in Spanish and in French: the user changes the language. **Phone, by the user** (AC-1 to AC-7, AC-9 to AC-11)
8. The documents, with the amendment of Article VI.

Details that a step must not get wrong:

- **The Spanish file is written from the tables of the spec**, not translated again. An apostrophe or quote inside a text is escaped as in
  the English file.
- **`localeFilters` takes `es`, never `es-rAR`**: that would leave out the Spanish of the libraries for every other country.
- **Lint and plurals.** Lint does not compare the placeholders of `<plurals>`; `TranslationTest` does. If in step 1 lint lets through a
  missing `%s`, stop: NFR-5 asks for lint, and the spec would have to say `bin/test`.
- **The id `none:`** alone is that of the songs with neither album nor artist. No saved id changes: they are never written, only paths are.
- **One call for the whole queue.** One `replaceMediaItem` per song rebuilds the timeline each time, and a queue may hold 6,000. When
  no song changes, no call at all: the library also changes on every scan.
- **Only songs whose artist is an unknown one are renamed.** A song tagged again while it is queued goes on as today.
- **The widget** reads its texts while it draws, and Compose skips what did not change. The language must be a `key` of its content. The picture of
  the cover has no text in it and is not painted again.
- **The lock screen's channel** keeps no sound, no vibration and high importance; Media3's, its id `default_channel_id` and low importance.
  An existing channel keeps what the user chose in Android's settings.
- **`onConfigurationChanged` comes after the resources are updated**, so `getString` already answers in the new language.

## Skills

**None.** The feature adds no dependency. The rows of `VENDORED.md` for the Android SDK and Glance already cover what it uses.

## Surface Freeze

- **`localeConfig` or `generateLocaleConfig`**: lint or Android Studio may suggest it. It puts Blaster in Android 13's list of languages,
  which the spec leaves out.
- **A Language row in Settings**, and `androidx.appcompat` to support it: the user chose to follow the phone.
- **A receiver for `LOCALE_CHANGED`**: see Rejected.
- **`values-es-rAR`, `values-es-rMX` or `values-b+es+419`**: one Spanish for all.
- **Changing an English text** while translating it. None changes.
- **A new string**: none is needed.
- **`resourceConfigurations`**: the old name of `localeFilters`.

## Data Model

**None.** Neither database changes. An artist radio of songs with no artist, saved by an earlier version as "Unknown artist", is found by
that name in either language.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| "Unknown artist" compared with its name in the other language | Silent: the options offer to go to an artist called "Unknown artist", and radios and mixes take the unnamed for one artist | The names in both languages, in one place; `LanguageChangeTest` |
| Songs already queued keep the old name | Silent: Now playing, the notification and the watch in two languages until another queue is played | The queue is renamed; the same test |
| Renaming the queue restarts the song or loses the shuffled order | The music jumps on changing the language | The address does not change, so Media3 updates in place; the test looks at the position and the order; AC-4 by ear |
| The channel of Media3 keeps its first name | Silent: Android's settings say "Playback" for ever | The app names it; a test reads the name after the change |
| The libraries bring other languages | A phone in French mixes French and English | `localeFilters`; AC-3 |
| A translation loses a `%s` or changes its order | The app closes when that text is shown | Lint, and `TranslationTest` for all, plurals included |
| Long labels cut | "Biblioteca" or "Reproducir a continuación" with dots | AC-9; if one is cut, a shorter text goes to the spec first |
| Android ends the process when the language changes | None: everything is read again on opening | AC-5 |
| The language changes during a crossfade | The song that is leaving keeps its old name for those seconds | Accepted |

The SD card, a revoked folder and a call are untouched. While the card is out, the songs are renamed like the others: their rows are
still in the database.

## Tests

`TranslationTest.kt` (Robolectric, which gives the real resources) defends against a text that closes the app or is missing in one language only:

- Every text has the same placeholders in both, each form of a plural included, and none is missing or left over.
- 1, 2 and 1,000,000 songs in Spanish of Argentina: "1 canción", "2 canciones", and on Android 11 "1.000.000 canciones" (REQ-6).
- The names of unknown artist and various artists are different in each language, and all of them are known.

`LanguageChangeTest.kt`, on `PlaybackBench`, defends against a change of language that breaks the queue without an error:

- A queue with a song with no artist, shuffled and playing: after the change it shows "Artista desconocido", in the same order, with the
  same song playing and its position not back at 0.
- The same with the service stopped: the paused queue is renamed.
- A radio of the unknown artist saved in English comes back as a radio in Spanish.
- Both channels have their Spanish name.

`LibraryBuilderTest.kt`: the id of an album with no name is the same with the names of either language, and `artist` finds the
unknown one by both.

No new fixture: no tag is read.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

On the phone, on Soundwave. Changing the phone's language is the user's (Article XV); whoever helps reads the screen with
`bin/adb` once it is done.

1. Before, in English: a playlist named "Favoritos" with two songs, some Favorites, a last queue that holds a song with no artist or
   album, and the widget on the home screen. The test song goes in `Music` on the SD card and is removed at the end.
2. With a song playing, the user changes the phone to Spanish of Argentina. The music goes on; the app, the widget and the
   notification channels are in Spanish, and the launcher's list of widgets says "Reproductor" (AC-4).
3. Every screen, sheet and dialog against the tables of the spec, in portrait and landscape (AC-1, AC-9). `uiautomator dump` of Now playing
   (AC-10). The count of Folders and that of About, with the same separator (AC-8).
4. The song with no tags: its name, its options, its place in the queue (AC-6). The two "Favoritos", and a third refused (AC-7).
5. Close from recents and open: Favorites, the playlist, History and the queue at its position (AC-5).
6. Lock the phone with music playing: "Deslizá para desbloquear" (AC-11).
7. Spanish of Spain or Mexico: the same text (AC-2). French and then Spanish in the list: Spanish (REQ-1).
8. French alone: everything in English but the dates (AC-3).
9. Back to the phone's own language, and the test song removed.

AC-12 is step 1; AC-13, the commands above.
