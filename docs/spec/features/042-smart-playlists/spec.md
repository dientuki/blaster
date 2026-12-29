---
title: Smart Playlists
spec_version: 0.1.0
created_at: 2026-12-29
last_updated: 2026-12-29
status: Draft
---

# SPEC: Smart Playlists (`spec.md`)

## Context & Goal

Blaster's mixes (`016`) are made from the tags and from what was heard, but the user does not choose their rules, and they change by themselves. A playlist (`008`)
holds exactly what the user puts in it, song by song. Nothing in between answers "metal I have not heard in three months" or "what I added this year".

Once this ships, the user describes the songs they want with a few rules and Blaster finds them. It uses what sets Blaster apart: in the user's library, 5,183 of 5,941 songs
have several genres, so joining and excluding genres gives results that a player which flattens them cannot give.

It is not in the "Scope" of `docs/discovery.md`. The user decided on 2026-12-29 to widen it. `docs/roadmap.md` puts it after publishing.

## Requirements

A **rule** compares one thing of a song with a value, as in "Genre is Metal". "Heard" means what `016`, REQ-9, says. What is marked as decided was decided by the user on
2026-12-29; the rest is proposed.

### Functional Requirements

**Rules**

- [ ] **REQ-1 (Make one)**: The user must be able to create a playlist with a name and one or more rules. The name follows `008`, REQ-2, and is not shared with another playlist, smart or not.
- [ ] **REQ-2 (What can be asked)**: Rules must be able to ask for these, all of them already known to Blaster:

      | Thing | Comparisons |
      | :-- | :-- |
      | Genre, artist | is, is not |
      | Year of the album | is, before, after |
      | Date added | in the last N days, before that |
      | Times heard | more than, fewer than, never |
      | Last heard | in the last N days, not in the last N days |
      | Favorite | yes, no |

      [NEEDS CLARIFICATION: is this list right for a first version? Album, length, folder and format are left out to keep the screen small.]
- [ ] **REQ-3 (Several values)**: A song with several genres must meet "Genre is Metal" when any of them is Metal, and "Genre is not Live" only when none of them is Live. The same goes for artists.
- [ ] **REQ-4 (How rules join)**: [NEEDS CLARIFICATION: how do rules join? The user wants to decide it from the design, not in the abstract. Options to draw: (a) one choice for the whole
      playlist, all the rules or any of them; (b) always all, where a rule takes several values, as in "Genre is any of Metal, Punk"; (c) groups of rules, the most powerful and the hardest to
      use on a phone. Try each one with "metal or punk, not live, not heard in 90 days".]
- [ ] **REQ-5 (Never heard)**: A song never heard must meet "not in the last N days" and "fewer than".
- [ ] **REQ-6 (Order and size)**: [NEEDS CLARIFICATION: can the user choose the order (name, date added, most heard, random) and a limit of songs, as in "the 50 most heard"? Without a limit
      "most heard" cannot be asked. With a random order, when does it change?]
- [ ] **REQ-7 (See it before saving)**: While the rules are edited, the user must see how many songs meet them, zero included. Zero can be saved.

**Living with it**

- [ ] **REQ-8 (Up to date)**: [NEEDS CLARIFICATION: when do its songs change? Proposed: by themselves, following the library, Favorites and what is heard. The others: only when the user asks, or rules that
      make a normal playlist once.]
- [ ] **REQ-9 (What sounds)**: Playing it must take its songs as they are at that moment. Whatever changes later must not touch the queue: hearing a song must not take it out of what is
      sounding.
- [ ] **REQ-10 (As a playlist)**: It must be in Playlists with the user's, told apart at a glance, with its cover (`036`), its song count, and the options Play, Shuffle, Play next, Add to queue, Rename, Export
      and Delete (`038`, REQ-20), and one more to edit its rules.
- [ ] **REQ-11 (Not by hand)**: Its songs must not be added, taken out or moved by hand, and it must not be offered where the user adds a song to a playlist.
- [ ] **REQ-12 (Songs out of reach)**: A song whose card is out must be shown greyed if it meets the rules, as in any playlist, and must not be played.
- [ ] **REQ-13 (A value that is gone)**: A rule that names a genre or an artist no longer in the library must stay as written and find nothing. It must work again by itself if they come back.

**Copies**

- [ ] **REQ-14 (Android's backup)**: Its name and rules must be in Android's automatic backup, as the playlists are (`031`). What was heard is not in it, so on another phone the rules about it start from nothing.
- [ ] **REQ-15 (`.m3u8`)**: Export must share the songs it has at that moment (`038`). Importing that file gives a normal playlist.
- [ ] **REQ-16 (The JSON copy)**: [NEEDS CLARIFICATION: does the copy of `024` and `035` take the rules too? If so, a copy made by this version must still be accepted by an older Blaster, which ignores what it does not
      know (`035`, REQ-14). If not, Import does not bring them back, and the user must be told.]

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Fast)**: With the user's 5,941 songs and five years of what was heard, the count of REQ-7 must follow a change within 300 ms, and opening Playlists with 20 smart ones must not stutter.
- [ ] **NFR-2 (Outlives the library)**: Its rules must survive a wiped or rescanned library and every upgrade (Article VIII).
- [ ] **NFR-3 (Playback first)**: Working out its songs must cut no music.
- [ ] **NFR-4 (Failure)**: If what was heard cannot be read, or the rules cannot be saved, a notice must say so, and no other playlist is touched. A playlist whose rules need what was heard must not pass for one
      in which every song was never heard.

## Interface

Spec `002` is the only source for the interface (Article XIV). Nothing is written there yet: it is chosen first, among sketches.

[NEEDS CLARIFICATION: how are the rules made on a phone? The user asked on 2026-12-29 to think it from the design. To draw: the list of rules in each form of REQ-4; adding a rule (what, how, which value, with many genres to
choose from); how one starts, from the button of Playlists or from a genre or an artist already on screen; a few ready examples to begin with; and how it looks among the other
playlists.]

Once chosen, it is written in `002` and drawn in `docs/mockup/playlists.html`, in the same change.

## Android Surface Delta

None. No permission, component, dependency or call above API 30.

## User-Facing Text

Only what does not depend on the sketches. The names of the things and comparisons of REQ-2 are added with the interface.

| Resource name | English | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `smart_new` | `New smart playlist` | `Nueva lista inteligente` | Title and button |
| `smart_edit` | `Edit rules` | `Editar reglas` | Option of a smart playlist |
| `smart_add_rule` | `Add a rule` | `Agregar una regla` | While editing |
| `smart_empty` | `No song meets these rules.` | `Ninguna canción cumple estas reglas.` | With no songs |
| `smart_save_failed` | `The rules could not be saved.` | `No se pudieron guardar las reglas.` | Failure of NFR-4 |
| `smart_heard_failed` | `What you have heard could not be read.` | `No se pudo leer lo que escuchaste.` | Failure of NFR-4 |

## Data Model Changes

| Entity | Change | Nullable / default | Survives an upgrade? |
| :-- | :-- | :-- | :-- |
| Smart playlist, in the `playlists` database | New: its name and how its rules join, with its order and limit if REQ-6 keeps them | Not null | Yes: that database's version goes up, from the one it has then (7 today), with a migration and its test data |
| Rule, in the same database | New: what it asks, how it compares and its value. Genres and artists are kept by name, never by an id of the library, which may be wiped | Not null | The same |

## Acceptance Criteria

On the phone, everything is done on Soundwave, with test songs in `music dev` (Article XV).

- [ ] **AC-1**: Given songs with the genres "Metal; Live", "Metal" and "Punk", when a playlist asks for Metal and not Live, then it holds only the second.
- [ ] **AC-2**: Given a playlist of songs never heard, when one of them is heard past its half, then it leaves the playlist as REQ-8 says, and goes on sounding with its queue whole.
- [ ] **AC-3**: Given a smart playlist, when Playlists is opened, then it is told apart from the others, and has the options of REQ-10. It is not offered when adding a song to a playlist.
- [ ] **AC-4**: Given a song added by a scan that meets the rules, when the scan ends, then the playlist has it.
- [ ] **AC-5 (failure)**: Given a rule on a genre whose songs are all taken out of `music dev`, when it is scanned, then the playlist says that no song meets the rules, and its rule is still there; when they come
      back, so do they in the playlist.
- [ ] **AC-6**: When a smart playlist is exported, then its `.m3u8` holds the songs on the screen, in that order.
- [ ] **AC-7**: Given a smart playlist, when the library is scanned again from nothing, then it holds the same songs.
- [ ] **AC-8 (failure)**: `bin/test` passes a test in which saving the rules fails: nothing is saved and the caller is told.
- [ ] **AC-9**: `bin/test` passes tests of every comparison of REQ-2 just inside and just outside its limit, of REQ-3 with the four genres of `second_disc.opus`, of REQ-5 and of
      REQ-13, and the migration test of `027`.
- [ ] **AC-10**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **Suggestions made by themselves.** That is what the mixes (`016`) are for.
- **Rating songs with stars.** Blaster has none.
- **Rules inside rules without limit**, whatever REQ-4 decides.
- **Rules on the text of a tag** that Blaster does not keep.
- **Smart playlists of other players.** Each one has its own format.
