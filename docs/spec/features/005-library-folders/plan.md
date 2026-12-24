---
title: Library Folders — Implementation Plan
spec_version: 0.2.0
last_updated: 2026-12-24
status: Approved
---

# PLAN: Library Folders (`plan.md`)

## Approach

**Android's address is the only thing stored.** The picker returns an address (a tree URI) such as
`…/tree/1234-ABCD%3AMusic%2FPerceptor`. It already holds the volume, `primary` for internal storage
or the card's own id, and the path. Blaster keeps the set of addresses in the DataStore file that
002 created for the lock screen choice, and derives the rest: name, location and state. The list
that Android keeps of granted folders would be enough without storing anything, but a folder whose
access is lost vanishes from it, and the spec forbids that (NFR-4). Room is not used: it arrives with
006 and may be wiped (NFR-5).

Folders are listed alphabetically by path. A USB drive chosen whole has no path, so its location, "SD
card", is also its name.

**One class behind the screen.** `LibraryFolders`, held by `BlasterApplication` like
`LockStyleSetting`, adds, removes and publishes the folders with their state. The rule that decides
whether two folders overlap is apart, in pure Kotlin, so it is tested on the JVM.

**State by asking, every two seconds, only while the screen shows.** For each folder: no read
permission in Android's list means access lost; otherwise a query for the folder's own entry, never
its children, answers connected or unavailable. The alternative was to listen for cards coming and
going (`StorageVolumeCallback`), but Android's storage provider updates itself from the same event,
so the first answer could be the old one, and a renamed folder raises no event at all. Asking again
covers opening the screen, returning to it, cards and renames with one mechanism, and stops when the
screen is hidden.

**Adding is one transaction.** The checks (another app's folder, same folder, overlap) and taking the
permission run inside the DataStore edit, which reads the list as it is on disk. The published list
starts empty when the process has just been created, which is what happens if Android kills Blaster
while the picker is open; checking against that would let a duplicate through.

**Restoring access** (added after T004, by the user's request). No app can ask again for a folder's
permission by itself: only the picker grants it. Tapping a folder with access lost opens the picker
with that folder's document address as its starting point, and the answer goes through the normal
add, which already restores it. A folder that no longer exists leaves the picker to start elsewhere.

**Reused**: `LockStyle.kt`'s DataStore, `FoldersScreen.kt` with its cards and button, `TitleBar` and
`IconAction` from `Components.kt`, `BlasterApplication` as the container.

`Library` loses its `folders` and `Folder` its `songCount`: nothing can fill it before 006, so
connected folders always show the animation, and 006 adds the count.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| Storage Access Framework, tree URI | The system's picker and the address it returns for a folder | `showDirectoryPicker()` and its handle |
| `takePersistableUriPermission` | Keeps the access after a restart | A directory handle saved with its permission granted |
| `ContentResolver.query`, `Cursor` | Asks another app for rows; here, one folder's entry | `fetch` to a local service; an iterator over rows |
| `rememberLauncherForActivityResult` | Opens another app's screen and receives its answer | `await` on a file dialog, as a callback |
| `channelFlow`, `collectLatest` | A stream that restarts its work when its input changes | A `useEffect` that cleans up and runs again |
| `collectAsStateWithLifecycle` | Reads a stream only while the screen is visible | `useSyncExternalStore` that unsubscribes on `visibilitychange` |
| `withContext(Dispatchers.IO)`, `flowOn` | Runs work off the main thread | A worker |
| `NonCancellable` | Finishes even if the screen is left | A promise nobody aborts |
| `stringSetPreferencesKey` | A set of strings in DataStore | `localStorage` holding a JSON array |
| `AlertDialog`, `SnackbarHost` | Confirmation; notice that goes away by itself | Modal; toast |
| `rememberInfiniteTransition` | An endless animation | CSS `animation: … infinite alternate` |

## Files

All Kotlin files are in `app/src/main/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `FolderPath.kt` | New | Volume and path of a folder, read from its document id, and the overlap rule. No Android import |
| `LibraryFolders.kt` | New | `Folder`, `FolderState`, `Refusal`, and the class that adds, removes and publishes |
| `LockStyle.kt` | Modified | Its DataStore stops being private, to be shared |
| `BlasterApplication.kt` | Modified | Holds `LibraryFolders` |
| `FoldersScreen.kt` | Modified | Real folders, picker, empty list, animation, dialog and notices |
| `Library.kt`, `MockMusic.kt` | Modified | The made-up `Folder` and `folders` removed |
| `Theme.kt` | Modified | Colours of the dialog and the notice, if Material's defaults clash with the mockup's |
| `app/src/main/res/values/strings.xml` | Modified | The spec's strings; `mock_folder_*` and `mock_location_*` removed |
| `app/src/test/java/com/dientuki/blaster/FolderPathTest.kt` | New | See Tests |
| `CLAUDE.md` | Modified | Source table and current state |

## Steps

1. Write `FolderPath.kt` and `FolderPathTest.kt`. **Provable with `bin/test` alone.**
2. Share the DataStore and write `LibraryFolders.kt`: add, remove and the stream of folders with their
   state; hold it in `BlasterApplication`. Add the strings of its refusals. Provable with
   `bin/build`.
3. Connect `FoldersScreen.kt`: the list, the empty list, the three states, the animation, the picker,
   the dialog and the notices. Remove the made-up folders and their strings. Provable with
   `bin/build` and `bin/lint`.
4. Check it on the **phone**: adding, remembering, refusing, card out, access cleared, renaming,
   removing.
5. Update `CLAUDE.md` and tick the criteria seen holding.

## Skills

None. The feature adds no dependency. Of the skills already vendored,
`android-permissions-security` applies to the folder permissions and `jetpack-compose-performance`
to the animation: its opacity is read while drawing, so it does not recompose the list.

## Surface Freeze

- **`READ_EXTERNAL_STORAGE`, `READ_MEDIA_AUDIO`, `MANAGE_EXTERNAL_STORAGE`**: tutorials on reading
  music ask for them. The picker's permission is enough (Article II).
- **`FLAG_GRANT_WRITE_URI_PERMISSION`**: the picker's answer offers writing too, and most examples
  take both. Only reading is kept.
- **`androidx.documentfile`**: slow, and nothing here needs it.
- **`kotlinx-serialization`, Room**: a set of strings needs neither.
- **`<queries>` in the manifest, a receiver for card events**: not needed.
- **Counting or listing files, even "just to check"**: it is 006 (NFR-2).
- **Extra strings**: a folder with its access restored gives no notice; the list already shows it.

## Data Model

None. The set of addresses is a new key in the existing DataStore file.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| `Music` taken as the parent of `Music 2` | Silent: a valid folder is refused, or an overlap is accepted and 006 lists songs twice | Paths compared piece by piece, not as text; `FolderPathTest` |
| Same path on two cards taken as one | Silent: the second card is refused | The volume is part of the comparison; `FolderPathTest` |
| Process killed while the picker is open | Silent: the folder is checked against an empty list | Checks inside the DataStore edit |
| A second DataStore opened on the same file | Crash when both are used | The existing one is shared |
| Permission for reading and writing taken | Silent: Article II broken | Only the read flag is passed; Article II's Check in Verification |
| Card out taken as access lost, or the reverse | The user adds again a folder that would come back alone | The permission is looked at first, the folder second; AC-6 and AC-7 |
| Folder renamed or deleted with Android's Files app | Shows access lost, not unavailable, and does not come back alone | It is how Android behaves: it withdraws the access (checked in Android 11's source). Both texts are true; AC-8 covers it |
| The query throws instead of answering nothing | Crash on opening Folders | A refusal or an invalid address counts as unavailable |
| Asking on the main thread | The screen stutters when a card is slow | Queries run off the main thread |
| "No folders yet" shown before the list is read | A flash of the wrong text | Nothing is drawn until the first answer |
| Android restores the app's data after a reinstall | Folders appear as access lost in a new install | True and harmless; AC-1 starts from cleared data |

## Tests

- `app/src/test/java/com/dientuki/blaster/FolderPathTest.kt` — defends against a folder wrongly
  accepted or refused, which later doubles or hides songs with no error: same folder, parent,
  child, siblings, `Music` against `Music 2`, the same path on two storages, and a whole USB drive,
  whose path is empty.

No `.opus` fixture is loaded because this feature reads no tag. `LibraryFolders` is wiring to Android
and is checked on the phone.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

`bin/logcat` runs during the pass on the phone and must show no crash. Android logs a warning of its
own each time an unavailable folder is asked for; it is expected.

| Criterion | How |
| :-- | :-- |
| AC-1 | **Phone**: `bin/adb shell pm clear com.dientuki.blaster`, then open Folders. It also resets the lock screen choice |
| AC-2, AC-4 | **Phone**: add the Syncthing-Fork folder and one on internal storage; open the picker and go back |
| AC-3 | **Phone**: swipe the app away, restart the phone, open Folders |
| AC-5 | **Phone**: with `Music/Perceptor` listed, choose `Music`, a folder inside it, and itself. `FolderPathTest` covers the rule |
| AC-6 | **Phone**: with Folders open, eject the card with `bin/adb shell sm unmount <volume>` and mount it with `sm mount <volume>` (`sm list-volumes public` names it), so the app is never left |
| AC-7 | **Phone**: Android settings, Apps, Blaster, Storage, clear access; return, then add the folder again |
| AC-12 | **Phone**: after clearing the access, tap each folder and use it |
| AC-8 | **Phone**: rename the internal folder with `bin/adb shell mv` and back; then rename it with the Files app |
| AC-9 | **Phone**: remove and cancel; remove and confirm; reopen; look at the files in the Files app |
| AC-10 | `bin/test` |
| AC-11 | The commands above, the `uses-permission` lines of the merged release manifest, and the `grep` of Article II |
