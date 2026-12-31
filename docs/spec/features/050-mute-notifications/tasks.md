---
title: Mute Notifications — Tasks
last_updated: 2026-12-31
status: In Progress
---

# TASKS: Mute Notifications (`tasks.md`)

## Legend

| Marker | Meaning |
| :-- | :-- |
| `[app]` | Kotlin and resources under `app/`, with the tests that prove them. |
| `[phone]` | A check on the emulator or the phone. Claude drives the emulator, and Soundwave over `adb` within Article XV; what only the user can do says so. |
| `[docs]` | Prose only: `CLAUDE.md`, `docs/`, the feature's own files. |
| `[P]` | Independent of the other `[P]` tasks in the same group: may be done in any order. |
| `→ Tnnn` | Blocked by that task. |

"Check n" is that number in the Verification of `plan.md`. The whole of `bin/test`, `bin/lint` and `bin/build` runs when a group with `[app]` tasks ends and before the merge.

## Tasks

### Group 1 — does Android do what its source says

- [x] **T001** `[phone]` On the emulator with Android 11, with a throwaway copy of the app outside the repository that adds the permission, the rule of the plan and a way to turn it on: post a notification, call, turn it off from the quick
      settings and say "on" again, lock the phone with Blaster's lock screen chosen, and restart with the rule on.
      *Done when:* it is seen that the notification arrives silenced, the call rings, the rule stays off after being turned off by hand, Blaster's lock screen shows, and after restarting and unlocking the process starts by itself. What was seen
      is written in the Approach of `plan.md`. If one fails, stop: it goes to Blocked and the user decides.

### Group 2 — the interface on paper

- [x] **T002** `[docs]` Write the change in spec `002`: the row in REQ-20, a new requirement for the page, the table of texts, and the switch among what is kept between runs; and add the item to the "Scope" of `docs/discovery.md`. → T001
      *Done when:* `002` says what the row and the page show in each state, and agrees with `spec.md`.
- [x] **T003** `[docs]` Draw it in `docs/mockup/settings.html`: the row, and the page off, on and with no access, as the user approved them on 2026-12-31; and add its line to `docs/mockup/README.md`. → T002
      *Done when:* each drawing says what `002` says, in both themes, and the other drawings of Settings have the row too.

### Group 3 — when to mute

- [x] **T004** `[app]` Write `Mute.kt`, with `MuteTurns` and what the row says, and `MuteTest` (REQ-2, REQ-5, REQ-6, REQ-9, REQ-10, REQ-11, NFR-1). → T001
      *Done when:* `bin/build` exits 0, `Mute.kt` imports nothing from Android, and `bin/test --tests '*.MuteTest'` passes every case of the plan's Tests (AC-12). No fixture: no tag is read.
- [x] **T005** `[app]` Write `NotificationMute.kt`: the switch in DataStore, `null` until read; the access and the other Do Not Disturb as flows; the rule, found, made, turned and deleted; the wake lock of the wait; the log. With the permission in the
      manifest, the name of the rule in both languages, and `NotificationMuteTest` (REQ-7, REQ-8, NFR-2 to NFR-7). → T004
      *Done when:* `bin/build` exits 0 and `bin/test --tests '*.NotificationMuteTest'` passes every case of the plan's Tests.
- [x] **T006** `[app]` Start it in `BlasterApplication.onCreate`, with `nowPlaying`, and end the mute in `PlaybackService.onDestroy` (REQ-6, NFR-1). → T005
      *Done when:* `bin/build` exits 0, and `bin/test --tests '*.Playback*'` passes as before.

### Group 4 — the screen

- [x] **T007** `[app]` In `SettingsPages.kt`, make one composable of the notice with "Open settings", and use it in the page of Lock screen. → T001
      *Done when:* `bin/build` exits 0, and the page of Lock screen has no other change.
- [x] **T008** `[app]` Add `Route.MuteSettings`, the row under "Fade on pause and play", its page, `ic_mute.xml` and the rest of the texts in both languages. The screen of access opens only from a tap, and a phone that lacks it does not
      crash (REQ-1 to REQ-5, NFR-4). → T002, T006, T007
      *Done when:* `bin/build` exits 0 and `bin/test --tests '*.TranslationTest'` passes.

### Group 5 — verification and docs

- [ ] **T009** `[phone]` Checks 1 to 3 on the emulator with Android 11: the switch and the access, what sounds and what does not, also with the screen off, and the user's own Do Not Disturb (AC-1 to AC-7). → T008
      *Done when:* each is seen holding.
- [ ] **T010** `[phone]` Checks 4 and 5 there: ended by force, restarted, the access taken away, turned off from outside, and Blaster's lock screen (AC-8, AC-9, AC-10). → T008
      *Done when:* each is seen holding.
- [ ] **T011** `[phone]` Check 6 there: Spanish, both themes and the largest text, beside the mockup; and the backup restored with no access (NFR-6). → T003, T008
      *Done when:* each is seen holding.
- [ ] **T012** `[phone]` Check 7, on the emulator with Android 17: AC-2, AC-4, AC-8 and AC-10 again. → T009, T010
      *Done when:* each is seen holding, or what differs is written in `spec.md` under "Bugs found".
- [ ] **T013** `[phone]` On Soundwave: how the row and the page look, and with the switch off, that music, pause and the other choices of Settings are as before (NFR-3). The access is not given (Article XV). → T008
      *Done when:* each is seen holding.
- [ ] **T014** `[phone]` The user, by hand, once: turn the switch on, give the access and, with music in the headphones, receive a real message and a real call (AC-11). → T009, T010
      *Done when:* the user confirms that the message is there with no sound or vibration, and that the call rings. Until then it is in `docs/pending.md`.
- [ ] **T015** `[docs]` In `CLAUDE.md`, `Mute.kt` and `NotificationMute.kt` in the layout, and the state of `050`; what is left open, in `docs/pending.md`. → T011, T012, T013
      *Done when:* they describe the code as it is.
- [ ] **T016** `[docs]` Walk the acceptance criteria in `spec.md` and tick each one seen holding, AC-13 with the three commands and the merged release manifest beside that of `master`; tick what is complete in spec `002`; set
      `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T014, T015
      *Done when:* no box is left open, or the feature stays open with what is missing in `docs/pending.md`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
