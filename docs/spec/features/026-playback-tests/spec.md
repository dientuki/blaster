---
title: Playback Tests
spec_version: 0.2.0
created_at: 2026-12-26
last_updated: 2026-12-26
status: Approved
---

# SPEC: Playback Tests (`spec.md`)

## Context & Goal

`PlaybackService.kt` and `Crossfader.kt` hold the hardest state in the app: two players
that take turns behind one session, coroutines that outlive the moment they were started for, and events that
arrive in any order from the user, the system, the SD card and the files. No automated test runs either of them,
nor `QueuePlayer.kt`, through which every order passes. What is tested is the pure Kotlin around them: when and
how long to crossfade (`CrossfadeTest`), the remembered queue (`LastQueueTest`), the radio (`RadioTest`), what
counts as heard (`ListeningTest`) and the shuffled order (`QueueOrderTest`).

So the rules are checked and the code that applies them is not. It is checked by hand on the phone, and much of
that is still pending in `docs/pending.md`: interruptions, failures, the SD card and a locked phone for spec
`017`; going on with the last queue for `018`; the radio going on by itself for `009`. Most mistakes here are
the kind Article IX is about: a song counted twice, a queue saved wrong or a volume left low gives no error.

Once this ships, `bin/test` fails when one of these behaviours breaks. For the user only previous changes (REQ-18). It has a
spec because it adds test dependencies (Article VII) and changes what previous does (REQ-18). It is not in the "Scope" of
`docs/discovery.md`, which lists features: this is a safety net for those of `007`, `009`, `010`, `016`, `017`
and `018`. Earlier plans (`001`, `006`, `008`, `015`, `016`) left Robolectric out as unnecessary; this spec
reopens that decision for playback.

## Requirements

"The active player" is the one that sounds as the current song; "the resting player" is the other one, silent
or fading out. Each requirement names a behaviour that already exists and the spec that asked for it.

### Functional Requirements

**The crossfade**

- [ ] **REQ-1 (Handover)**: Must test that, at the chosen distance from the end, the next song starts, both
      sound, the incoming one becomes the current one exactly once, and at the end the incoming player is at
      full volume and the outgoing one is stopped and empty (`017`, REQ-5 and REQ-8).
- [ ] **REQ-2 (No crossfade)**: Must test that no second song starts with the crossfade off, on the last song,
      between songs of an album played in order, or when a length is not known (`017`, REQ-6 and REQ-10).
- [ ] **REQ-3 (Changes by hand)**: Must test next, previous, moving the position and choosing another queue,
      before and during a crossfade: only one song is left sounding, at full volume (`017`, REQ-7).
- [ ] **REQ-4 (Interruptions)**: Must test a pause and a loss of audio focus, as in a call, during a
      crossfade: both songs stop, and only the incoming one goes on afterwards (`017`, AC-8).
- [ ] **REQ-5 (Next song fails)**: Must test that a next song that fails to load leaves the current one whole,
      and is then skipped with one notice (`017`, NFR-4), and an incoming song that fails during the crossfade.
- [ ] **REQ-6 (Queue changed meanwhile)**: Must test that adding, removing or shuffling songs, or changing the
      choices in Settings, after the next song was loaded and before it starts, never makes the old one sound.
- [ ] **REQ-7 (Same queue on both sides)**: Must test that after a crossfade the queue, its order when
      shuffled, and its mark as playlist, album or radio are those from before it.

**Failures and the SD card**

- [ ] **REQ-8 (Bad songs)**: Must test that a missing or damaged song is skipped with a notice, that a queue in
      which every song fails tries each once and ends, and that the last one failing stops playback (`010`,
      REQ-5 and NFR-1).
- [ ] **REQ-9 (Folder out of reach)**: Must test that playback pauses and keeps the song and the queue,
      instead of skipping (`007`, REQ-11).
- [ ] **REQ-10 (Card ejected)**: Must test an ejection with the current song on the card, with only the next
      one on it, and during a crossfade with either song on it (`017`, NFR-5; `007`, NFR-6).

**The queue**

- [ ] **REQ-11 (Brought back)**: Must test that the remembered queue is loaded paused, with its order, song,
      position and mark; that it never sounds by itself; that it does not replace a queue the user has chosen
      meanwhile; and that a play from outside with nothing to remember ends without a crash (`018`, REQ-4 to
      REQ-6, REQ-8 and NFR-4).
- [ ] **REQ-12 (Saved)**: Must test that what is saved is always a whole queue, never one half loaded, that the
      position is saved while playing (`018`, REQ-3 and NFR-2), and that after a crossfade the incoming song is
      the one kept (`017`, REQ-8).
- [ ] **REQ-13 (Radio)**: Must test that a radio adds songs when 5 or fewer are left, also after a crossfade,
      and that a group worked out for a queue that has since changed is thrown away (`009`, REQ-4 and REQ-5).
- [ ] **REQ-14 (Added songs)**: Must test "play next" and "add to queue" with shuffle on and off, through the
      player and not only the function that orders them (`002`, REQ-51).

**What the rest of the app sees**

- [ ] **REQ-15 (One truth)**: Must test that the state shared with the screens and the widget comes only from
      the active player, whatever the resting one reports (`017`, REQ-8 and NFR-7).
- [ ] **REQ-16 (Heard)**: Must test that a song that begins or ends in a crossfade is counted once, and that
      the resting player counts nothing (`016`, REQ-9 and NFR-5).

**What the tests find**

- [ ] **REQ-17 (Faults found)**: When a test shows that the app does not do what its spec says, the fault must be
      fixed here if the fix stays inside the three classes above and changes no requirement. Any other goes to
      the "Bugs found" of its spec and to `docs/bugs.md`, and its test is not left in the repository failing or
      switched off.
- [ ] **REQ-18 (Previous)**: Previous over a song that cannot be played must go on backwards, with a notice for each
      one, until a song that plays. With none before it, it must stop there with the notice, without turning
      forward or restarting. A song that fails any other way is still skipped forward. This fixes BUG-1 of spec
      `010`, and `010`, REQ-5, gains the rule.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Where they run)**: The tests must run with `bin/test`, in the container and in CI, with no phone
      and no emulator. No second set runs on the phone. The simulation cannot prove real sound, Bluetooth or the
      behaviour of the phone's maker: those stay as checks by hand.
- [ ] **NFR-2 (Repeatable)**: The result must not depend on the speed of the computer: no test waits real
      seconds for a song to advance. Ten runs in a row must give the same result.
- [ ] **NFR-3 (Quick)**: `bin/test` must take at most one more minute on the user's computer than before this
      feature.
- [ ] **NFR-4 (Same behaviour)**: What the user sees and hears must not change, other than a fault fixed under
      REQ-17 or REQ-18. The code may change only as much as a test needs to hand it its player and its clock;
      nothing is reorganised.
- [ ] **NFR-5 (Offline)**: Test dependencies must not reach the APK, and the merged release manifest must gain
      no permission (Article III). Once everything has been downloaded, `bin/test` must work without a
      connection, including anything a test library downloads when it runs.
- [ ] **NFR-6 (Real files)**: Where a test needs audio, it must use the fixtures already in
      `app/src/test/resources/`. No music of the user's is added.
- [ ] **NFR-7 (Readable failure)**: Each test must be named after the behaviour it protects, and each test file
      must open with the failure it defends against (Article IX).

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | None | III, IV |
| Component | None | VII |
| Dependency | Only for tests. Candidates, for the plan to confirm: Robolectric, to have Android's classes on the computer, and Media3's own test utilities, which bring a player with a controlled clock. JUnit alone cannot run a class that extends an Android service. Each needs its row in `VENDORED.md` | IV, X, XIII |
| Minimum API | None. The tests must run as Android 11, API 30, the phone of record | IV |

The user accepted these test dependencies on 2026-12-26.

The vendored `testing-setup` skill also proposes Hilt, JaCoCo and an emulator. They are not followed (Article X,
and `CLAUDE.md`).

## User-Facing Text

None. The notices the tests look for already exist: `play_song_failed` and `play_folder_unavailable`.

## Data Model Changes

None.

## Acceptance Criteria

- [ ] **AC-1**: `bin/test` passes tests of the crossfade: REQ-1 to REQ-7.
- [ ] **AC-2 (failure)**: `bin/test` passes tests of a damaged song, a missing one, a queue in which all fail, a
      folder out of reach and an ejected card: REQ-5 and REQ-8 to REQ-10.
- [ ] **AC-3**: `bin/test` passes tests of the queue: REQ-11 to REQ-14.
- [ ] **AC-4**: `bin/test` passes tests of the shared state and of what is heard: REQ-15 and REQ-16.
- [ ] **AC-5 (failure)**: Given each of these changes made on purpose and undone afterwards, when `bin/test`
      runs, then it fails: the outgoing player is not stopped after a crossfade; the resting player's events
      are not ignored; a loaded next song is not thrown away when the queue changes; an unreachable folder is
      treated as a bad file.
- [ ] **AC-6**: Given the new tests run ten times in a row, none taken from Gradle's cache, then the ten results
      are the same.
- [ ] **AC-7**: Given a computer with no connection and everything already downloaded, when `bin/test` runs,
      then it exits 0.
- [ ] **AC-8**: `bin/build` and `bin/lint` exit 0, and the merged release manifest gains no permission.
- [ ] **AC-10 (failure)**: `bin/test` passes tests of previous over a song that fails with a good one before it, over
      several that fail, and with none good before it; and of next over a song that fails after having gone back
      (REQ-18).
- [ ] **AC-11**: Given Soundwave playing a queue whose second song is damaged, when its third plays and previous is
      tapped, then the notice appears and the first one sounds.
- [ ] **AC-9**: Given the app installed on the phone, when an album, a shuffled playlist with the crossfade on
      and a radio are played, then they behave as before.

## Out of Scope

- **Closing the pending checks of other specs.** A test may make some of them less urgent, but an acceptance
  criterion is ticked only when it is seen holding on the phone.
- **How it sounds.** Whether a fade is pleasant or its loudness even is judged by ear (`017`, REQ-5).
- **The interface**: screens, widget, lock screen and media notification. Only the state they read is tested.
- **The watch and headphones themselves.** Their orders reach the same player that is tested here.
- **`LibraryScanner.kt` and the library's database.** Also untested and worth it, but another kind of failure.
- **The migrations of the playlists' database.** Spec `027`.
- **A coverage figure.** Article IX says it is not a goal.
- **What the sound is made of**: the end of an Opus song and the album gain (`020`), and the visualizer (`028`).
  The tests replace the audio with a simulated one, so none of that code runs in them.
- **Play with Blaster closed (`018`, BUG-1).** Android delivers that order, or does not, outside the app.
