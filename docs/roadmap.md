# Roadmap: version 2

**Goal: a Blaster that other people can use, published on Google Play.** What does not bring that closer waits until after it.

This file holds the order and nothing else; the detail stays in the document each line links to. Tick a line when it is done and
merged into `master`, and move "Next" with it. A line marked *no spec* starts with `/specify`.

**Next:** install `v0.2.0-beta.4` on the phone and see the widget work there: [`011`](spec/features/011-widget/spec.md), AC-9.

**Meanwhile:** look for the 12 testers of stage 4. It takes longest and depends on nothing else here.

| Stage | It is over when |
| :-- | :-- |
| 1. It does not fail | No serious bug is open, and the checks with the SD card, a restart, a call and headphones are seen |
| 2. It is useful to anyone | Someone with another library, and no help, gets to their music |
| 3. It works on new Android | What `031` asks for is seen on Android 17 |
| 4. Published | Blaster can be installed from Google Play |

## Stage 1: it does not fail

- [ ] The widget works in the release build: today it never stops loading. [`011`](spec/features/011-widget/tasks.md), BUG-5 and BUG-6,
      T015 to T017.
- [x] No key freezes the app. [`018`](spec/features/018-external-controls/tasks.md), BUG-3, fixed on 2026-12-28.
- [x] The bars of the visualizer move smoothly. `028`, BUG-1 and BUG-2, seen by the user on 2026-12-27.
- [ ] The checks that need the user, in as few sittings as possible. [`pending.md`](pending.md) lists them all:
  - [ ] the SD card taken out and put back
  - [ ] a restart of the phone
  - [ ] a phone call
  - [ ] real headphones and the watch
  - [ ] the phone locked
- [ ] The library's database is no longer wiped on an upgrade: lift the hold of Article VIII, with `/constitution`, and ship migrations
      from then on. The user says when.

## Stage 2: it is useful to anyone

- [x] The choices of "When the queue ends" work.
      [`034`](spec/features/034-queue-controls/spec.md).
- [x] Shuffle the whole library. `034` too, with dragging and tapping in the queue.
- [x] Bring back the copy that [`024`](spec/features/024-export-playlists/spec.md) exports. [`035`](spec/features/035-import-copy/spec.md).
- [ ] A clear first use: choosing a folder, and knowing what the first scan is doing, which took 6 to 8 minutes with 5,941 songs. *No spec.*
- [ ] Songs with poor tags look right: no genre, no cover or no artist. Look at it first; it needs a spec only if something changes.
- [ ] Spanish seen on the phone. [`030`](spec/features/030-spanish-translation/tasks.md) is built; check it once the texts above are in.

Also approved, though the goal does not need them: [`032`](spec/features/032-battery-saver/spec.md) (battery saver, and Shuffle for an album) and
[`033`](spec/features/033-genre-options/spec.md) (options of a genre). The same goes for
[`036`](spec/features/036-playlist-covers/spec.md) (covers of a playlist), built, for
[`038`](spec/features/038-m3u8-playlists/spec.md) (`.m3u8` playlists, in and out), built, and for
[`039`](spec/features/039-home-refresh/spec.md) (refreshing Home), built, and for
[`040`](spec/features/040-pause-without-sound/spec.md) (pause without sound, and fades).

## Stage 3: it works on new Android

- [x] An emulator is allowed, in the container, for what the phone cannot show. Constitution 1.7.0, Article XV.
- [x] [`031`](spec/features/031-store-readiness/tasks.md): the emulator, music started with the app closed on Android 17, the notification
      permission, the system's lock screen as the one at first, and what Android's automatic backup copies.
- [ ] Decide whether Blaster's own lock screen goes to the store. Android 14 and later may want a second permission for it, and Google may
      refuse it. See "Lock screen" in [`play-store.md`](play-store.md).
- [ ] Measure the memory with the whole library. See "Memory" there.

## Stage 4: published

The steps are in [`play-store.md`](play-store.md); tick them there.

- [ ] Amend Article IV, which today says that the app is installed by hand.
- [ ] Account in Play Console, and the 12 testers.
- [ ] Signed bundle (AAB) and the choice of the signing key.
- [ ] Listing, screenshots, privacy policy and declarations.
- [ ] Closed test: 12 people for 14 days in a row.
- [ ] Production.

## After publishing

The user chose these on 2026-12-29. Each is worked on in a session of its own. `004` is built, with checks left in
[`pending.md`](pending.md); the others have a draft with its open questions:

- [x] [`041`](spec/features/041-sleep-timer/spec.md): sleep timer.
- [x] [`042`](spec/features/042-smart-playlists/spec.md): smart playlists, made of rules, and the playlists on Home.
- [x] [`043`](spec/features/043-listening-statistics/spec.md): listening statistics.
- [ ] [`045`](spec/features/045-audio-output/spec.md): the audio output in use, and choosing it.
- [x] [`004`](spec/features/004-loudness-measurement/spec.md): loudness measurement.
- [ ] More languages. *No spec.*

Not planned: an equalizer, lyrics and Android Auto, left out by the user on 2026-12-29; and a sync of our own, which needs the
network that Article III forbids.
