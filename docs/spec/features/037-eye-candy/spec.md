---
title: Eye Candy
spec_version: 0.3.0
created_at: 2026-12-28
last_updated: 2026-12-29
status: Approved
---

# SPEC: Eye Candy (`spec.md`)

## Context & Goal

The ambilight of Now playing and of Blaster's lock screen changes only when the cover does. The user wants something alive in it: a comet that
crosses it from time to time, going from one colour to the next and taking the colour it passes over.

With one more moving effect, the user also wants to choose. Today the visualizer cannot be turned off, and Android's battery saver always turns
off the effects that move (spec `032`). Once this ships, Settings has an Eye candy page: a switch for everything at once, one that says whether the
battery saver turns the effects off, one for the visualizer, and one for the comet with the time between comets.

It is not in the "Scope" of `docs/discovery.md`: the user decided to widen it on 2026-12-28, over a sketch that moves,
`docs/mockup/shooting-star.html`. It is not a line of `docs/roadmap.md`. It changes `032`, REQ-1 and REQ-2, and takes back what `028` and `032` left out: a
switch for the visualizer.

## Requirements

What the screens show is in spec `002`: REQ-75 (comet), REQ-76 (Eye candy), REQ-20 and REQ-69, as Article XIV asks. This spec says how it behaves.

### Functional Requirements

**Comet**

- [ ] **REQ-1 (When)**: While music plays, a comet must cross the screen, and once it is gone the next must enter after the time chosen in Eye
      candy: from 2 to 8 seconds, in steps of 1, and 4 at first. A crossing takes about 3.5 seconds for its tip, and its tail follows it out.
- [ ] **REQ-2 (Its way)**: The colours of the ambilight must decide it: the comet goes through them, from one to the next, in the direction in which they change.
      - From inside to an edge of the screen, or the other way round, one after the other. Any edge will do. An end that is inside the screen, or behind
        the cover, must fade in or out, never appear or vanish at once.
      - Where the colours change in a straight line, across or down, as with a cover of four squares, it must go straight. With a cover whose colours
        change in many directions, it must curve with them.
      - With a cover of one colour there is nothing to follow: it must cross in a straight line, in any direction.
      - Two comets in a row must not take the same way, and none may go along the very edge of the screen, where it would hardly be seen.
      - In landscape it must prefer the ways that cross the screen from side to side. One that enters by the top and leaves by the bottom, or the other way
        round, is too brief: only where the colours leave no other.

      Changed by the user on 2026-12-28, after seeing the first one on the phone: it went from side to side, and its colours hardly decided its way.
      It goes all over the screen in both orientations, behind the whole cover too (`002`, REQ-75): in portrait it stayed under the lowest quarter of
      the cover until the user changed it on 2026-12-29, after trying it on the phone. If the phone is turned with a comet crossing, that comet may vanish; the next
      must take the way of the new position.
- [ ] **REQ-3 (Its colour)**: Its colour must be that of the ambilight under it, brighter, and change along the way.
- [ ] **REQ-4 (Change of song)**: When the song changes, a comet that is crossing must go on, its colours turning to those of the new cover
      along with the fade of the covers (`025`). With none crossing, one must enter at once.
- [ ] **REQ-5 (Pause)**: On pause, a comet that is crossing must finish and leave, and no other enter. When the music goes on, one must enter at once if
      none is crossing.
- [ ] **REQ-6 (No comet)**: There must be none with no current song, with a song that has no cover, or with Android's animations turned off.

**Eye candy**

- [ ] **REQ-7 (Everything at once)**: With Use eye candy off, all the effects that move must be off: the visualizer, the comet, the fade of the covers
      and the moving title of the widget. The other choices must keep their values and come back with them when it is turned on.
- [ ] **REQ-8 (Visualizer)**: With Visualizer off there must be no bars anywhere: Now playing, Blaster's lock screen and the rows of the lists.
- [ ] **REQ-9 (Battery saver)**: With Battery saver on, Android's battery saver must turn off the visualizer and the comet, and also the
      fade of the covers and the moving title of the widget, as spec `032` does today. With it off, Android's battery saver must change none of them.
- [ ] **REQ-10 (Smoothly)**: Whenever the visualizer or the comet is turned off, by its switch, by Use eye candy or by the battery saver, the bars must fall to
      nothing as in pause, and a comet that is crossing must finish and leave. Turned on again, the bars must rise from nothing and a comet enter. Nothing may appear or vanish at once.
- [ ] **REQ-11 (Kept)**: The choices must apply without leaving the screen, be kept between runs, and be in Android's backup with the other choices of
      Settings (`031`, REQ-4). At first the four switches are on, so an upgrade takes nothing away.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Only while seen)**: With the screen off, another app in front, or a screen without the comet, nothing of it may be worked out
      or drawn. Between two comets, and in pause, it must not make the screen draw.
- [ ] **NFR-2 (Fluid)**: The comet must cross without jumps, and neither it nor finding its way may slow down the bars, the fade of the covers or the buttons.
- [ ] **NFR-3 (No analysis)**: With the visualizer off, for whichever reason, the sound must not be analysed once the bars have fallen (`032`, NFR-1).
- [ ] **NFR-4 (The music does not notice)**: No change of these choices, and no failure of the comet, may stop, cut or change what sounds. If
      the comet fails, there is no comet and everything else goes on.
- [ ] **NFR-5 (Readable)**: The text and the controls must read the same with the comet under them, in both themes.

## Android Surface Delta

None. Whether Android's animations are off, and the state of the battery saver, are read without a permission on Android 11.

## User-Facing Text

| Resource name | English | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `settings_eye_candy` | `Eye candy` | `Efectos visuales` | Settings row and screen title |
| `eye_candy_on` | `%d effect on` / `%d effects on` | `%d efecto activado` / `%d efectos activados` | Under the row (plural): Visualizer and Comet |
| `eye_candy_off` | `Off` | `Desactivados` | Under the row, with Use eye candy off, or both effects off |
| `eye_candy_use` | `Use eye candy` | `Usar efectos visuales` | Switch at the top |
| `eye_candy_visualizer` | `Visualizer` | `Visualizador` | Switch |
| `eye_candy_visualizer_text` | `Bars that move with the music` | `Barras que se mueven con la música` | Under Visualizer |
| `eye_candy_comet` | `Comet` | `Cometa` | Switch |
| `eye_candy_comet_text` | `Crosses the background, following the colors of the cover` | `Cruza el fondo siguiendo los colores de la portada` | Under Comet |
| `eye_candy_comet_rest` | `Time between comets` | `Tiempo entre cometas` | Slider |
| `eye_candy_saver` | `Battery saver` | `Ahorro de batería` | Switch |
| `eye_candy_saver_text` | `Turn off moving effects while the phone saves battery` | `Desactiva los efectos con movimiento mientras el teléfono ahorra batería` | Under Battery saver |

The value of the slider uses `crossfade_seconds` (`%d s`), which exists. The comet is decoration: TalkBack does not name it. No failure is told to the
user: without a comet there is nothing to do about it.

## Data Model Changes

None. The choices are preferences, not rows.

## Acceptance Criteria

On the phone, everything is done on Soundwave (Article XV). The battery saver and Android's animations are settings of the phone: what needs them is
seen on the emulator with Android 11, or by the user.

- [ ] **AC-1**: Given a song with a cover of several colours playing, when Now playing is looked at, then a comet goes through its colours, changes with them along the
      way and is seen under the text and the buttons; the next one takes another way. The same on Blaster's lock screen, in both themes. *Pending: the lock screen on the phone; seen there on Now playing, and the lock screen on the emulator.*
- [ ] **AC-2**: Given a comet that passes behind the cover, then the cover hides its tail and only the glow of its tip is seen, 40% in
      the dark theme and 80% in the light one. *Pending: the light theme with its new glow.*
- [x] **AC-3**: Given Time between comets at 2 s and then at 8 s, when a recording of the screen is timed, then that is the time between one comet gone and the
      next one entering.
- [x] **AC-4**: Given a comet crossing, when next is tapped, then it goes on without a jump and its colours turn to those of the new cover.
- [x] **AC-5**: Given a comet crossing, when the music is paused, then it finishes and no other enters; when the music goes on, one enters.
- [x] **AC-6**: Given Battery saver on and a comet crossing, when Android's battery saver is turned on, then the comet leaves, the bars fall, and nothing
      vanishes at once; when it is turned off, the bars rise and a comet enters. The music does not cut.
- [x] **AC-7**: Given Battery saver off, when Android's battery saver is turned on, then the bars, the comet, the fade of the covers and the
      moving title of the widget go on.
- [ ] **AC-8**: Given Visualizer off, when Now playing, Blaster's lock screen and Tracks are looked at, then none has bars, and `bin/logcat` shows that the
      sound is not analysed. *Pending: the lock screen on the phone; Now playing, Tracks and the log were seen there, and the lock screen on the
      emulator.*
- [x] **AC-9**: Given the choices changed, when Soundwave is force-stopped and opened, then they are as they were left, and the row in Settings says how many
      effects are on, or Off. With Comet off, the slider is dimmed.
- [x] **AC-10**: Given Use eye candy turned off with a comet crossing, then the comet leaves, the bars fall, the next change of song changes the cover at once,
      the title of the widget stays still, and the rest of the page is dimmed with its values. Turned on, everything is as it was.
- [x] **AC-11 (failure)**: Given a song with no cover playing, then there is no comet and nothing else changes; when a song with a cover follows, a comet enters.
- [x] **AC-12 (failure)**: Given Android's animations turned off, then there is no comet, and the switch stays as it was.
- [ ] **AC-13**: Given the phone in landscape, when Now playing and Blaster's lock screen are looked at, then the comets go all over the screen, near its top and
      near its bottom, behind the cover too; turned back to portrait, the next comets do the same there. Blaster's lock screen turns only if
      Android turns it: on the phone it needs auto-rotate on, which only the user changes. *Pending: the lock screen on the phone; seen there on Now playing, and both on the emulator.*
- [x] **AC-14**: `bin/test` passes tests of: the way (straight with a cover of four squares, curved with one of colours in many directions, straight with one of a single colour, from inside to an edge and
      the other way round, all over the screen in both orientations, mostly from side to side in landscape, never along an edge, different twice in a row), the colour half way through a fade, when a comet enters or not (REQ-1, REQ-4, REQ-5, REQ-10), and no analysis with the visualizer off.
- [x] **AC-16**: Given a cover of four squares, then every comet goes straight, across or down. Given one with colours in many directions, then they curve, and
      each takes a way of its own. In landscape, most cross the screen from side to side.
- [x] **AC-15**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **A cover that tilts as the phone moves.** Tried in the sketch and dropped by the user on 2026-12-28: the cover is too large for it.
- **The comet in the widget, the mini player, the other screens, or the preview of the lock screen in Settings.**
- **Switches for the fade of the covers and the moving title of the widget.** Both follow Use eye candy and Battery saver.
- **Turning off the ambilight.** It is still and costs almost nothing (`032`).
- **Choosing the speed, the size or the colour of the comet.** The sketch has those controls only to find the values.
- **The crossfade.** It changes what is heard, not what is seen: the battery saver does not touch it.
