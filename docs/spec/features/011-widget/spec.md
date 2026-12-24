---
title: Widget Fix and Customization
spec_version: 0.1.0
created_at: 2026-12-24
last_updated: 2026-12-24
status: Draft
---

# SPEC: Widget Fix and Customization (`spec.md`)

## Context & Goal

The home widget of spec `002` failed on the phone on 2026-12-24, while spec `006` was being checked:
the launcher showed "Problem loading widget". The user also wants to change how the widget looks,
so both are handled here instead of holding up `006`.

What was seen that day, for whoever plans this: at 10:10:58 the launcher logged `Package name
com.dientuki.blaster not found` and `Resources$NotFoundException` while drawing the widget's views,
after the app had been reinstalled and its data cleared with the widget already on the home screen.
Blaster logged no crash, and Glance's work finished with success at 10:11:44. The cause is not
known, and neither is whether Room, added by `006`, has a part in it.

It delivers the home-screen widget of the "Scope" of `docs/discovery.md`.

## Requirements

What the widget shows and does is in spec `002`, REQ-24, NFR-3 and NFR-4 (Article XIV). The changes
decided here are written there first, and in the mockup.

### Functional Requirements

- [ ] **REQ-1 (Loads)**: The widget must draw after the app is installed, updated or has its data
      cleared, with the widget already on the home screen, and after the phone restarts.
- [ ] **REQ-2 (Text)**: The widget must show text about the current song.
      [NEEDS CLARIFICATION: title and artist, or also the album? At which sizes?]
- [ ] **REQ-3 (Sizes)**: The widget must lay itself out differently as it is resized.
      [NEEDS CLARIFICATION: which shapes are wanted (for example a 4x1 strip, 2x2, 4x2), and what
      does each show?]
- [ ] **REQ-4 (Colours and background)**: The look of the widget must change.
      [NEEDS CLARIFICATION: transparency, a colour taken from the cover, a style chosen in Settings,
      or a fixed new design?]

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Android 11)**: Everything must work on Android 11, with the limits of spec `002`,
      NFR-3 and NFR-4.

## Android Surface Delta

None expected. A choice of style in Settings, or a colour taken from the cover, may change this
once REQ-4 is decided.

## User-Facing Text

[NEEDS CLARIFICATION: it depends on REQ-4; a style chosen in Settings would need strings.]

## Data Model Changes

None.

## Acceptance Criteria

- [ ] **AC-1 (failure)**: Given the widget on the home screen, when the app is installed over itself,
      then the widget draws and its buttons work, with no "Problem loading widget".
- [ ] **AC-2**: Given the widget on the home screen, when the phone restarts, then it draws.
- [ ] **AC-3**: Given a song playing, when the widget is resized to each supported shape, then each
      shows what spec `002` describes for it. [NEEDS CLARIFICATION: the shapes, see REQ-3]
- [ ] **AC-4**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **Real covers.** 007 brings them to the widget.
- **The lock screen and the media notification.** Not part of the widget.
