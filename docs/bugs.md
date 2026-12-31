# Bugs

Every bug known, in one list, so that none is forgotten. The steps, the evidence and the cause are in the `spec.md` of
its feature, under "Bugs found", with the same number. A new bug is written there first and gets a line here; once
fixed and seen working, change its status here to Fixed, with the date, and say so in the spec. What is only left to check is in
[`pending.md`](pending.md).

| Status | Spec | Bug | Breaks | What happens |
| :-- | :-- | :-- | :-- | :-- |
| Fixed, 2026-12-28 | [`002` Navigable interface](spec/features/002-navigable-interface/spec.md) | BUG-1 | REQ-13 | In landscape Now playing shows only the cover, over the bars |
| Fixed, 2026-12-28 | [`002` Navigable interface](spec/features/002-navigable-interface/spec.md) | BUG-2 | REQ-72 | In landscape the play button of Now playing is flattened, not round |
| Open | [`006` Library scan](spec/features/006-library-scan/spec.md) | BUG-1 | — | One scan of two folders found no file. Seen once, on 2026-12-24, and not explained |
| Fixed, 2026-12-30 | [`008` Playlists](spec/features/008-playlists/spec.md) | BUG-1 | AC-2 | In landscape the keyboard hides the name field of a new playlist |
| Fixed, 2026-12-30 | [`009` Radio](spec/features/009-radio/spec.md) | BUG-1 | REQ-6 | "Similar songs" in "When the queue ends" replaces the queue at once, instead of waiting for its end |
| Fixed, 2026-12-27 | [`010` Player](spec/features/010-player/spec.md) | BUG-1 | REQ-5 | "Previous" cannot get past a song that fails |
| Fixed, 2026-12-27 | [`011` Widget](spec/features/011-widget/spec.md) | BUG-1 | — | The widget works badly, as the user reports; what fails is still to be described |
| Fixed, 2026-12-27 | [`011` Widget](spec/features/011-widget/spec.md) | BUG-2 | REQ-3 | A title that does not fit cannot scroll: it waits for a focus that the launcher does not give |
| Fixed, 2026-12-27 | [`011` Widget](spec/features/011-widget/spec.md) | BUG-3 | `002` REQ-24 | Added from the launcher's list, the widget took 2x3 cells; the user chose 4x1 |
| Fixed, 2026-12-27 | [`011` Widget](spec/features/011-widget/spec.md) | BUG-4 | `002` REQ-24 | At 2x1, nearly square on the phone, the widget has no cover |
| Fixed, 2026-12-30 | [`011` Widget](spec/features/011-widget/spec.md) | BUG-5 | REQ-1 | In the release build the widget shows the loading spinner for ever: R8 removes a constructor that WorkManager needs |
| Fixed, 2026-12-30 | [`011` Widget](spec/features/011-widget/spec.md) | BUG-6 | `002` REQ-24 | In the release build the widget's buttons would do nothing: R8 removes the constructor of `PlayerAction` |
| Fixed, 2026-12-31 | [`012` MP3 support](spec/features/012-mp3-support/spec.md) | BUG-1 | Article IX | Some ID3 tags are renamed with no real file that tests it (`TCOM`, `TPUB`) |
| Fixed, 2026-12-27 | [`018` External controls](spec/features/018-external-controls/spec.md) | BUG-1 | REQ-4, AC-4 | Play does nothing with Blaster closed |
| Worked around | [`018` External controls](spec/features/018-external-controls/spec.md) | BUG-2 | — | A media button closed the app. Worked around in `UnnamedSender.kt`; the real fix is up to Media3 |
| Fixed, 2026-12-28 | [`018` External controls](spec/features/018-external-controls/spec.md) | BUG-3 | NFR-4 | A pause or next key after the process ended without stopping the service freezes the app |
| Open | [`018` External controls](spec/features/018-external-controls/spec.md) | BUG-4 | REQ-4 | On Android 11, after a restart, play with Blaster closed does nothing. Android's own fault |
| Open | [`018` External controls](spec/features/018-external-controls/spec.md) | BUG-5 | REQ-1 | A headphones' button does nothing after Bluetooth is turned on with the music playing. Seen once; the key never reached Blaster |
| Fixed, 2026-12-31 | [`019` Home screen](spec/features/019-home-screen/spec.md) | BUG-1 | REQ-6, AC-12 | An album tagged again moves ahead of those found by the same scan |
| Fixed, 2026-12-27 | [`028` Visualizer](spec/features/028-visualizer/spec.md) | BUG-1 | REQ-1 | The bars move in jumps: the position they follow changes 8 times per second, and they show 6 different blocks |
| Fixed, 2026-12-27 | [`028` Visualizer](spec/features/028-visualizer/spec.md) | BUG-2 | REQ-1 | The sound is analysed only 20 times per second, and less than half of it |
| Fixed, 2026-12-30 | [`040` Pause without sound](spec/features/040-pause-without-sound/spec.md) | BUG-1 | REQ-5 | A queue chosen with the volume at zero, after a long pause, waits with no mini player to open Now playing |
| Fixed, 2026-12-31 | [`045` Audio output](spec/features/045-audio-output/spec.md) | BUG-1 | REQ-4 | Choosing the speaker with Bluetooth headphones is undone with a notice: the phone takes 1.4 seconds and Blaster waits 1 |
| Fixed, 2026-12-31 | [`002` Navigable interface](spec/features/002-navigable-interface/spec.md) | BUG-3 | REQ-11 | In Spanish the options button of an album's screen is squeezed |
| Open | [`034` Queue Controls](spec/features/034-queue-controls/spec.md) | BUG-1 | — | A very long queue can leave the app not responding. Seen once, on the emulator |
