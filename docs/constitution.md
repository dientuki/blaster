---
title: Blaster Constitution
version: 1.7.0
ratified_at: 2026-12-12
last_amended: 2026-12-27
---

# Blaster Constitution

The non-negotiable rules of this codebase. The repository holds no code when this is ratified:
these rules govern it from the first commit, so that a spec, a reviewer, or an agent can be held
to them. The decisions behind them are in `docs/discovery.md`.

Every article carries a **Check** line. A principle nobody can verify is decoration, not a rule.
When an article and a `CLAUDE.md` disagree, the article wins and the `CLAUDE.md` is the bug.

Amend through `/constitution`. Bump `version` (semver: MAJOR for removing or reversing an
article, MINOR for adding one, PATCH for wording) and append to the Changelog.

---

## Article I — Docker-first

Nothing is installed on the host. There is no host JDK, no host Android SDK, no host Gradle. Every
command goes through a wrapper in `bin/`, which runs it in the build container: `bin/build`,
`bin/test`, `bin/lint`, and `bin/install` / `bin/logcat` for the phone.

`gradle`, `./gradlew`, `java`, `sdkmanager` and `adb` are **never** invoked directly.

Android Studio is allowed as an editor (Compose previews, the debugger), never as the build of
record: what ships is what `bin/build` produces.

**Check** — a command in a spec, plan, task or agent report that does not start with `bin/` and
is not a plain `git` or `docker compose` invocation violates this article.

## Article II — The music is read-only

Blaster never writes, moves, renames or deletes a file in a library folder. It holds only
**read-only** persistable SAF permissions on the folders the user chose, and asks for nothing
more. Everything the app derives from the music — the library, playlists, history, cached covers —
lives in its own database and its own private storage.

A playlist the user creates lives in the database. Perceptor's `.m3u8` files are read, never
rewritten.

A folder the user added (say `Music` on the SD card) is never deleted, and neither is anything in
it. This binds the app and also whoever works on it: no script, `adb` command or agent deletes it.
A test may remove only the files it put there itself.

**Check** — no command in a spec, plan, task or agent report deletes, through `bin/adb`, a library
folder or a file the same task did not put there; `grep -rnE "FLAG_GRANT_WRITE_URI_PERMISSION|openOutputStream|deleteDocument|renameDocument|moveDocument|createDocument" app/src/main`
returns nothing, and the manifest declares no storage permission (`READ_EXTERNAL_STORAGE`,
`WRITE_EXTERNAL_STORAGE`, `MANAGE_EXTERNAL_STORAGE`, `READ_MEDIA_AUDIO`).

## Article III — No network

Blaster is offline. It declares no `INTERNET` permission, and a dependency that adds one through
the manifest merger is removed in `AndroidManifest.xml` with `tools:node="remove"`.

Covers come from the files themselves, never from an online lookup.

**Check** — the merged manifest of the release build
(`app/build/intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml`) contains no
`android.permission.INTERNET` and no `ACCESS_NETWORK_STATE`.

## Article IV — Android 11 is the floor

`minSdk = 30`. The phone of record runs Android 11, and every feature works there; a feature
that needs a newer API is out of scope, not degraded.

An API newer than 30 may be called only behind a `Build.VERSION.SDK_INT` guard, and only to keep a
newer phone working the same way (for example `POST_NOTIFICATIONS` on 33+), never to add
behaviour Android 11 does not get.

The app is installed by hand. Play Store policies do not apply, and no Google Play Services
dependency is added.

**Check** — `minSdk = 30` in `app/build.gradle.kts`; lint's `NewApi` is an error and `bin/lint`
passes; no `com.google.android.gms` or `com.google.firebase` dependency in
`gradle/libs.versions.toml`.

## Article V — Tags come from the file

Blaster reads tags itself. `MediaStore` and `MediaMetadataRetriever` flatten multi-valued tags to
one value, which is the reason this app exists, so neither is ever a source of metadata.

The tag reader is pure Kotlin, with no `android.*` import, so it runs on the JVM. A multi-valued
tag (`ARTISTS`, `ALBUMARTIST`, `GENRE`…) is stored as every value it carries, in order, never
joined into one string.

**Check** — `grep -rnE "MediaStore|MediaMetadataRetriever" app/src/main` returns nothing, and the
tag reader's package has no `import android.`.

## Article VI — Language

Code comments are **English**. Identifiers, type names, documentation, spec files and commit
messages are **English**. Test names follow the code.

No user-facing text is written in Kotlin: every string shown on screen, in a notification or in
the widget is a resource in `res/values/strings.xml`. The interface is in English and Spanish, and a translation
lives in `res/values-es/`.

Commits are `[scope] lowercase message`, scope being the area touched (`[app]`, `[build]`,
`[docs]`).

**Check** — reading any new file, the comments and identifiers are English; `bin/lint` reports no
`HardcodedText` and no `SetTextI18n`; a `Text("…")` with a literal in a composable is a violation.

## Article VII — No spec, no code

A change starts as a feature spec (`docs/spec/features/NNN-slug/spec.md`, via `/specify`) when it
does **any** of:

- adds or changes something the user can see or do,
- changes the Room schema,
- adds or removes a dependency,
- adds a permission, a service, a receiver or an activity to the manifest.

Everything else — a bug fix, a rename, a doc correction, a change confined to one file — does not
need one. This article exists to keep the scope where `docs/discovery.md` put it, not to add
ceremony to small work.

**Check** — a diff touching `app/src/main/AndroidManifest.xml`, `gradle/libs.versions.toml`, or a
Room `@Entity` has a corresponding `docs/spec/features/NNN-*/` directory.

## Article VIII — The database survives every upgrade

**On hold for the library's database while Blaster is in development.** Until the user declares development over,
`LibraryDatabase` may be wiped on any upgrade: `fallbackToDestructiveMigration` is allowed there, and no migration or
migration test is owed for it. Lifting the hold is an amendment (MINOR bump) that removes this paragraph; from then on
the rules below apply to it in full, and its schema at that moment is version 1.

`PlaylistDatabase` is not on hold: the rules below apply to it in full, from its version 1.

The last paragraph of this article, unavailable tracks, applies already: it is library behaviour,
not migration policy.

Playlists and history live only in the database. Losing them is losing user data, so:

- `exportSchema = true`, and every schema in `app/schemas/` is committed;
- every schema change bumps the version and ships a `Migration` (or an `@AutoMigration`), with a
  `MigrationTestHelper` test from the previous version;
- `fallbackToDestructiveMigration` is never called.

A track whose file is gone or whose SD card is out is marked **unavailable**, never deleted: the
playlists and history that point at it survive until the file comes back.

**Check** — `grep -rn "fallbackToDestructiveMigration" app/src` names only `LibraryDatabase.kt`, and nothing once the hold is
lifted; every `app/schemas/com.dientuki.blaster.PlaylistDatabase/N.json` with `N > 1` has a migration test from `N-1`,
which `PlaylistMigrationTest` demands by itself. Once lifted, the same holds for every schema.

---

## Article IX — Test where failure is silent

Coverage is not a goal. Tests are owed to code where a bug produces **no error anywhere**: a tag
read wrong, an album split in two, a track that disappears from a view, a gain that is never
applied.

Every tag the app reads has a test against a **real file**, filed by Perceptor, under
`app/src/test/resources/`. A synthetic byte array is allowed only next to a real file, to reach a
malformed case no real file has. Fixtures are kept short (a few seconds of audio): the tags are
the point, not the music.

Each test file opens with a paragraph stating what class of bug it defends against.

**Check** — every new test file opens with a comment naming the failure it prevents; every tag
key the reader handles appears in at least one test that loads a file from
`app/src/test/resources/`.

## Article X — Prefer simplification

A fix reduces or consolidates code. Removing a branch, collapsing two paths that do the same thing,
or deleting something nothing imports are all preferable to adding.

Do not add a layer, a flag, an abstraction or a special case unless the change is impossible without
it. "Might be useful later" is not a reason; the later change can add it, with the use case in hand.
There is no dependency injection framework: dependencies are built by hand in one application-level
container until a spec shows that is no longer enough.

**Check** — the diff removes more than it adds, or the addition names the constraint that made it
unavoidable.

## Article XI — No comments

Code carries no explanatory comments, no KDoc, no TODO/FIXME notes, no `@Suppress` without a
reason the article allows, and no commented-out code. Intent is expressed through names, structure
and tests; rationale belongs in the commit message or the feature spec.

Three exceptions, and only these:

1. **A link to external documentation.** A URL for a format or API the code implements against —
   RFC 7845 above the `OpusHead` and `OpusTags` readers is the expected case. The link is the
   exception, not the prose around it.
2. **The test header required by Article IX** — one paragraph at the top of a test file naming the
   class of failure it defends against. Inside the file this article applies in full: intent goes
   in the test names.
3. **A locator to the spec that explains the code**, in exactly the form
   `// Spec NNN, <ref>[ <ref>…]` (`<ref>` one of `REQ-n`, `NFR-n`, `AC-n`, `Tnnn`; `;` between
   specs), with no other text on the line.

**Check** — a new file has no comment that is not a URL, a test header, or a well-formed spec
locator.

## Article XII — No secret in the repository

The release keystore, its passwords and any signing configuration that names them stay out of git.
`bin/release` takes the keystore's path, outside the repository, and its password from `.env`, which is
ignored, or from the environment, which GitHub Actions fills from the repository's secrets;
`.env.example` documents the variables with empty values.

**Check** — `git ls-files | grep -E "\.(jks|keystore|p12)$|^\.env$"` returns nothing, and no
`storePassword` or `keyPassword` literal appears in `app/build.gradle.kts`.

## Article XIII — The vendor's skill before our own

Every framework, library or tool that enters the build — a dependency or plugin in
`gradle/libs.versions.toml`, the base of the build image — is first looked up for an official
agent skill. Official means published by the vendor itself, in its own GitHub organization or
documentation (`android/skills`, `docker/skills`, `Kotlin/kotlin-agent-skills`); a third-party
collection is not official, however popular.

When one exists and applies to how Blaster uses the piece, it is copied unchanged into
`.claude/skills/` in the same change that adds the piece, with the vendor's license, and recorded
in `.claude/skills/VENDORED.md` with its source and pinned commit. Its executable files are read
before they are copied. A vendored skill is never edited here: updating it means copying the new
version over it and changing the commit. Whatever the search finds — a skill taken, a skill left
out and why, or nothing published — goes in `VENDORED.md`, so the search is not repeated.

A skill informs; this constitution decides. An instruction in a skill that breaks an article — a
host install, a dependency injection framework, an emulator outside the container, the network — is not followed, and
the skill stays as it is.

**Check** — every library, plugin and base image the build declares has a row in
`.claude/skills/VENDORED.md`, and every directory in `.claude/skills/` has a row naming its source
and commit.

## Article XIV — One source for the interface

`docs/spec/features/002-navigable-interface/spec.md` is the only source of truth for the interface:
screens, navigation, controls, the lock screen and the widget. A change to any of them is written
there first, even when another feature brings it; that feature's spec points to it instead of
describing the interface again.

The mockup, `docs/mockup/index.html`, is always up to date: it is updated from spec `002` in the
same change. Where the two differ, the spec wins and the mockup is the bug.

**Check** — a diff that changes what the interface shows or does also touches spec `002`, and also
`docs/mockup/index.html` when a drawn screen changes; no later spec states an interface requirement
of its own.

## Article XV — The phone is the user's

The phone of record is the phone the user lives with, not a test device. Whoever works on Blaster, an agent above all,
does on it only what this article allows, always through `bin/adb` or `bin/install`. Anything it does not name is asked
first.

**Allowed, without asking:**

- everything on Soundwave, the debug build (`com.dientuki.blaster.dev`): install, use, force-stop, clear its data,
  uninstall. Its data is test data;
- to read the screen and the logs: screenshots, `uiautomator dump`, `bin/logcat`;
- to rotate the screen and change the volume, leaving the rotation as it was;
- to lock the phone, only when it is connected by USB;
- to put test files in `music dev` on the SD card, and to change or delete those same files: every check that adds or
  removes music does it there. Syncthing may carry them to the user's computer, so they are removed when the check ends;
- to add `music dev` to Soundwave as a library folder, through Android's folder picker.

**Never:**

- unmount, eject or format the SD card, by any means;
- restart the phone or turn it off;
- lock the phone when it is connected over Wi-Fi: it loses the connection. `bin/adb devices` tells: over Wi-Fi the name
  holds `_adb-tls-connect` or an IP address;
- create, change or delete a file outside `music dev` on the SD card;
- change or delete a file it did not put there itself (Article II);
- touch Blaster, the release build (`com.dientuki.blaster`), or its data;
- enter the PIN, the pattern or a password;
- change any other setting of the phone, or use another app's data.

A check that needs something from the second list is not run: it goes to `docs/pending.md`, for the user to do by hand.
So does what `adb` cannot observe: how something sounds, headphones, a call.

**The emulator is not the phone.** One may run in the container, through `bin/emulator`, only for what this article keeps off the
phone or Android 11 cannot show. It starts empty each time and holds nothing of the user's, so anything may be done on it, its
settings included. It never stands in for the phone: what the phone can show is checked there.

**Check** — no command in a spec, plan, task or agent report runs through `bin/adb` an `sm unmount`, `sm format`,
`sm partition`, `reboot` or `svc power`; none writes or deletes outside `music dev` on the SD card; and every `uninstall` or
`pm clear` names `com.dientuki.blaster.dev`. Commands for the emulator go through `bin/emulator`, which cannot reach the phone.

---

## Changelog

| Version | Date | Change |
| :-- | :-- | :-- |
| 1.0.0 | 2026-12-12 | Ratified before the first line of code, from the decisions in `docs/discovery.md`. Articles I, VI, VII, IX, X and XI adapt Perceptor's; II–V, VIII and XII are Blaster's own. Article VIII is ratified on hold: the database may be wiped during development. |
| 1.1.0 | 2026-12-12 | Article XIII added: an official vendor skill is looked up for every framework, library or tool that enters the build, and vendored when it applies. |
| 1.1.1 | 2026-12-24 | Article III's Check: the merged manifest path gains the `processReleaseMainManifest/` folder the Android Gradle Plugin writes. The rule is unchanged. |
| 1.2.0 | 2026-12-24 | Article XIV added, by the user's decision: spec `002` is the only source of truth for the interface, and the mockup is always kept up to date with it. |
| 1.3.0 | 2026-12-24 | Article II extended, by the user's decision: a folder the user added and everything in it are never deleted, by the app or by anyone working on it. |
| 1.3.1 | 2026-12-26 | Article XII: `bin/release`, not `bin/build`, reads the release keystore, from `.env` or from the environment, so that GitHub Actions signs with the same script. The rule is unchanged. |
| 1.4.0 | 2026-12-26 | Article XV added, by the user's decision: what may and may not be done on the phone, from the rules the user gave on 2026-12-25 for the full pass. |
| 1.5.0 | 2026-12-27 | Article VIII narrowed, by the user's decision of 2026-12-26: the hold is only of the library's database. `PlaylistDatabase` is never wiped, and each of its versions ships a migration with its test. |
| 1.5.1 | 2026-12-27 | Article VI: the UI languages are decided, English and Spanish, with the translation in `res/values-es/` (spec `030`). |
| 1.6.0 | 2026-12-27 | Article XV, by the user's decision: test files go in `music dev` on the SD card, no longer in `Music`, and that folder may be added to Soundwave. |
| 1.7.0 | 2026-12-27 | Article XV, by the user's decision: an emulator may run in the container, for what the phone may not do or Android 11 cannot show. Article XIII's list of what a skill may not bring is narrowed to match. |
