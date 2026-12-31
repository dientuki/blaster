# Interface mockup

These pages show the interface of spec `002`
(`docs/spec/features/002-navigable-interface/spec.md`), which is the only source of truth for it
(Article XIV). They are updated from that spec in the same change; where the two differ, the spec wins.
Open `index.html` in a browser; it needs no server. Artists and albums are made up, and the text is in
English. The covers are nine works of art in the public domain, listed under "Covers".

| File | Holds |
| :-- | :-- |
| `index.html` | Home |
| `playlists.html` | Playlists, a playlist and Favorites, and the covers of the playlists |
| `library.html` | Library and its tabs, an album, the information of a song, search |
| `settings.html` | Settings and its pages, Folders, History and Statistics |
| `lock-screen.html` | Blaster's lock screen |
| `now-playing.html` | Now playing, upright and in landscape, its sleep timer, its audio output, and the queue |
| `widget.html` | The widget |
| `smart-playlists.css`, `smart-playlists.js` | The phones of smart playlists in `playlists.html`, which work |
| `statistics.css`, `statistics.js` | The phones of Statistics in `settings.html`, which work |
| `queue.css`, `queue.js` | The phones of the queue in `now-playing.html`, which work |
| `selection.css`, `selection.js` | The phones of swiping and selecting in `library.html`, which work; they also use the styles of smart playlists and the queue |
| `header.css`, `header.js` | The phones of the header of an artist, a genre and a decade in `library.html`, which work |
| `mockup.css`, `mockup.js` | The two palettes, the covers and the styles; the choice of theme |

Theme, at the top of every page, shows each screen dark, light or both side by side. A screen is drawn once, in the dark
theme, and the script makes its light copy: a colour is written as a variable, `var(--primary)`, whose two values are at the start of
`mockup.css` and are those of `Theme.kt`. A new screen is a `figure` with a `<div class="frame dark">`. With `data-fixed` it is the same in both themes,
as the widget with a song.

The first editable original, private to the author, predates these changes and is no longer kept:
https://claude.ai/artifact/MGGjH1s6Nc4eXLS5NKPM2K

## Decisions it shows

- Bottom bar: Home, Library, Playlists, Settings, each drawn as a button. Now playing and the queue
  belong to none of them.
- The app opens on Home.
- Home, Library, Playlists and Settings are headed by the app's icon and their own name. So is Now playing. Blaster's lock screen
  keeps the app's name.
- Home has five rows that scroll sideways: Recently played (songs as tiles in two rows, up to 10, absent with
  nothing heard), For you (eight mix cards, each with a cover made of up to 4,
  its name and options, with stand-in pictures; tapping one opens its songs, headed like Favorites but with nothing to share), Recently added (up to 7 albums), Random (up to 5)
  and Playlists (up to 10, the most used first, only with 3 or more; spec `042`). The mockup has fewer.
  Pulling down shows the refresh animation, looks for new songs and changes For you and Random; a thin bar under the title shows the
  progress of a scan.
- Mini player (previous, play or pause, next) above the bottom bar, on every screen except Now
  playing. It is absent with nothing playing, and after a minute in pause, which is not drawn.
- With nothing playing, Now playing is a still skeleton of itself with its
  buttons dimmed, and the widget shows the app's icon (a stand-in here) with its buttons dimmed. The
  playback notices are not drawn, but for that of a play with the volume at zero (spec `040`): the bars are down and there is no comet, as in any pause.
- With something connected, the widget shows the icon of the output in use (spec `045`): at the end of the title's line at 4x1, and in the top right corner, on a dark disc, in the larger ones.
- The widget is one, named Player, drawn at the sizes, in columns x rows, that change its layout: one row (cover, ambilight, title,
  artist and buttons), 2x2 (cover, with the line and buttons over it) and three or more columns (cover over a blurred copy). A long title scrolls. With
  a song it is always dark. With nothing playing it has the app's icon in the cover's place and dimmed buttons, and follows the theme.
- Library tabs: Artists, Albums, Genres, Decades, Tracks. All are drawn by one grid or list with the same
  margins; Artists, Albums and Genres are headed by initial letter, and the letter stays at the top.
- Decades (spec `047`) go from the newest to the oldest, with no headings and "No year" last. One opens like a genre, on its albums by year.
- The title bar and tabs slide away as the list scrolls down and come back on scrolling up. Pulling
  down at the top shows the refresh animation and starts a scan; a thin bar under the tabs shows its
  progress.
- The visualizer is in Now playing and on Blaster's lock screen, and lower and faint behind the row of the song
  that plays in Tracks, an album, a playlist and Favorites, and behind its album and artists shown as a list.
- Favorites is the first entry in Playlists, with a heart over its cover, and opens a screen headed like an album.
  The heart in a sheet is filled and in the accent colour when marked (the sheet opened from an album
  shows it so). Its empty state and the sheet of a greyed song are not drawn.
- Under Favorites, the user's playlists by name, with a button in the title bar to create one; with none, it says so.
- A smart playlist (spec `042`) is among the others, with a brain beside its count where one made by hand has a hand. "+" opens a sheet with both kinds and four examples; the
  options of an artist or a genre start one too. Its phones, under "Smart playlists", work, and are drawn by a script. The name already taken and the notices are not drawn there.
- The cover of a playlist is made of its first covers, up to 4 and none repeated (spec `036`): "Playlist covers" draws each case, with
  four of the covers. With no cover at all, Favorites keeps the heart on a plain square; the drawn cover of the others is not drawn.
- A playlist is headed like an album, with a delete button, and each song has a handle to drag it. A song's sheet there
  adds "Remove from playlist"; a greyed song's has that entry alone.
- A playlist and Favorites have a share button in the title bar, for a `.m3u8` file (spec `038`); so do their options in Playlists,
  beside Play, Shuffle, Play next, Add to queue and, but for Favorites, Delete. The
  button beside "+" imports one: a dialog asks if its name is taken, or if the file comes from another app.
- Add to playlist replaces the options sheet with one of the playlists to tick, "New playlist" first and Add in sight.
  Creating, renaming and deleting a playlist ask in a dialog; the one to rename starts with its name. The notices and the empty playlist are not drawn.
- Music that cannot be played is greyed, cover included. Library with no folders invites the user to add
  one. The other empty states, the "#" heading and the names given
  to missing data are not drawn.
- Long Library lists have a fast-scroll handle at the right, shown while scrolling; dragging it
  shows a bubble with the letter, or with the year or month in an order by date.
- A song's options button opens a bottom sheet, with favorite and information as icons beside the
  song: Play, Play song radio, Play next, Add to queue, Add to playlist, Go to artist, Go to album (not from that
  album). The radio entries, here and in the sheets of an album, an artist and a genre,
  start a radio (spec `009`); in the mockup they only close the sheet.
- Albums, artists and genres have an options button in their grid or list, which opens the same sheet. Holding one selects it, but in Home, where it opens the sheet. A genre's is an artist's with Play genre radio. An artist's has Play, Shuffle, Play artist radio, Play next, Add to queue and Add to
  playlist, with no favorite or information.
- An album's sheet: Play and Shuffle (not from its detail), Play album radio, Play next, Add to queue, Add to playlist. Its Information sums up
  songs, discs, duration, format, bitrate and size.
- Information is headed like an album, with no Play or shuffle, and keeps that header in place, shows
  the format, bitrate, and track and disc numbers; the other tags, none repeating the header's, are folded under Info for geeks.
- A song's title takes up to two lines in every list of songs; the mini player and the titles of albums,
  artists and genres keep to one.
- Grid or list is remembered for Library, a genre, an artist's albums and History, each on its own. All
  but History start as a grid.
- A genre opens with its own Albums and Tracks tabs; an artist opens their albums.
- An artist, a genre and a decade are headed by their cover, how many songs and albums they have, Play, shuffle and options (spec `048`). As the list goes down the header shrinks to
  one row that stays; three more covers come out from under the first. In landscape it is in the title bar.
- With no cover, an album shows a disc and a song a note.
- Album detail: Play and shuffle in a header that stays in place, and a heading per disc when there
  are several, which stays below it.
- Now playing: a position bar that can be tapped or dragged, shuffle, dimmed only during a radio, and the choice of what happens when the queue
  ends (spec `034`).
- The queue says under its title the songs left, their length and the time they end, or ∞ when the music goes on by itself (spec `044`). A song swiped to the left leaves it, with Undo in the
  notice. Its options are a bottom sheet headed by what the queue was made from: Save as playlist and Clear queue. Its phones work, and are drawn by a script; the
  choice above them changes what is playing.
- Swiping a song to the right adds it to Favorites, and to the left takes it out of a playlist or of Favorites, with Undo in the notice (spec `046`). Holding a song, an album, an artist or a genre selects it: the title bar
  counts what is selected, and its options are the usual sheet, headed by a cover made of theirs, how many and how long. Its phones work, and are drawn by a script; there the entries of the sheet only close it. The hearts in History and Statistics, and an artist's albums, are not drawn.
- The cover of a favorite has a red heart at its bottom right, in a circle of the colour of the app's background, in both themes.
- Tracks has a shuffle button, for the whole library, where the other tabs have grid or list.
- Folders: connected, unavailable or access lost (tapping it opens
  the system's picker at that folder); an animation takes the place of a song count not
  known yet. The empty list, the notices and the dialog that confirms removing are not drawn.
- Settings: History, Folders, Lock screen (the system's card, the one at first and drawn only with the sleep timer, or Blaster's, with a notice when Android 13 or later has its notifications off) and
  Rescan library, with the scan's progress or the time of the last one, and the files that could not
  be read. That none has finished, or that it failed, is not drawn.
- Blaster's lock screen spreads the colours of the cover over the background. Its cover here is a
  painting, to show the effect with a picture.
- The sleep timer (spec `041`) is a moon in the title bar of Now playing, which becomes what is left: minutes, "This song" or the songs left. Its
  sheet has four times, End of the song and End of the queue, and Turn off while it runs. The lock screens show what is left, with nothing to tap; the system's
  card, drawn roughly, shows it after the artist.
- The audio output (spec `045`) is an icon at the left of the moon, dimmed while the phone's speaker is the only one. Its sheet lists Automatic and each output; the lock
  screen has both, and changes it without unlocking. Over Bluetooth the icon is that of the device; headphones, a loudspeaker and a car are drawn, and the Bluetooth logo is not, nor is the dialog with which Android 12 or later asks for the permission.
- Now playing in landscape: the cover at the left and everything else at its right, with the visualizer behind it,
  as tall as the cover. Blaster's lock screen is the same with its own buttons.
- The ambilight of Now playing is behind the bottom bar too.
- A comet crosses the ambilight of Now playing and of Blaster's lock screen, drawn still here, and goes all over the screen. `shooting-star.html` shows it moving, with the switches of
  Eye candy working (spec `037`), and two test covers, of four colours and of one; its other controls were there only to find the values.
- Settings: Eye candy has a switch for all of it, Battery saver, a switch for the visualizer and one for the comet with the time between comets.
- Settings: Fade on pause and play has three switches, drawn as they are at first (spec `040`).
- Settings: Mute notifications has one switch, drawn off, on, and on with no access to Do Not Disturb, with what still sounds under it (spec `050`).
- Statistics (spec `043`), under History in Settings, is one page whose top is a list or a chart, with the tabs of Library under it. Its phones work, and are drawn by a script.

## Covers

From the Open Access collection of The Metropolitan Museum of Art, which marks each of them as public domain and gives its picture under CC0. Cropped to a square
and made smaller.

| Cover of | Work | Met |
| :-- | :-- | :-- |
| Dark Lighthouse | Vincent van Gogh, *Wheat Field with Cypresses*, 1889 | [436535](https://www.metmuseum.org/art/collection/search/436535) |
| Fourteen Floors | Winslow Homer, *The Gulf Stream*, 1899 | [11122](https://www.metmuseum.org/art/collection/search/11122) |
| Into the Hills | Albert Bierstadt, *The Rocky Mountains, Lander's Peak*, 1863 | [10154](https://www.metmuseum.org/art/collection/search/10154) |
| Apogee | Georges Seurat, *Circus Sideshow*, 1887–88 | [437654](https://www.metmuseum.org/art/collection/search/437654) |
| Fog Harbor, Blue Bicycle | Vincent van Gogh, *Irises*, 1890 | [436528](https://www.metmuseum.org/art/collection/search/436528) |
| Los Cuarzos | Frederic Edwin Church, *Heart of the Andes*, 1859 | [10481](https://www.metmuseum.org/art/collection/search/10481) |
| Low Tide | Katsushika Hokusai, *Under the Wave off Kanagawa*, ca. 1830–32 | [45434](https://www.metmuseum.org/art/collection/search/45434) |
| Paper Sun | Vincent van Gogh, *Self-Portrait with a Straw Hat*, 1887 | [436532](https://www.metmuseum.org/art/collection/search/436532) |
| Night Bus | J. M. W. Turner, *Whalers*, ca. 1845 | [437854](https://www.metmuseum.org/art/collection/search/437854) |

## Open

Nothing.
