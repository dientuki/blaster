---
title: Opus Tag Reader — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-24
status: Implemented
---

# PLAN: Opus Tag Reader (`plan.md`)

## Approach

**One function.** `readOpusTags(input: InputStream): SongTags?` is the whole entrance. It takes an
`InputStream` because SAF hands one out on the phone and a test opens one from resources, so nothing
Android is needed. Inside there are three stages, one per format: Ogg pages joined into packets, the
`OpusTags` packet split into names and values, and the picture block turned into a cover.

**Unreadable is `null`; a failed read is an exception.** `null` means the bytes are not a complete
Opus header, and Kotlin makes the caller handle it. An `IOException` raised by the stream itself
passes through untouched: when the SD card is pulled out in the middle of a scan, the file is
unavailable, not broken, and the library scan (006) must be able to tell them apart.

**Page by page.** The reader takes one Ogg page at a time (at most 65 KB), straight from the stream,
and stops at the page where the tags end. Memory therefore grows only with bytes that really
arrived, and a length written in the file is compared with what is left before it is used.

**A package of its own.** Article V's Check needs a tag reader package with no Android import, and
`com.dientuki.blaster` has many, so the reader goes in `com.dientuki.blaster.tags`.

**Header gain: listen first.** Android's decoder receives the Opus header from Media3 and is
expected to apply the gain. One temporary clip on the phone settles it, and in that case no code is
written. If it fails, the fix is a step added to this plan then: an `AudioProcessor` in
`PlaybackService`'s player, which needs no new dependency.

Alternatives left out: a tagging library such as `jaudiotagger` (a dependency for about 150 lines,
which `docs/discovery.md` already decided to write), and Media3's own metadata (it needs a player
and the Android runtime).

**Reused**: JUnit and `bin/test` as they are, `PlaybackService.kt` and `res/raw/test_clip.opus` for
the gain check. `Library.kt`'s `Song` is not touched: joining both is the scan's work.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| `InputStream` | Bytes read in order, on demand | A Node `Readable`, but synchronous |
| `ByteArray` | Raw bytes; each one is signed, -128 to 127 | `Int8Array` |
| `ByteBuffer` | A cursor over bytes that reads numbers in either byte order | `DataView` with a position |
| `T?` as a result | "A value or nothing", checked by the compiler | `T \| null` under `strictNullChecks` |
| `?.let { }`, `?:` | Continue only with a value; use another if there is none | `x && f(x)`; `??` |
| `internal` | Visible in the module, not outside it | An export left out of `index.ts` |
| Test resources | Files that only tests can load | A Jest `__fixtures__` directory |

## Files

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `app/src/main/java/com/dientuki/blaster/tags/SongTags.kt` | New | `SongTags` and `Cover`, the result |
| `app/src/main/java/com/dientuki/blaster/tags/OggPackets.kt` | New | Ogg pages to packets, with the RFC 3533 link |
| `app/src/main/java/com/dientuki/blaster/tags/OpusTagReader.kt` | New | `readOpusTags`, comments and each tag's rule, with the RFC 7845 and Vorbis comment links |
| `app/src/main/java/com/dientuki/blaster/tags/PictureBlock.kt` | New | The cover, with the FLAC picture link |
| `app/src/test/java/com/dientuki/blaster/tags/OpusTagReaderTest.kt` | New | See Tests |
| `app/src/test/resources/compilation.opus`, `second_disc.opus`, `r128.opus` | New | The spec's fixtures, about 550 KB together |
| `CLAUDE.md` | Modified | The `tags` package, the fixtures that now exist, the current state |

`app/src/main/res/raw/test_clip.opus` is replaced only in the working copy for step 6 and restored.

## Steps

1. Prepare the three fixtures. The first 5 seconds of Ogg pages are copied whole and only the last
   page is marked as the end, so tags and cover stay byte for byte. `r128.opus` is then made with
   `mutagen`, the library Perceptor itself writes tags with, from its worker image, which is already
   on this computer. Proven by comparing the tags packet of each cut with its original.
2. Write `SongTags.kt`, `OggPackets.kt` and `OpusTagReader.kt` for the text tags, with the tests of
   AC-1 (cover aside), AC-2, AC-9 and the unreadable files of AC-7. **`bin/test` alone.**
3. Add the R128 gains, with AC-3 and AC-6. **`bin/test` alone.**
4. Write `PictureBlock.kt`, with AC-4, AC-5 and AC-8. **`bin/test` alone.**
5. Run `bin/test`, `bin/lint` and `bin/build`, and the checks of Articles V and XI.
6. **Phone**: install the app as it is and play the clip; then, with a copy of the clip whose header
   says -20 dB, build, install and play again at the same volume. Restore the clip and install the
   normal app again. If both sound the same, stop: a fix is added to this plan first.
7. Update `CLAUDE.md` and walk the acceptance criteria.

Step 6 depends on nothing else and may be done whenever the phone is at hand.

## Skills

None. No dependency, plugin or base image is added.

## Surface Freeze

- **A tagging, Ogg or Base64 library** — `java.util.Base64` and `java.nio` are in the JVM and in
  Android 11.
- **`READ_MEDIA_AUDIO` or `READ_EXTERNAL_STORAGE`** — nothing opens a file on the phone here.
- **Media3's `libopus` extension** — only after amending the spec.
- **A string for "unreadable"** — it belongs to the scan (006).
- **MusicBrainz ids, totals, duration, a map with every tag** — the spec leaves them out; the scan
  adds what it proves it needs.
- **Using the gains in playback** — 010; 004 only measures.

## Data Model

None.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| Tags spread over several Ogg pages: a cover fills 2 to 4 of them | Silent: only the first tags are read, or the cover is cut | Every fixture with a cover spans pages; the cover's checksum is compared |
| A packet whose last piece is exactly 255 bytes | Silent: the next packet is glued on | A synthetic test with that size |
| Signed bytes and lengths | A large length turns negative and passes the check | Read as unsigned and compared with what is left; AC-7 |
| Gain read as a whole number, or unsigned | Silent: playback would later adjust by a wrong amount | `r128.opus` holds a negative, fractional gain |
| Upper-casing names with the phone's language | Silent: in Turkish, `title` stops matching `TITLE` | `Locale.ROOT`, with a test that sets that language |
| Padding after the tags, which every Perceptor file has | A strict reader calls the file broken | Bytes after the last tag are ignored; all fixtures have it |
| A removed SD card taken for a broken file | Silent: good songs marked unreadable by 006 | `IOException` passes through; a test with a stream that fails |
| Damaged bytes inside otherwise complete tags | Silent: a wrong letter in a title | Accepted: Ogg checksums are not verified. Syncthing already checks what it copies |
| The phone ignores the header gain | Silent: a file plays at the wrong level | Step 6 |
| Commercial music in the repository | Published with it if the repository ever is | Five seconds of two songs, accepted by the user |

The process being killed, rotation and calls do not apply: nothing here runs on the phone yet.

## Tests

`app/src/test/java/com/dientuki/blaster/tags/OpusTagReaderTest.kt` — defends against tags that are
read wrong with no error anywhere: a second artist lost, a name split or joined, a cover cut short,
a gain with the wrong sign, a broken file taken as a song with no tags.

| Loads | Proves |
| :-- | :-- |
| `compilation.opus` | AC-1. AC-4: the cover is `image/jpeg`, 62,187 bytes, SHA-256 `53f9fba44211c2c5f745ee0681a805a6b85c0ee4938d895c1d3a3bfc5dd74a31`, taken from the original with `ffmpeg`. AC-9: 91,470 bytes consumed |
| `second_disc.opus` | AC-2, AC-3 |
| `r128.opus` | AC-5, AC-6 |
| Damaged copies of `compilation.opus` | AC-7 (cut inside the tags), AC-8 |
| Synthetic bytes | The rest of AC-7, and what no file in the library has: `3/13`, a full date, lower-case names, empty and invalid text, several pictures, a picture that is a link, a gain out of range, a 255-byte ending |

Every tag key the reader handles appears in a test that loads a real file, as Article IX asks. The
header gain has no JVM test: the decoder is the phone's.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

| Criterion | How |
| :-- | :-- |
| AC-1 to AC-9 | `bin/test`, with the tests above |
| AC-10 | **Phone** (step 6): the same clip twice at the same volume, the second time clearly quieter |
| AC-11 | `bin/build` and `bin/lint` exit 0; `grep -rn "import android" app/src/main/java/com/dientuki/blaster/tags` returns nothing |

After step 6, `git status` must not list `test_clip.opus`.
