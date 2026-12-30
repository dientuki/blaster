---
title: Smart Playlists
spec_version: 0.2.0
created_at: 2026-12-29
last_updated: 2026-12-29
status: Approved
---

# SPEC: Smart Playlists (`spec.md`)

## Context & Goal

Blaster's mixes (`016`) are made from the tags and from what was heard, but the user does not choose their rules, and they change by themselves. A playlist (`008`)
holds exactly what the user puts in it, song by song. Nothing in between answers "metal I have not heard in three months" or "what I added this year".

Once this ships, the user describes the songs they want with a few rules and Blaster finds them. It uses what sets Blaster apart: in the user's library, 5,183 of 5,941 songs
have several genres, so joining and excluding genres gives results that a player which flattens them cannot give.

The user decided on 2026-12-29 to widen the "Scope" of `docs/discovery.md` with it. `docs/roadmap.md` puts it after publishing.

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

      Album, length, folder and format are left out to keep the screen small.
- [ ] **REQ-3 (Several values)**: A song with several genres must meet "Genre is Metal" when any of them is Metal, and "Genre is not Live" only when none of them is Live. The same goes for artists.
- [ ] **REQ-4 (How rules join)**: A song must meet all the rules. A rule on genre or artist takes one or more values, as in "Genre is any of Metal, Punk" or "Genre is none of Live, Demo".
      One choice of all or any for the whole playlist, and groups of rules, were drawn and left out on 2026-12-29: the user found choosing among them too complex.
- [ ] **REQ-5 (Never heard)**: A song never heard must meet "not in the last N days" and "fewer than".
- [ ] **REQ-6 (Order and size)**: The user must be able to choose the order (name, last added first, most heard first, longest unheard first, random) and a limit of 25, 50 or 100 songs, or none. The
      limit takes the first songs in that order, as in "the 50 most heard". A new one starts by name and with no limit. The random order must
      change each time Blaster is opened, as Home's Random does (`019`, REQ-9), and stay the same until then; with a limit, so do the songs it takes. Decided.
- [ ] **REQ-17 (Where one starts)**: It must start empty, from the options of an artist or a genre with that one as its first rule, or from one of these examples, which the user can change before saving: "Not heard in a
      while" (last heard not in the last 90 days, longest unheard first), "Added this month" (added in the last 30 days, last added first), "The 50 most heard" (heard more than 0 times, most heard first, limit 50) and
      "Favorites I forgot" (favorite, and last heard not in the last 90 days).
- [ ] **REQ-7 (See it before saving)**: While the rules are edited, the user must see how many songs meet them, zero included. Zero can be saved.

**Living with it**

- [ ] **REQ-8 (Up to date)**: Its songs must change by themselves: a song comes in or goes out when the library, Favorites or what is heard changes, and also when only time passes, as one heard 31 days ago with "in the last 30 days".
      Nothing is asked of the user. Decided.
- [ ] **REQ-9 (What sounds)**: Playing it must take its songs as they are at that moment. Whatever changes later must not touch the queue: hearing a song must not take it out of what is
      sounding.
- [ ] **REQ-10 (As a playlist)**: It must be in Playlists with the user's, told apart by an icon at the left of its song count (a brain for a smart one, a hand for one made by hand, none for Favorites), there and on the playlist's own screen, with its cover (`036`), its song count, and the options Play, Shuffle, Play next, Add to queue, Rename, Export
      and Delete (`038`, REQ-20), and one more to edit its rules.
- [ ] **REQ-11 (Not by hand)**: Its songs must not be added, taken out or moved by hand, and it must not be offered where the user adds a song to a playlist.
- [ ] **REQ-12 (Songs out of reach)**: A song whose card is out must be shown greyed if it meets the rules, as in any playlist, and must not be played.
- [ ] **REQ-13 (A value that is gone)**: A rule that names a genre or an artist no longer in the library must stay as written and find nothing. It must work again by itself if they come back.

**Copies**

- [ ] **REQ-14 (Android's backup)**: Its name and rules must be in Android's automatic backup, as the playlists are (`031`). What was heard is not in it, so on another phone the rules about it start from nothing.
- [ ] **REQ-15 (`.m3u8`)**: Export must share the songs it has at that moment (`038`). Importing that file gives a normal playlist.
- [ ] **REQ-16 (The JSON copy)**: The copy of `024` must take each smart playlist with its name, rules, order and limit, and Import (`035`) must bring them back. Decided. The copy must still be accepted by an older Blaster, which ignores
      what it does not know (`035`, REQ-14), and a copy with no smart playlists must be imported as until now. If the phone has a smart playlist with the same name and the same rules, order and limit, nothing is added; if a playlist with that name
      is anything else, the one of the copy must be imported with " (2)" after its name, as in `035`, REQ-7, and importing the same copy again must add nothing. Export must be possible with smart playlists alone.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Fast)**: With the user's 5,941 songs and five years of what was heard, the count of REQ-7 must follow a change within 300 ms, and opening Playlists with 20 smart ones must not stutter.
- [ ] **NFR-2 (Outlives the library)**: Its rules must survive a wiped or rescanned library and every upgrade (Article VIII).
- [ ] **NFR-3 (Playback first)**: Working out its songs must cut no music.
- [ ] **NFR-4 (Failure)**: If what was heard cannot be read, or the rules cannot be saved, a notice must say so, and no other playlist is touched. A playlist whose rules need what was heard must not pass for one
      in which every song was never heard.

## Interface

What the screens show is in spec `002`, REQ-82 and REQ-83, with what changed for it in REQ-18, REQ-55, REQ-61 and REQ-71, and in `docs/mockup/playlists.html`, where it works, and
`docs/mockup/library.html`, as Article XIV asks. The user chose it on 2026-12-29 from sketches that also had a funnel in place of the brain, and smart playlists under a heading of their own.

Closing the rules with changes not saved asks first: decided by the user on 2026-12-29.

## Android Surface Delta

None. No permission, component, dependency or call above API 30.

## User-Facing Text

The name, year, date added, song count, Cancel and a name already taken use texts that exist (`playlist_name`, `sort_name`, `sort_year`, `sort_added`, `song_count`, `playlist_cancel`, `playlist_name_taken`), and so do the
fields to search (`search_genres`, `search_artists`).

| Resource name | English | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `smart_new_sheet` | `New` | `Nueva` | Heading of the sheet of "+" in Playlists |
| `smart_kind_manual` | `Playlist` | `Lista` | That sheet: one made by hand |
| `smart_kind_manual_text` | `You add the songs` | `Vos agregás las canciones` | Under it |
| `smart_kind_smart` | `Smart playlist` | `Lista inteligente` | That sheet: a smart one; and spoken: the brain |
| `smart_kind_smart_text` | `You make rules, and it finds the songs` | `Vos ponés las reglas y ella busca las canciones` | Under it |
| `smart_mark_manual` | `Made by hand` | `Hecha a mano` | Spoken: the hand |
| `smart_examples` | `Start from an example` | `Empezar con un ejemplo` | That sheet: heading of the examples |
| `smart_example_unheard` | `Not heard in a while` | `Hace mucho que no suenan` | Example, and the name it starts with |
| `smart_example_unheard_text` | `Last heard not in the last 90 days` | `Sin escuchar en los últimos 90 días` | Under it |
| `smart_example_added` | `Added this month` | `Agregadas este mes` | Example, and its name |
| `smart_example_added_text` | `Date added in the last 30 days` | `Agregadas en los últimos 30 días` | Under it |
| `smart_example_most` | `The 50 most heard` | `Las 50 más escuchadas` | Example, and its name |
| `smart_example_most_text` | `Most heard first, up to 50 songs` | `Las más escuchadas primero, hasta 50` | Under it |
| `smart_example_favorites` | `Favorites I forgot` | `Favoritas olvidadas` | Example, and its name |
| `smart_example_favorites_text` | `Favorite, and not heard in 90 days` | `Favoritas, sin escuchar en 90 días` | Under it |
| `smart_new` | `New smart playlist` | `Nueva lista inteligente` | Title, and option of an artist and a genre |
| `smart_edit` | `Edit rules` | `Editar reglas` | Title, option of a smart playlist, and spoken: the box with its rules |
| `smart_save` | `Save` | `Guardar` | Title bar |
| `smart_add_rule` | `Add a rule` | `Agregar una regla` | Button, and heading of its sheet |
| `smart_remove_rule` | `Remove rule` | `Quitar regla` | Spoken: button of a card |
| `smart_no_rules_text` | `Add a rule to say which songs you want. A song must meet all of them.` | `Agregá una regla para decir qué canciones querés. Cada canción tiene que cumplir todas.` | With no rules |
| `smart_no_rules` | `No rules yet` | `Todavía no hay reglas` | In place of the count, with no rules |
| `smart_count` | `%d song meets the rules` / `%d songs meet the rules` | `%d canción cumple las reglas` / `%d canciones cumplen las reglas` | The count (plural) |
| `smart_genre` | `Genre` | `Género` | What a rule asks |
| `smart_artist` | `Artist` | `Artista` | The same |
| `smart_times` | `Times heard` | `Veces escuchada` | The same |
| `smart_heard` | `Last heard` | `Última escucha` | The same |
| `smart_favorite` | `Favorite` | `Favorita` | The same |
| `smart_is` | `is %s` | `es %s` | A rule in words: one value |
| `smart_is_any` | `is any of %s` | `es alguno de %s` | The same: several |
| `smart_is_not` | `is not %s` | `no es %s` | The same: one, left out |
| `smart_is_none` | `is none of %s` | `no es ninguno de %s` | The same: several, left out |
| `smart_before` | `before %d` | `antes de %d` | The same: year |
| `smart_after` | `after %d` | `después de %d` | The same: year |
| `smart_in_last` | `in the last %d day` / `in the last %d days` | `en el último %d día` / `en los últimos %d días` | The same: date added and last heard (plural) |
| `smart_not_in_last` | `not in the last %d day` / `not in the last %d days` | `no en el último %d día` / `no en los últimos %d días` | The same: last heard (plural) |
| `smart_before_last` | `before the last %d day` / `before the last %d days` | `antes del último %d día` / `antes de los últimos %d días` | The same: date added (plural) |
| `smart_more_than` | `more than %d time` / `more than %d times` | `más de %d vez` / `más de %d veces` | The same: times heard (plural) |
| `smart_fewer_than` | `fewer than %d time` / `fewer than %d times` | `menos de %d vez` / `menos de %d veces` | The same: times heard (plural) |
| `smart_never` | `never` | `nunca` | The same: times heard |
| `smart_yes` | `Yes` | `Sí` | Favorite |
| `smart_no` | `No` | `No` | Favorite |
| `smart_op_any` | `Is any of` | `Es alguno de` | Sheet of a genre or an artist |
| `smart_op_none` | `Is none of` | `No es ninguno de` | The same |
| `smart_op_is` | `Is` | `Es` | Sheet of the year |
| `smart_op_before` | `Before` | `Antes de` | The same |
| `smart_op_after` | `After` | `Después de` | The same |
| `smart_op_in_last` | `In the last` | `En los últimos` | Sheets of date added and last heard |
| `smart_op_not_in_last` | `Not in the last` | `No en los últimos` | Sheet of last heard |
| `smart_op_before_last` | `Before the last` | `Antes de los últimos` | Sheet of date added |
| `smart_op_more` | `More than` | `Más de` | Sheet of times heard |
| `smart_op_fewer` | `Fewer than` | `Menos de` | The same |
| `smart_op_never` | `Never` | `Nunca` | The same |
| `smart_days` | `day` / `days` | `día` / `días` | Beside the number (plural) |
| `smart_times_unit` | `time` / `times` | `vez` / `veces` | The same (plural) |
| `smart_a_year` | `A year` | `Un año` | Usual value: 365 days |
| `smart_less` | `Less` | `Menos` | Spoken: button that lowers the number |
| `smart_more` | `More` | `Más` | Spoken: button that raises it |
| `smart_never_included` | `Songs never heard are in too.` | `Las que nunca escuchaste también entran.` | Sheet of last heard, with "Not in the last" |
| `smart_done` | `Done` | `Listo` | Sheets of a rule, and of order and limit |
| `smart_order_limit` | `Order and limit` | `Orden y límite` | Heading of the sheet |
| `smart_order` | `Order` | `Orden` | Button |
| `smart_limit` | `Limit` | `Límite` | Button and sheet |
| `smart_no_limit` | `None` | `Ninguno` | Limit |
| `smart_order_added` | `Last added first` | `Últimas agregadas primero` | Order |
| `smart_order_most` | `Most heard first` | `Más escuchadas primero` | Order |
| `smart_order_unheard` | `Longest unheard first` | `Más tiempo sin escuchar primero` | Order |
| `smart_order_random` | `Random` | `Al azar` | Order |
| `smart_empty` | `No song meets these rules.` | `Ninguna canción cumple estas reglas.` | A smart playlist with no songs |
| `smart_discard_title` | `Discard the changes?` | `¿Descartar los cambios?` | Dialog: closing with changes not saved |
| `smart_discard` | `Discard` | `Descartar` | That dialog |
| `smart_keep_editing` | `Keep editing` | `Seguir editando` | That dialog |
| `smart_save_failed` | `The rules could not be saved.` | `No se pudieron guardar las reglas.` | Failure of NFR-4 |
| `smart_heard_failed` | `What you have heard could not be read.` | `No se pudo leer lo que escuchaste.` | Failure of NFR-4 |

## Data Model Changes

| Entity | Change | Nullable / default | Survives an upgrade? |
| :-- | :-- | :-- | :-- |
| Smart playlist, in the `playlists` database | New: its name, its order and its limit | Not null | Yes: that database's version goes up, from the one it has then (7 today), with a migration and its test data |
| Rule, in the same database | New: what it asks, how it compares and its value. Genres and artists are kept by name, never by an id of the library, which may be wiped | Not null | The same |

## Acceptance Criteria

On the phone, everything is done on Soundwave, with test songs in `music dev` (Article XV).

- [ ] **AC-1**: Given songs with the genres "Metal; Live", "Metal" and "Punk", when a playlist asks for Metal and not Live, then it holds only the second.
- [ ] **AC-2**: Given a playlist of songs never heard, when one of them is heard past its half, then it leaves the playlist by itself, and goes on sounding with its queue whole.
- [ ] **AC-3**: Given a smart playlist, when Playlists is opened, then it is told apart from the others, and has the options of REQ-10. It is not offered when adding a song to a playlist.
- [ ] **AC-4**: Given a song added by a scan that meets the rules, when the scan ends, then the playlist has it.
- [ ] **AC-5 (failure)**: Given a rule on a genre whose songs are all taken out of `music dev`, when it is scanned, then the playlist says that no song meets the rules, and its rule is still there; when they come
      back, so do they in the playlist.
- [ ] **AC-6**: When a smart playlist is exported, then its `.m3u8` holds the songs on the screen, in that order.
- [ ] **AC-7**: Given a smart playlist, when the library is scanned again from nothing, then it holds the same songs.
- [ ] **AC-8 (failure)**: `bin/test` passes a test in which saving the rules fails: nothing is saved and the caller is told.
- [ ] **AC-9**: `bin/test` passes tests of every comparison of REQ-2 just inside and just outside its limit, of REQ-3 with the four genres of `second_disc.opus`, of REQ-5 and of
      REQ-13, and the migration test of `027`.
- [ ] **AC-10**: `bin/test` passes tests in which a song leaves "in the last 30 days" only because the days pass, in which the random order holds until Blaster is opened again, and in which the limit takes the first songs of each order.
- [ ] **AC-11**: Given a smart playlist, when a copy is exported, the playlist deleted and the copy imported, then it is back with its rules, order and limit; importing it again adds nothing.
- [ ] **AC-12**: Given rules with a change not saved, when the screen is closed with its button or with Back, then a dialog asks; Keep editing goes back to them as they were left, and Discard leaves the playlist as it was. With no change, nothing is asked.
- [ ] **AC-13**: Given the options of an artist and of a genre, when New smart playlist is chosen, then the rules open with that one; and each example opens with what REQ-17 says.
- [ ] **AC-14**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **Suggestions made by themselves.** That is what the mixes (`016`) are for.
- **Rating songs with stars.** Blaster has none.
- **Rules inside rules without limit**.
- **Rules on the text of a tag** that Blaster does not keep.
- **Smart playlists of other players.** Each one has its own format.
