---
title: Cover Fade — Implementation Plan
spec_version: 0.2.0
last_updated: 2026-12-26
status: Approved
---

# PLAN: Cover Fade (`plan.md`)

## Approach

Three things change with the song: the cover, its halo and the colours behind. The three become a **pile of layers**, each with how much
of it is seen, its share:

1. **The pile.** A new picture goes on top with share 0, and rises to 1. When it arrives, the ones below are dropped. If the song changes
   half way, the pile stays as it is, still, and another picture goes on top: what is on screen does not jump, and only one
   animation runs (NFR-1). The pile never holds more than four; with a fifth, the oldest are dropped.
2. **It waits for the picture.** A layer starts to rise only when its picture is loaded, so the picture of a missing cover is not seen in
   between (NFR-5). Until then the old cover stays.
3. **How long.** The service already tells the interface what sounds through the container. It also says there which crossfade is under
   way: when it began and how long it lasts, or `null`. The fade takes what is left of it, or 400 ms. When the crossfade
   ends or is cut, the value becomes `null`, and a fade still under way finishes in 400 ms (REQ-7).

The large cover and the mini player pile up `Cover`s, which are opaque and square: drawing one over another with its share is
exactly the mix wanted. The halo and the colours are see-through, so there the layers are **added** by weight, in a layer of their own: drawn one over
another, the background would show through half way, as a blink.

**Reused**: `Cover`, with Coil's cache, so opening Now playing is as quick as today; `Ambilight` and `Halo`, which go on
making their small pictures; `Crossfader.onSwap` and `PlaybackService.show`, where a crossfade begins; covers saved once per
picture (`Covers.kt`), so two songs of an album have the same `File`, and nothing changes (REQ-5).

**Rejected**:

- *Compose's `Crossfade`.* It lowers one while it raises the other, both see-through, so the background shows half way (REQ-1); it does not wait
  for the picture; and quick changes pile up animations.
- *Coil's `crossfade`.* It fades from the placeholder, not from the cover before.
- *Reading the volume of the players to move the cover.* It ties the drawing to the audio 60 times per second, for the same result.
- *Mixing the bitmaps by hand.* A new bitmap per frame.

## New Concepts

- **`animate` in a `LaunchedEffect`**: a coroutine that moves a number up to a value, frame by frame, and is cancelled if its keys change. Like a
  `requestAnimationFrame` loop in a `useEffect` with its cleanup. With Android's animations off it jumps to the end by itself (NFR-3), like
  `prefers-reduced-motion` handled by the library.
- **`mutableStateListOf`**: an array whose changes redraw whoever reads it. Like a `useState` array that may be mutated.
- **`Canvas.saveLayer` and `BlendMode.Plus`**: drawing apart, adding the colours, and putting the result on the screen in one go. Like a parent with
  `isolation: isolate` and children with `mix-blend-mode: plus-lighter`.

## Files

In `app/src/main/java/com/dientuki/blaster/` unless a path is given.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `CoverFade.kt` | New | Pure: the pile, the weights and the time left. Compose: the effect that raises the top layer, and `FadingCover` |
| `Components.kt` | Modified | `Cover` tells when its picture is ready |
| `Ambilight.kt` | Modified | `Ambilight` and `Halo` pile up their pictures and draw them by weight |
| `PlayerLayout.kt` | Modified | `FadingCover` in place of `Cover` |
| `BlasterApp.kt` | Modified | The same in the mini player |
| `Crossfader.kt` | Modified | `onSwap` also gives the length; `onEnd`, called from `end` |
| `PlaybackService.kt` | Modified | Tells the container of the crossfade under way, before the new song; `null` at its end and when the service ends |
| `BlasterApplication.kt` | Modified | `crossfading` |
| `app/src/test/java/com/dientuki/blaster/CoverFadeTest.kt` | New | The pile, the weights and the time |
| `CLAUDE.md`, `docs/pending.md` | Modified | The new file and the state of the feature |

Spec `028` comes before and touches four of these files (`Components.kt`, `BlasterApp.kt`, `PlaybackService.kt` and, in what `Deck` carries,
`Crossfader.kt`). Nothing here depends on what it adds.

## Steps

1. The pure part of `CoverFade.kt`, with `CoverFadeTest.kt`. **`bin/test`** (AC-10)
2. `crossfading`, from `Crossfader.kt` to the container. **`bin/build`**
3. `Cover` tells when it is ready; `FadingCover`; Now playing, the lock screen and the mini player. **Phone** (AC-1, AC-4 to AC-7)
4. `Ambilight` and `Halo`. **Phone** (AC-1, AC-2)
5. `CLAUDE.md` and `docs/pending.md`; the full pass.

Details that a step must not get wrong:

- **The first picture does not fade.** A screen that opens shows its cover as today, whole (REQ-8).
- **The order of the news.** `crossfading` is set before `nowPlaying` is published in `show`; otherwise the fade starts with 400 ms.
- **A layer is ready** when Coil gives the picture or fails. With no cover it is ready at once, without waiting for Coil. A layer
  that is not ready is replaced by a newer one, not piled up.
- **Each layer keeps its identity** with `key`, or Compose would load the picture again when the pile moves.
- **`coverEdges`**, the soft edges of the lock screen, goes on the box that holds the pile, not on each cover.
- **With no current song**, the shape of the empty player is drawn as today, with no fade to or from it.
- **The halo is larger than its box**: the layer drawn apart must have the size of the halo, or its edges are cut.
- **A halo with no picture** (a song with no cover) weighs as an empty layer: the old one fades away to nothing.
- **Even speed** (`LinearEasing`) for every fade.

## Skills

**None.** The feature adds no dependency. The vendored `jetpack-compose-performance` is read before step 3: the share must be read
only while drawing, so that a fade redraws and does not recompose.

## Surface Freeze

- **`androidx.compose.animation`'s `Crossfade`, Coil's `crossfade` or a dependency**: see "Rejected".
- **A setting for the fade, or for its length**: not in the spec.
- **Fading the title, the lists, the widget or the notification**: out of scope.
- **Strings, permissions, components**: none.
- **Changing when a crossfade starts or its volumes**: spec `017`. `Crossfader.kt` only tells more.

## Data Model

**None.**

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| A fade that never ends | Silent: two covers mixed for ever | The top layer always rises to 1 by its own clock, never by the player's position |
| `crossfading` left set after its end | Silent: the next tap on next fades for seconds | `end` is the only way out of a crossfade and it clears it; so does the end of the service. The time left is never more than what remains, and past its end it is 400 ms |
| A picture that never loads | The old cover stays with the new title | Coil always answers, with the picture or an error; both start the fade |
| The background seen half way | A blink in each change | Weights that add up to one, with a test (AC-10); a screenshot in the middle of a 6 s crossfade |
| The screen recomposes at each frame of a 12 s fade | Heat and stutter | The share is read only in the drawing; the visualizer already redraws that screen all the time |
| Memory with several large covers | The app closes on quick changes | Four layers at most, and Coil's cache shares the pictures |

Rotation makes the screen again, with the current cover whole. With the screen off, or the screen of Blaster not shown, Compose stops asking for
frames and the fade is over when it returns (NFR-4). A cover that changes while its screen is not shown may fade when it is seen again.

## Tests

`CoverFadeTest.kt` defends against a mix that lets the background through, a jump, or a pile that grows for ever, none of which gives an error:

- The weights of a pile add up to one, with one, two and four layers.
- A new picture over a fade half way leaves the weights of the others as they were, until it rises.
- The same picture as the top one adds nothing.
- With a fifth picture there are four, and the weights still add up to one.
- When the top one arrives, only it is left.
- The time: what is left of a crossfade; 400 ms with none, or with one whose time has passed.

No fixture: no tag is read.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
bin/logcat
```

On the phone, on Soundwave. A fade of 400 ms is caught with several `bin/adb exec-out screencap -p` in a row; one of 6 s, with one in its middle.

1. Crossfade off, two songs of different albums, next: the covers, the halo and the background mix and settle (AC-1).
2. Two songs of one album: every picture is the same (AC-4).
3. A song with no cover between two with one (AC-5). If the library has none, a copy without its picture in a test folder in `Music` on the SD card.
4. Next five times quickly: after a second, the cover is that of the song in the title (AC-6).
5. Crossfade at 6 s: half way, both covers; at the end, one (AC-2); in the mini player from Library (AC-3); opening Now playing half way
   (AC-9); a pause as it begins (AC-7). The log says when each crossfade starts and how long it lasts.
6. Phone locked: the same on Blaster's lock screen (AC-3).
7. By the user: Android's animations off (AC-8), since it is a setting of the phone (Article XV); and by eye, that no change blinks.
