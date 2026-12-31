---
title: Navigable Interface
spec_version: 0.79.0
created_at: 2026-12-24
last_updated: 2026-12-31
status: Approved
---

# SPEC: Navigable Interface (`spec.md`)

## Context & Goal

Blaster has one screen with a title and a button. The agreed direction for the interface exists
only as a browser sketch, `docs/mockup/index.html`, which cannot show how the app feels in the
hand: reach, scrolling, the back gesture, the lock screen. Finding that out after the library,
the scan and the views are built would be expensive.

This spec puts the whole mockup on the phone, filled with made-up music. The user can move through
every screen, and playback stays real in one respect: whatever song is chosen, the clip bundled by
001 is what sounds, until 007 plays the user's own files instead. The home widget and the
lock screen are included, by the user's decision on 2026-12-24. Controls whose feature does not
exist yet are drawn and do nothing. Later specs replace the made-up music with the real library,
screen by screen.

It brings forward the interface of items 3 to 7 of the "Proposed spec order" in
`docs/discovery.md`, without their data. It also **widens the scope** of that document, on purpose
and by the user's decision on 2026-12-24, with three things it does not list: the Tracks view,
sorting, and the Settings screen. Only their place in the interface is delivered here.

## Requirements

`docs/mockup/`, which opens at `index.html`, is the visual reference for every screen: layout, colours, icons and
which controls appear. Where it and this spec differ, the spec wins.

### Functional Requirements

**Navigation**

- [x] **REQ-1 (Bottom bar)**: Every screen inside the app must show the bottom bar with Home,
      Library, Playlists and Settings, with the current section highlighted. A screen
      belongs to the section it was opened from: an album opened from Home belongs to Home, and one opened
      from a playlist to Playlists. Now playing, the queue and what is opened from them belong to no
      section, and then none is highlighted. Home took Player's place on 2026-12-25, by the user's decision;
      the albums opened outside Library belonged to it until 2026-12-26, when the user changed it for spec `029`.
- [x] **REQ-65 (Where each section was)**: The buttons of Library and Playlists must return to the screen the
      user left there, with its tab and scroll position; those of Home and Settings must open their first
      screen. The button of the current section must do nothing. What is opened from another section, or from
      Now playing, must not change the place of Library or Playlists. How long it lasts is in spec `029`.
      Added by the user on 2026-12-26.
- [ ] **REQ-58 (Home)**: Home must show, under its title (REQ-70), five rows that scroll sideways:
      - **Recently played**: up to 10 songs of History (REQ-32), newest first, each once, as small
        tiles (cover, title, artist and options button) in two rows that scroll sideways together. Tapping one plays it; its options button opens the sheet of REQ-51 and
        it offers nothing else. With nothing heard yet, the row is not there.
      - **For you**: cards of mixes, drawn like those of Random but with a cover made of several (REQ-73), the mix's name alone, in up
        to two lines, and an options button. In order: Because you played a song, Never played, a
        genre, a decade, Artist of the day, Together (songs by more than one artist), Not heard in a
        while, and On repeat. Tapping one opens it (REQ-92), and until 2026-12-31 played it; the button opens a sheet headed by the same cover, with Play, Play
        next, Add to queue and Add to playlist. A mix with fewer than 10 songs is not there. What each mix
        holds, and the record of what was heard that some of them need, are in spec `016`.
      - **Recently added**: up to 7 albums, those last added to the library, newest first.
      - **Random**: up to 5 albums picked at random, the same ones until the app is opened again or Home is refreshed (REQ-78).
      - **Playlists**: up to 10 playlists, the most used first, smart ones and Favorites among them; with fewer than 3, the row is not there. Each is
        drawn as an album is, with its cover (REQ-73), its name, its song count with the icon of REQ-18, and an options button. Tapping one opens it (REQ-57, REQ-60, REQ-83); the
        button, or holding it, opens the sheet of REQ-18 without Export or Delete. Added by the user on 2026-12-29, for spec `042`.

      Each album is drawn as in the Albums grid and does what it does there (REQ-25, REQ-53). More
      rows may come later. A row that holds nothing is not there, and with no songs in the library
      Home shows what REQ-44 says in place of the rows. The rows come in the order chosen in Settings, and
      those turned off there are not shown (REQ-20); the one above is the order at first. What the rows hold is in spec `019`, and what
      For you holds in spec `016`. Added by the user on 2026-12-25, and changed that day for specs
      `019` and `016`.
- [x] **REQ-2 (Start)**: The app must open on Home. Library opens on the first tab that is on (REQ-5), which at first is Artists. Changed by
      the user on 2026-12-25, when the app opened on Library, and on 2026-12-30 for spec `049`.
- [x] **REQ-3 (Back)**: The system back gesture and the on-screen back arrow must both go up the current
      section, to the screen from which the one in view was opened, with its tab and scroll position kept. From
      the first screen of Library, Playlists or Settings, the gesture must go to Home, and from Home leave the app.
      From Now playing, the queue and what is opened from them, both must return to the screen the user came
      from. Changed by the user on 2026-12-26, for spec `029`; back went through every screen visited.
- [ ] **REQ-62 (Title bar)**: Every title bar must have the same height and the same title type, on
      Home as on every other screen. At its left is one place of fixed size: it holds the app's icon,
      and the back arrow instead on a screen that has one, so the title starts at the same point in
      both. Added by the user on 2026-12-25.
- [x] **REQ-4 (Mini player)**: Every screen inside the app except Now playing must show, above the
      bottom bar, the current song's cover, title and artists, with previous, play/pause and next.
      Tapping it outside the buttons must open Now playing. It must not be there with no current
      song, nor once playback has been paused or stopped for one minute; the screen takes its space. It
      comes back when something plays. Hiding it changes neither the current song nor the queue:
      Now playing still shows them. Changed by the user on 2026-12-24, for spec `010`; with no current song
      it was a skeleton, and it never went away. It is also there, paused, for that minute when the app opens
      with a remembered queue (spec `018`); changed on 2026-12-25. With playback paused or stopped, swiping it to
      either side must take it away at once, as if that minute had passed; while music plays, the swipe does nothing.
      Added by the user on 2026-12-26, for spec `029`.

**Library**

- [x] **REQ-70 (Titles)**: Home and Library must be headed by the app's icon and their own name, `nav_home` and
      `nav_library`, as Playlists and Settings are. The app's name stays on Blaster's lock screen; Now playing is headed by its own
      name since 2026-12-28, by the user's decision. Added by
      the user on 2026-12-28.
- [ ] **REQ-5 (Tabs)**: Library must offer the tabs Artists, Albums, Genres, Decades (REQ-90) and Tracks, those turned on in
      Settings and in the order chosen there (REQ-20; at first the five, in that order), and with a single one on no row
      of tabs, the list taking its room (spec `049`). It must have, at the
      right of its title sort, list or grid and search. Tracks has shuffle in the place of list or grid: it plays
      the whole library shuffled (spec `034`), and is dimmed when no song can be played. Sort works as
      REQ-64 says, and search as REQ-67. Each tab is as wide as its name needs, and they share the room left over; where they do not fit, as with a large text, they scroll sideways
      and the chosen one is in sight. Changed by the user on 2026-12-26, on 2026-12-28 for spec `034`, and on 2026-12-30 for spec `047`.
- [x] **REQ-6 (Artists and Genres)**: Both must be grouped by initial letter, each entry with a
      cover from one of its songs and its album and song counts. Tapping an artist must open their
      albums, never loose tracks; tapping a genre, the screen of REQ-27. An artist's cover must be
      that of their newest album, taking an album of their own before one where they only appear,
      such as a compilation. Changed by the user on 2026-12-24.
- [x] **REQ-7 (Albums)**: Albums must show cover, title and album artist. Tapping one must open
      its detail.
- [x] **REQ-8 (Tracks)**: Tracks must always be a list, with cover, title, artists and duration.
- [x] **REQ-9 (Grid or list)**: The toggle must switch Artists, Albums, Genres, Decades and the albums of an
      artist, genre or decade between grid and list. In list, each entry is a row with the same cover and
      text as in grid. Tracks must not show the toggle.
- [ ] **REQ-49 (Grid or list is remembered)**: The albums of an artist, like Library, a genre and a decade, must
      be a grid at first, and History a list. Each of these five must keep the choice the user last
      made there, for every artist, genre or decade alike and after the app is closed. Library's tabs share
      one choice. Added by the user on 2026-12-24.
- [ ] **REQ-64 (Sort)**: In Artists, Genres and Decades, and in the albums of an artist, the sort button must open no
      menu: each tap reverses the list at once, by name in the first two and by year in the others. Its icon must
      say the order in place, and only its arrow changes: beside A over Z, down for A to Z and up for Z to A;
      by year, beside a calendar, down for newest first and up for oldest first. In Albums and Tracks the icon is always the
      same, an arrow beside lines, and opens a small menu under it, like that of REQ-30: Name, Year and Date
      added for albums, Name and Date added for songs. The chosen one is highlighted, with an arrow: down for A
      to Z and newest first, up for the reverse. Choosing it again reverses it; choosing another starts from A or
      from the newest. Every list starts by name, from A, except Decades and the albums of an artist or of a decade: by year, newest first.
      What the orders are and how they are kept is in spec `021`. Added by the user on 2026-12-26.
- [x] **REQ-67 (Search)**: The search button of Library, of a genre and of a decade must put, in place of the title and the
      buttons beside it, the back arrow, a text field with the keyboard up, and a close button. The tabs stay. The empty
      field must say what it searches: artists, albums, genres, decades or songs, by the tab. From the second letter, the view must
      show only what matches: the same grid or list, order, headings, marks and options, without the entries that do not
      match nor their headings. Changing tab must keep the text and search the new tab with it. With no match, the view must
      say so, with the text typed; for now that is only text. The close button must close the search at once, and leave
      the view as it was before; the back arrow and the back gesture must first hide the keyboard if it is up, and
      otherwise do the same. The keyboard may cover the mini player and the bottom bar, but in portrait never the end of the results; in
      landscape they are seen once the keyboard is lowered (changed by the user on 2026-12-26).
      Leaving by a button of the bottom bar closes the search. What is found is in spec `022`. Added by the user on
      2026-12-26.
- [ ] **REQ-10 (Albums of an artist or genre)**: This screen must be headed by the artist's or
      genre's name. A genre's albums show their album artist and year; an artist's show the year and,
      beside it, the album's song count, with no artist, in grid and in list (changed by the user on 2026-12-25). An artist's albums include
      any album with a song of theirs, compilations too. At the right of an artist's title are sort (REQ-64) and
      grid or list. Under the title an artist has the header of REQ-89, since 2026-12-30.
- [ ] **REQ-11 (Album detail)**: It must show cover, title, album artist, year, genres, a Play
      button and the numbered songs with artists and duration, the current song highlighted. The header, with its buttons, stays in place
      while the songs scroll under it, and with several discs each disc heading stays right below it. Its title bar names the album's artists, next to the back arrow, as well
      as the header (added by the user on 2026-12-26). Where the word Play does not fit beside the other
      buttons, as in Spanish with a large text, it is a round button with only its icon, as in REQ-89; the same in a playlist
      (BUG-3).

- [x] **REQ-25 (One grid)**: Artists, Albums, Genres, Tracks and the albums of an artist or genre
      must be drawn by the same component, with the same margins and spacing; the only difference
      is that Artists, Albums and Genres have letter headings (Albums by title), and Decades none. Albums has instead a heading per
      year when sorted by year, with "No year" at the end, and none by date added (changed by the user on
      2026-12-26, for spec `021`). A heading must stay at the top while
      its entries scroll under it. Added by the user on 2026-12-24.
- [x] **REQ-26 (Collapsing header)**: In Library, the title bar and the tabs must slide away little
      by little as the list scrolls down, and come back as soon as it scrolls up. Added by the user
      on 2026-12-24. Under the header of REQ-89 they stay, except the tabs in landscape. With a single tab of Library on,
      the title bar slides away alone (spec `049`).

- [ ] **REQ-27 (A genre)**: The screen of a genre must be Library headed by the genre's name, with
      a back arrow and the tabs Artists, Albums and Tracks, that behave as Library's do and hold only
      that genre's artists, albums and songs. Changed by the user on 2026-12-26. Between the title bar and the tabs
      it has the header of REQ-89, since 2026-12-30.
- [x] **REQ-90 (Decades)**: The tab Decades must have an entry for each decade of the albums in the library, drawn as a genre's: a cover, its name, its album and song counts and an options button, in grid or list. They go from the newest to the oldest, with no headings,
      and "No year", with the albums that have none, is last in both orders. A decade is named by two digits, as "90s", and an old one by four, as "1920s" (spec `047`, REQ-5).
      Tapping one must open a screen as that of a genre (REQ-27), headed by its name, with the tabs Artists, Albums and Tracks holding only what is of that decade; it opens on Albums, which is by year, with a heading per year, and "No year" has none.
      What it does is in spec `047`. Added by the user on 2026-12-30.
- [x] **REQ-91 (Decade options)**: The options button of a decade must open the sheet of REQ-71, headed by its cover, name and counts, with the same entries in the same order: Play, Shuffle, Play decade radio, Play next, Add to queue, Add to playlist and New smart playlist, which "No year" does not have.
      They take the decade's available songs, album by album in the order of its Albums tab; a decade with no available song opens no sheet. Holding a decade selects it (REQ-88). The screen of a decade has the same button in its header (REQ-89). Added by the user on 2026-12-30, for spec `047`.
- [ ] **REQ-89 (Header of an artist, a genre and a decade)**: The screen of an artist (REQ-10), of a genre (REQ-27) and of a decade (REQ-90) must have a header in two sizes under the title bar, which does not change. In the last two the tabs go under it; that of an artist has none, and its albums go there. The headings of a list stay under all of it, as REQ-25 says, such as the years of a decade.
      - **Large**, with the list at its top: as in the album detail, at the left the cover it has in Library; at its right, one under another, its song count, its album count and, muted, the years of an artist's or a genre's albums, as "1997 - 2019", or the three main genres of a decade;
        and under them Play, Shuffle and the options button, which opens the sheet of REQ-55, REQ-71 or REQ-91. The name is only in the title bar.
      - **Small**, once the list has scrolled: one row with the same cover, small, and the same three buttons. From under the cover three more come out to the right, each partly covered by the one before. At the left of Play are, muted and one under the other, the number of albums with a disc
        after it and the number of songs with a note after it. The title bar, this row and the tabs stay, and only the list moves.
      - **From one to the other** the cover shrinks and grows with the finger, and the text beside it fades.
      - **Play** has its word in both sizes in English. In Spanish, and wherever the word does not fit, it is a round button with only its icon in the small one.
      - With nothing to play the three buttons are dimmed (REQ-43). During a search (REQ-67) the header is not there; during a selection (REQ-88) it is dimmed, as the tabs.

      - **In landscape** it is always the small one, and it goes in the title bar, between the name and the buttons at the right. Only that bar stays: the tabs slide away as in REQ-26. A name that does not fit is cut with an ellipsis.

      How it behaves is in spec `048`. Added by the user on 2026-12-30.

- [x] **REQ-28 (Several discs)**: In an album with more than one disc, the detail must head each
      disc's songs, numbered from 1, with a heading that stays at the top while they scroll under
      it. An album with one disc has no heading. Added by the user on 2026-12-24.

- [x] **REQ-31 (Pull to refresh)**: Pulling down at the top of a Library or genre list must show the
      refresh animation and start a scan, as "Rescan library" does. The animation goes away by
      itself and REQ-38 shows the progress. Added by the user on 2026-12-24; the scan, for spec
      `006`.
- [x] **REQ-78 (Refreshing Home)**: Pulling down at the top of Home, wherever the finger is, must show the same refresh animation as in
      Library (REQ-31), which goes away by itself. It must work too with no row in sight and with no songs. While any scan reads
      files, Home must show the thin progress bar of REQ-38 under its title, in sight also while the rows scroll. What is refreshed is in
      spec `039`. Added by the user on 2026-12-29.
- [ ] **REQ-32 (History)**: History must show the last songs heard, newest first, in list or grid,
      starting empty, which the screen must say; tapping one plays it. It is kept between runs, as spec
      `019` says; changed by the user on 2026-12-25, it was forgotten when the app's process ended. Added by
      the user on 2026-12-24; it started from made-up songs until spec `007`. A song enters once it has been
      heard and is left, as spec `019`, REQ-1 says; changed by the user on 2026-12-26. The favorites have the
      heart of the other lists of songs (REQ-74), in list and in grid: 2026-12-30, for spec `046`.

- [x] **REQ-33 (Which lock screen)**: Settings must let the user choose between Blaster's lock
      screen and the system's media card, the one at first, which then shows the cover. The choice
      is kept between runs. REQ-22 and REQ-23 apply to Blaster's. Added by the user on 2026-12-24; until 2026-12-27
      Blaster's was the one at first. On Android 13 or later, with Blaster's chosen and notifications off, the page must say
      under the two choices that it cannot show, with a button to Android's settings (spec `031`).
- [ ] **REQ-34 (Ambilight)**: Now playing and Blaster's lock screen must have, instead of a plain
      background, a halo around the cover, each side with the colours of that edge of the cover, and the
      same colours spread down to the bottom of the screen, dimmed so the text stays readable. Now
      playing and the lock screen follow the system theme. On the lock screen the edges of the cover fade
      into the background over 8% of each side. It covers the whole screen, behind the system's bars and, on Now
      playing, behind the bottom bar, which has no background of its own there, nor a line above it. Changed by the user on 2026-12-26,
      2026-12-27 and 2026-12-28.
- [ ] **REQ-63 (Visualizer)**: Above the position bar of Now playing and of Blaster's lock screen, a row
      of bars must follow the sound that plays, growing from the bar, each with a cap that stays at its
      highest point for a moment before falling. The same bars, lower and faint, must be behind the row of:
      - the song that plays, in Tracks, an album, a playlist and Favorites;
      - its album, in any list of albums, and each of its artists, in any list of artists, while shown as
        a list and not as a grid.

      A genre's tabs do the same as Library's. The genres, the decades, the queue, History and Home have none. In the
      light theme the bars of a row are fainter still and their caps grey, so the text reads. Paused, they
      fall to nothing, and with no current song there are none. They do not change the colour of the
      title: it is yellow in an album (REQ-11), and elsewhere the same as in the other rows. How they
      follow the sound is in spec `028`.
      Added by the user on 2026-12-26, and widened from the album to the other lists that day.

- [ ] **REQ-69 (Battery saver)**: While Android's battery saver is on, and unless the user chose otherwise in Eye candy (REQ-76), there must be no
      comet (REQ-75) and no visualizer anywhere (REQ-63), its place on Now playing and on Blaster's lock screen left empty; covers, halo and background must change
      at once (REQ-68); the covers and counts of the small header must appear and leave at once (REQ-89); and a title of the widget that does not fit must stay still, cut at its end with an ellipsis (REQ-24). Everything
      else stays the same. How it behaves is in specs `032` and `037`. Added by the user on 2026-12-27, and changed on
      2026-12-28.
- [ ] **REQ-75 (Comet)**: While music plays, a comet must cross the ambilight (REQ-34) of Now playing and of Blaster's lock screen from time to
      time, going through its colours, from one to the next: a bright tip and a tail that thins out, in the colours it passes over. It must be under everything
      else: the text, the buttons, the visualizer, the bottom bar and the cover, which hides its tail and lets the glow of its tip be
      seen: 40% in the dark theme and 80% in the light one. In portrait and in landscape (REQ-72) it goes all over the screen,
      from top to bottom, also behind the whole cover. Its way, when it enters and what makes it
      leave are in spec `037`. `docs/mockup/shooting-star.html` shows it moving. Added by the user on 2026-12-28, and changed on 2026-12-29:
      in portrait it climbed only behind the lowest quarter of the cover, and the glow was 30% and 75%.
- [ ] **REQ-68 (Cover fade)**: When the current song changes to one with another cover, the cover of Now playing,
      of Blaster's lock screen and of the mini player must fade from one to the other, and so must the halo and the
      colours of REQ-34. How long it takes, and when it does not happen, is in spec `025`. Added by the user on 2026-12-26.
- [ ] **REQ-43 (Unavailable music)**: A song that cannot be played because its file is missing or its
      folder is not connected must be greyed, cover included, in every list, and do nothing when tapped.
      The songs of a folder the user removed stay greyed in Favorites and in playlists. An album, artist
      or genre whose songs are all so must be greyed too, but still open; in such an album, Play and
      shuffle must be dimmed and do nothing. The counts include these songs. Elsewhere, the music of a
      folder the user removed is not shown at all. Added by the user on 2026-12-24, for spec `007`.
- [ ] **REQ-44 (Library with no songs)**: With no folders, every Library tab must say so and offer Add
      folder, which does what REQ-36 says. With folders and no song yet, it must say that songs are
      being looked for while a scan runs, and otherwise that the folders hold none. Added
      on 2026-12-24, for spec `007`.
- [x] **REQ-45 (Missing data)**: A song with no title must show its file name without the extension; with no
      artist, "Unknown artist", which is an entry in Artists; with no album, it belongs to an "Unknown
      album" of its artist. A compilation with no album artist shows "Various artists". A year, genre or
      duration that is missing is left out, with its separator. Added by the user on 2026-12-24, for
      spec `007`.
- [x] **REQ-46 (Letter headings)**: Names that do not start with a letter must share one heading, "#",
      before the letters; from Z to A, after them. Added on 2026-12-24, for spec `007`.
- [ ] **REQ-47 (Covers)**: Covers must be those inside the music files, cropped to a square. Where there
      is none, or while it loads, a drawn cover, the same for all, must take its place without moving
      anything; the system's media card shows no picture then. Added on 2026-12-24, for spec `007`.
      Since 2026-12-30 (spec `048`) there are two drawn covers, on the same square and in the same colours: a disc, the one of REQ-89, for an album and for what is made of albums, as an artist, a genre, a decade or
      a selection of them; and the note, as until then, for a song and for everything else.
- [ ] **REQ-48 (Long song titles)**: In every list of songs, a title that does not fit on one line must
      go on to a second one, and only then be cut with an ellipsis. The mini player and the names of
      albums, artists and genres keep to one line. Added by the user on 2026-12-24.

- [ ] **REQ-50 (Fast scroll)**: While a list of REQ-25 that is longer than the screen is scrolled, a
      handle must show at its right edge, and go away by itself shortly after. Dragging it must move
      through the whole list, with a bubble beside it that says where the list is: the letter of the
      entry at the top, "#" as in REQ-46, while the order is by name. In an order by
      date, the bubble must say the year of release, or "No year", or the month and year an album or a song was
      added, whichever that order is. Added by the user on 2026-12-24.

- [ ] **REQ-51 (Song options)**: A song's options button, in Tracks, a genre's tracks and an album, must
      open the system's bottom sheet, headed by the song's cover, title and artists and, at their right,
      two icon-only buttons: favorite and information. Under it: Play, Play song radio, Play next, Add
      to queue, Add to playlist, Go to artist and Go to album, in that order. Play does what tapping the
      song does (REQ-12). Play next puts the song right after the current one in the queue, and Add to
      queue after the last one, also when shuffle is on; neither stops what sounds nor leaves the
      screen. With no current song, both play the song. Go to artist is there only when the song has an
      artist; Go to album only when it has an album and the sheet was not opened from that album's
      screen. For a song by several artists, Go to artist must first list them in the sheet to choose
      one. Play song radio starts the radio of the song (spec `009`; when there is
      nothing similar, the sheet closes, a notice shows and the screen stays). Add to playlist opens the
      sheet of REQ-61; in a playlist, "Remove from playlist" follows these entries (REQ-60); favorite is
      that of REQ-56; information opens the screen of REQ-52. Swiping the sheet down, tapping outside it
      or going back closes it. A song that cannot be played (REQ-43) opens no sheet, except in Favorites
      (REQ-57) and in a playlist (REQ-60). Added by the user on 2026-12-24.

- [x] **REQ-52 (Song information)**: Information must open a screen like the album detail, with a back
      arrow and, as its header, the song's cover, title, artists, album, year and genres, with no Play
      and no shuffle. The header stays in place while the rest scrolls. The first row below it must give
      the file's format and average bitrate in two columns (the audio only, without the tags and the
      picture; no bitrate when the length is unknown). In place of the songs it must list the file's other tags, each under its name as
      written in the file, a repeated tag showing all its values. What the header already shows is not
      listed again: the picture, the title, the artists, the album, the year and the genres, nor the
      album artist when it is one of the artists shown. `TRACKNUMBER` and `TRACKTOTAL` share a row in two columns, and so do
      `DISCNUMBER` and `DISCTOTAL`; one without the other keeps its column. Only the format, the bitrate and those
      numbers are in sight: every other tag, the album artist included, stays folded under Info for geeks, which shows them and goes
      away when tapped. It scrolls, and belongs to
      Library. Added by
      the user on 2026-12-24. The format is the song's own. An MP3's tags appear under the names Opus
      uses, so the track number and its total share a row as `TRACKNUMBER` and `TRACKTOTAL`; a tag that
      carries a name of its own, such as `PERCEPTOR_SOURCE`, keeps it, and one with no equivalent
      appears under its ID3 code (added on 2026-12-24, for spec `012`). An M4A's
      tags appear under the names Opus uses too, so the track number and its total share a row as
      `TRACKNUMBER` and `TRACKTOTAL`; a tag that carries a name of its own, such as `PERCEPTOR_SOURCE`,
      keeps it, one with no equivalent appears under its MP4 code, and one that is not text is not listed
      (added on 2026-12-24, for spec `014`).

- [ ] **REQ-53 (Album options)**: A bottom sheet like that of REQ-51 must open for an album, from an
      options button beside Play and shuffle in its detail and, in any grid or list of albums, from an
      options button on each album or, in Home, by holding it; elsewhere, holding it selects it (REQ-88). Its header has the cover, title, album artist and
      the same two icons; under it: Play and Shuffle (not in the detail, which has its own buttons), Play album
      radio, Play next, Add to queue and Add to playlist. It has no Go to artist. Play next and Add to
      queue take all the album's available songs in order, after the current song or last. Play album
      radio starts the radio of the album, as Play song radio does for a song (spec `009`); Add to
      playlist opens the sheet of REQ-61 with the album's available songs; favorite is that of REQ-56;
      an album with no available song opens no sheet. Added by the user on 2026-12-24; Shuffle on
      2026-12-27, for spec `032`. Until 2026-12-30 holding an album opened the sheet everywhere (changed for spec `046`).

- [x] **REQ-54 (Album information)**: Its information button must open a screen headed by the album's
      cover, title, album artist, year and genres, fixed as in REQ-52, over two columns: format and
      average bitrate of the audio, number of songs and of discs, total duration and size of the
      files. A figure that cannot be worked out for every song is left empty. Added by the user on
      2026-12-24. An album whose songs have different formats lists each once, as `MP3, Opus` (added on
      2026-12-24, for spec `012`).

- [ ] **REQ-55 (Artist options)**: In the grid or list of artists, each artist must have the same
      options button, which opens the same sheet, with no favorite and no information: Play,
      Shuffle, Play artist radio, Play next, Add to queue and Add to playlist. They take the artist's
      available songs, album by album in the order of the artist's screen. Play artist radio starts the
      radio of the artist, as Play song radio does for a song (spec `009`); Add to playlist opens the
      sheet of REQ-61 with those songs; an artist with no available song opens no sheet. Added by the
      user on 2026-12-24. The last entry is New smart playlist, which opens REQ-82 with a first rule, that artist: 2026-12-29, for spec `042`.
      Holding an artist, which opened the sheet, selects it since 2026-12-30 (REQ-88). The artist's screen has the same button in its header (REQ-89), also since that day.

- [ ] **REQ-71 (Genre options)**: In the grid or list of genres, each genre must have the same options button, which
      opens the same sheet, headed by its cover, name and counts, with no favorite and no information: Play, Shuffle, Play
      genre radio, Play next, Add to queue and Add to playlist. It has no Go to artist or Go to album. They take the genre's
      available songs in the order chosen in the Tracks tab of a genre. Play genre radio starts the radio of the genre (spec
      `033`); Add to playlist opens the sheet of REQ-61 with those songs; a genre with no available song opens no sheet.
      The screen of a genre (REQ-27) has the same button in its header (REQ-89) since 2026-12-30; until then it had none. Added by the user on 2026-12-28. The last entry is New smart playlist, as for an
      artist, with that genre: 2026-12-29, for spec `042`. Holding a genre, which opened the sheet, selects it since 2026-12-30 (REQ-88).

- [x] **REQ-56 (Favorite)**: The favorite button of a sheet is an outlined heart, and when marked a
      filled one, always red. In a song's sheet it is marked when the song is in Favorites, and
      in an album's when all its songs are. Tapping it adds or takes out, as spec `015` says, and leaves
      the sheet open. A change that cannot be saved closes the sheet and shows a notice, and the heart
      goes on showing what is saved. An artist's sheet has none (REQ-55), but that of a selection has it (REQ-88). Added by the user on
      2026-12-24, for spec `015`. An album whose songs are all in Favorites must show it on its cover, in a grid, in a list and on its
      own screen: a red heart in a circle of the colour of the app's background, in both themes, at the bottom right. Decided by the
      user on 2026-12-30: until then it was at the top right.
- [x] **REQ-74 (Hearts in one column)**: In every list of songs that marks the favorites with a heart, the hearts must be one under another, in
      the same column, whatever the length of the duration beside them, up to 99:59. A song with no known duration, as a greyed one may be, must leave the place of
      the duration empty, and its heart must not move into it. Added by the user on 2026-12-28.
- [x] **REQ-87 (Swiping a song)**: In the lists of songs that spec `046` names, the row must follow the finger to a side, and what will happen must show behind it.
      - **To the right**, a heart and "Add to favorites" on a faint accent colour, which becomes solid once past a third of the row, where letting go adds the song. The row always goes back to its place, now with its heart. The row of a favorite, or of a greyed song, does not move.
      - **To the left**, in a playlist and in Favorites, "Remove" with a bin, as in the queue (REQ-15). Past a third of the row it leaves and those below close the gap; before, it goes back. Elsewhere the row does not move to that side.

      A notice then says what was done, with "Undo". Chosen by the user on 2026-12-30, for spec `046`.
- [x] **REQ-88 (Selecting)**: In the lists and grids that spec `046` names, holding an entry must select it, and from then on tapping one selects it or takes it out.
      - **An entry selected** has a tick in a red circle over its darkened cover, and its row a faint accent colour; in a grid, the cover has a red edge, and those not selected an empty circle in a corner. The options buttons and the handles go away meanwhile. The hearts and durations stay.
      - **The title bar** becomes that of the selection, or the search bar if there is one: an X that cancels it, how many are selected, as "3 songs" or "4 albums", and at the right a button that selects all, or none, and the options button. The tabs stay, dimmed. The mini
        player and the bottom bar do not change.
      - **The options button** opens the bottom sheet of REQ-51, headed by a cover made of those of the selection (REQ-73), how many are selected and, under it, how long they last, as "11 min"; for albums, artists, genres and decades, "37 songs · 2 h 30 min". At their right it has the heart
        (REQ-56), and no information. Under it: Play, Shuffle, Play next, Add to queue and Add to playlist and, in a playlist made by hand, "Remove from playlist".

      The back gesture and the X end the selection, and so does each of those entries once done; Add to playlist, when the songs are added. The heart leaves the sheet open and shows a notice with "Undo". Chosen by the user on 2026-12-30, for spec `046`.

**Playback**

- [ ] **REQ-29 (Shuffle)**: The album detail must offer a shuffle button next to Play, and Now playing
      one left of previous. Shuffle plays the queue in a random order that starts at the current song,
      and the queue shows that order. In Now playing it is enabled for any queue of two songs or more, except during
      a radio (spec `009`), which is already mixed. Added by the user on 2026-12-24; until 2026-12-28 it was only for
      an album or a playlist (changed for spec `034`).
- [ ] **REQ-30 (When the queue ends)**: Now playing must offer, right of next, a menu with Stop,
      Continue with the album, Similar songs, Random album and Repeat the queue. The button shows
      the chosen one, Stop at first, and all can always be chosen. Every choice acts
      when the last song ends, as spec `034` says; Similar songs then goes on with the radio of that song (spec `009`,
      REQ-6), and it is shown as chosen during any radio, however it was started. The other choices stop a radio from
      adding songs. Playing anything else shows Stop
      again. Added by the user on 2026-12-24, and changed on 2026-12-28 for spec `034`; until then only Similar songs acted. Until 2026-12-30
      Similar songs replaced the queue at once.
- [x] **REQ-12 (Choosing a song)**: Tapping a song in an album or in Tracks, or Play on an album,
      must make it the current song and start it from the beginning. The list
      it was chosen from becomes the queue; Play starts at the first song.
- [x] **REQ-66 (Playing stays in place)**: Nothing that starts music may leave the screen the user is in: Play,
      shuffle, a song tapped in any list, a mix or a radio, from a button or from a sheet, which closes. The
      mini player (REQ-4) shows what sounds, and tapping it is the only way to open Now playing. Added by the user on
      2026-12-26, for spec `029`; until then all of them opened Now playing.
- [ ] **REQ-13 (Now playing)**: Under a title bar with the app's icon and its own name, `queue_now_playing`, and, at its
      right, the audio output (REQ-86), the sleep timer (REQ-81) and the access to the queue, it must show the current song's cover, almost as wide as the screen; its title
      and every artist, with the favorite button (REQ-56) and the options button (the sheet of REQ-51)
      at their right; on one row the album and, at the right, its genres; the visualizer (REQ-63), the
      real position and length of what sounds, and previous, play/pause and next. The album takes the
      room it needs, cut with an ellipsis when too long, and only the genres that fit whole are shown,
      at least one. Changed by the user on 2026-12-26.
- [ ] **REQ-81 (Sleep timer)**: At the left of the queue button, Now playing must have a crescent moon that opens a bottom sheet, "Sleep timer", with
      four buttons in a row, 15, 30 and 45 minutes and 1 hour, and under them two, side by side: "End of the song" and, at its right, "End of the queue".
      Tapping one starts the timer and closes the sheet.
      - **While it runs**, the moon must become a wider button, with the moon and what is left: the minutes, or the number of songs
        left with the one that sounds, as "3 songs". It is "This song" with "End of the song", and also when the last song of the queue sounds. The title gives way to it, cut with an ellipsis. Tapping it opens the same sheet, which then says at its top what is left, shows the choice
        made as chosen, and adds "Turn off" at the bottom: a button as wide as the sheet, taller than the
        others and filled with the accent colour, so that it stands out.
      - **On the lock screen** the same moon and text must be seen, with nothing to tap: on Blaster's, before the time; on the system's media card
        (REQ-33), the text alone, after the artist.
      - With no current song (REQ-40) the moon is dimmed, as the other buttons. In landscape (REQ-72) all of it is the same.

      What it does is in spec `041`. Chosen by the user on 2026-12-29, among four sketches.
- [ ] **REQ-86 (Audio output)**: At the left of the sleep timer, Now playing must have a button with the icon of the output through which Blaster
      sounds: the phone's speaker, headphones, USB or, over Bluetooth, that of the device: headphones, a loudspeaker, a car, or the Bluetooth logo if it is not known (`045`, REQ-9). Its name is not written there; it is spoken. With only one output, the phone's speaker, the button must be in its place, dimmed and doing nothing. With more, tapping it opens a bottom sheet, "Play Blaster on", with a row for each choice, one
      under the other: Automatic first, which says under it the output that Android uses now, and then each output connected, with its icon and its name. The one chosen is marked with the accent colour. Tapping
      one makes the choice and closes the sheet, which also closes if only one output is left. If the rows do not fit, they scroll.
      - **On Blaster's lock screen** the same button must be there, before what is left of the sleep timer, and open the same sheet without unlocking the phone.
      - **On Android 12 or later**, the first time the sheet is opened from Now playing with a Bluetooth output, Android's dialog for its permission may come over it (`045`, REQ-10).
      - With no current song (REQ-40) it is dimmed, as the other buttons. In landscape (REQ-72) all of it is the same.

      What it does is in spec `045`. Chosen by the user on 2026-12-30, among four sketches.
- [ ] **REQ-42 (Seeking)**: On Now playing and on Blaster's lock screen, tapping the position bar must
      take the song to that point, and dragging along it must move the bar and the elapsed time with
      the finger and take the song there on release. A paused song stays paused. With no current song,
      or one whose length is not known, the bar does nothing. Added by the user on 2026-12-24, for
      spec `010`.
- [ ] **REQ-14 (Previous and next)**: They must move through the queue and start the song from the
      beginning. Previous on the first song restarts it; next on the last song does nothing. When
      a song ends, the next one starts; after the last one, playback stops, or goes on as REQ-30 says, and then next goes on too. Previous over a song
      that cannot be played goes on backwards, as spec `010`, REQ-5, says (added on 2026-12-27 for
      spec `026`).
- [ ] **REQ-15 (Queue)**: It must show the current song and the ones that follow it. Each of these has a handle to drag it
      to another place, which changes the order they sound in, and tapping one jumps to it (spec `034`). Changed by the user on 2026-12-28.
      - **In the title bar**, under "Queue", it must say how many songs are left, how long they last and the time they end, as "12 songs · 43 min · Ends at 22:41". "∞" takes the place of the time while the music
        goes on by itself, and with more than 24 hours left there is neither (spec `044`, REQ-8). At the right, a button opens the options of REQ-85.
      - **Swiping a song to the left**, as a notification, must take it out. The row follows the finger, and "Remove" with a bin shows behind it, on the colour of errors. Let go past a third of the row, it leaves and those below close the gap;
        before, it goes back. To the right it is REQ-87, the current song too, and the handle still only moves. The current song cannot be swiped. A notice then says it was removed, with "Undo".

      Both added by the user on 2026-12-30, for spec `044`; until spec `046`, that day, a swipe to the right did nothing. With no current song there is neither total nor button.
- [x] **REQ-85 (Queue options)**: The button of REQ-15 must open the system's bottom sheet, headed by the name of the queue, which is what it was made from (spec `044`, REQ-9), as "Pier 3 radio" or "Iron Tide", with no cover, and under it the songs and the length of
      REQ-15. It has "Save as playlist", which opens the dialog of a new playlist (REQ-61) with that title, and "Clear queue", dimmed when nothing follows, after which a notice offers "Undo". Chosen by the user on 2026-12-30.
- [ ] **REQ-16 (One state)**: The mini player, Now playing, the queue, the media notification, the
      lock screen and the widget must always show the same current song and the same play/pause
      state, whichever of them changed it.
- [ ] **REQ-17 (Initial state)**: With a remembered queue (spec `018`), the app must open with it,
      paused, and the widget must show its current song, also after the playback service has stopped. There
      must be no current song and no queue only when there is nothing to remember. Changed by the user on
      2026-12-25, for spec `018`; before that nothing was remembered (spec `010`).
- [ ] **REQ-72 (Landscape player)**: With the phone in landscape, Now playing and Blaster's lock screen must keep
      the title bar across the top and show under it the cover at the left, as tall as the room there is, and at its
      right everything else of REQ-13 and REQ-22, in the same order, all of it in sight without scrolling. Added on
      2026-12-28 to fix BUG-1. The visualizer (REQ-63) is no row of its own there: its bars are behind everything at
      the right, as tall as the cover, faint as those behind a row of a list. Changed by the user on 2026-12-28.
- [ ] **REQ-40 (Nothing playing)**: With no current song, Now playing must be a skeleton
      of itself: the same layout, with still, plain shapes of the same size and place where the
      cover, title, artists, genres, times and position go, and every button in its place, dimmed and
      doing nothing. When a song is chosen, its data must fill those shapes without anything else
      moving. The mini player is absent (REQ-4). No song is highlighted in any list, and no media
      notification or lock screen of Blaster's is shown. Added by the user on 2026-12-24, for spec
      `010`. Since Home took Player's place (REQ-1) nothing leads to it; it is kept, by the user's
      decision on 2026-12-25.
- [ ] **REQ-41 (Playback notices)**: While the app is on screen, a song that cannot be played must be
      explained in a notice, over any screen, that goes away by itself. Songs that fail one after
      another share one notice. Asking for a radio with nothing similar (spec `009`, REQ-11) shows a
      notice too, and changes neither what sounds, the queue nor the menu of REQ-30. When playback pauses because the song's folder is out of reach, the
      notice must name the folder, and come back each time play is tapped in vain. A failure with the
      app off screen shows none. Added on 2026-12-24, for spec `010`; the folder, for spec `007`.

**Other sections**

- [x] **REQ-18 (Playlists)**: Playlists must list Favorites first, with its cover (REQ-73) and its song
      count, and under it the user's playlists by name, each with its cover and song count.
      A button in the title bar creates a playlist, with the dialog of REQ-61; with none, the screen says so
      under Favorites. Tapping Favorites opens it (REQ-57), and tapping a playlist opens it (REQ-60).
      Beside the button that creates one, another imports a `.m3u8` file with Android's file picker. Each row, that of Favorites too, has the
      options button of an artist (REQ-55), and holding it opens the same sheet, headed by its cover, name and song count: Play, Shuffle, Play
      next, Add to queue, Rename, Export and Delete; Favorites has neither Rename nor Delete. The first four take its available songs in its order, and are dimmed
      with none; Export takes all, and is dimmed with no song; Delete asks as in REQ-60. Both added on 2026-12-28, for spec `038`.
      Rename opens the dialog of REQ-61 for a name, with that of the playlist in it, and Rename to confirm: 2026-12-29, for spec `008`.
      Favorites added on 2026-12-24, for spec `015`; the user's playlists on 2026-12-25, for spec `008`, in
      place of the made-up ones.
      The user's playlists include the smart ones, by name among the others. At the left of the song count, a brain marks a smart one and a hand one made by hand;
      Favorites has neither. The same icon is there in the header of the sheet of options and on the playlist's own screen. A smart one has one more option, Edit
      rules, before Rename. The button that creates one opens a bottom sheet, "New", with Playlist, which opens the dialog of REQ-61; Smart playlist, which opens
      REQ-82 empty; and, under "Start from an example", those of spec `042`, each with its name and what it asks, which open REQ-82 filled in. Chosen by the user on 2026-12-29, for spec `042`.
- [ ] **REQ-57 (Favorites screen)**: Favorites must open a screen headed like the album detail, fixed: its
      cover (REQ-73), the name, the song count, and Play and shuffle. Under it, its songs
      with cover, title, artists, duration and options button, in the order spec `015` says. With no
      song, it says how to add some. With none that can be played, Play and shuffle are dimmed and do
      nothing. The options button opens the sheet of REQ-51; taking the song out there closes it. A
      song that cannot be played is greyed and does nothing when tapped, but its options button opens
      a sheet with its header and favorite alone. A song the library does not know yet shows its file
      name and "Unknown artist". Nothing deletes, renames or reorders Favorites. It belongs to
      Playlists. Added by the user on 2026-12-24, for spec `015`. A button at the right of its title bar shares it as a
      `.m3u8` file and is dimmed with no song: 2026-12-28, for spec `038`. Swiping a song to the left takes it out (REQ-87): 2026-12-30, for spec `046`.
- [ ] **REQ-60 (A playlist)**: A playlist must open a screen like that of REQ-57, headed by its
      cover (REQ-73), its name, song count, Play and shuffle, and a delete button. Each song has,
      besides its options button, a handle: dragging it moves the song, the list scrolling near its edges, and
      the order is saved on release. A song's sheet is that of REQ-51 plus "Remove from playlist", which closes
      it; a greyed song opens it with that entry alone. With no song, the screen says so; with none that can be
      played, Play and shuffle are dimmed and do nothing. Delete asks for confirmation in a dialog that names
      the playlist and says that the music files are not touched; then the screen is left, and what sounds goes
      on. It belongs to Playlists. Added on 2026-12-25, for spec `008`. Its title bar has the share button of REQ-57:
      2026-12-28, for spec `038`. Swiping a song to the left takes it out (REQ-87): 2026-12-30, for spec `046`.
- [x] **REQ-92 (A mix)**: A mix of For you must open a screen like that of REQ-57, headed by its cover (REQ-73), its name, song count, Play and
      shuffle, with its songs in the mix's order. Tapping one plays the mix from it. Nothing there shares, deletes, renames or reorders the mix, nor takes a song
      out of it. It belongs to Home. A mix that is no longer there closes its screen. Added by the user on 2026-12-31, for spec `016`.
- [x] **REQ-73 (Cover of a playlist)**: The cover of a playlist, in Playlists and on its screen, must be a square made of up to 4 different
      covers of its songs, with no gap between them: where two meet, one fades into the other over 6% of the side of the square. With 4, each takes a quarter, whole and scaled down: first and second on
      top, third and fourth under them. With 3, each is as large as the square and only a part of it is seen, cut by three lines from
      the centre, like those of a peace symbol: one up and two down to the sides, at equal angles; the first at the left, the second at the right and the
      third at the bottom. With 2, the same with one vertical line: the left half of the first and the right half of the second. With 1, that cover.
      With none, the drawn cover of REQ-47. Favorites has the same under its heart, which is centered, red and always on top, with nothing between it and
      the covers; with no cover, the heart is on a plain square. A mix of For you (REQ-58) has the same, with no heart. Which covers are taken is in spec `036`. Added by the user on
      2026-12-28, and that day for the mixes too.
- [x] **REQ-61 (Add to playlist)**: "Add to playlist" must replace the options sheet with one that lists the
      playlists, each with a box to tick, "New playlist" first and, always in sight, an Add button, dimmed with
      nothing ticked. A playlist that holds the song, or all the songs being sent, is ticked, says "Already
      added" and cannot be changed. "New playlist" asks for a name in a dialog, and confirming it creates the
      playlist with the songs, adds them to the ticked ones too and closes the sheet. A name that is blank
      cannot be confirmed; one already taken is explained in the dialog, which keeps what was typed. A notice
      says where the songs were added, and the sheet closes. When saving fails, the sheet closes and a notice
      says so. Favorites is not listed. Added on 2026-12-25, for spec `008`. Nor are smart playlists: 2026-12-29, for spec `042`.
      The songs go first in each playlist: 2026-12-30, for spec `008`. In landscape the dialog for a name, new or renamed,
      has no title and puts the field and its buttons in one row, so that the keyboard leaves them in sight: 2026-12-30.
- [x] **REQ-82 (Rules of a smart playlist)**: Creating or editing a smart playlist must open a screen that belongs to Playlists, with the mini player and the bottom
      bar. From the top:
      - **Title bar**: a button to close it, "New smart playlist" or "Edit rules", and Save, dimmed with no name or no rule. Save opens the playlist (REQ-83).
        Closing with changes not saved, with the button or the back gesture, asks in a dialog, "Discard the changes?", with Discard and Keep editing.
      - **Name**: a field. A name already taken is explained under it, as in REQ-61.
      - **Rules**: one card for each, in the order they were added, with what it asks above and its condition under it, as "Genre" and "is any of Metal, Punk". "Is not", "is none of" and a No are in
        the colour of errors. Tapping a card opens its sheet; a button at its right takes it out. Under them, "Add a rule"; with none, a text says what rules do.
      - **Order and Limit**: two buttons side by side, each with its value, that open one sheet with both.
      - **The count**: how many songs meet the rules, always in sight above the mini player while the rest scrolls. Tapping it opens a sheet with those songs; with none, it does nothing. With no rule it says so.

      "Add a rule" opens a sheet with Genre, Artist, Year, Date added, Times heard, Last heard and Favorite, each with an icon. Choosing one replaces it with its own sheet, which has Cancel and Done:
      - **Genre and Artist**: "Is any of" or "Is none of", a field to search, and the library's names with a box to tick and their song count, the ones ticked before first. Done is dimmed with nothing ticked.
      - **Year, Date added, Times heard and Last heard**: the comparisons of spec `042` side by side; under them a number with a button to lower it and one to raise it; and usual values to tap.
        "Never" has no number. Last heard says that songs never heard are in, with "Not in the last".
      - **Favorite**: Yes or No.

      Chosen by the user on 2026-12-29, for spec `042`.
- [x] **REQ-83 (A smart playlist)**: It must open a screen like that of REQ-60, but its songs have no handle, and their sheet is that of REQ-51 alone, with no "Remove from playlist". Under the
      header, and fixed as it is, a box says its rules in words, up to two lines, with a pencil; tapping it opens REQ-82. With no song, the screen says that none meets the rules.
      Chosen by the user on 2026-12-29, for spec `042`.
- [x] **REQ-84 (Statistics)**: Statistics must be a screen opened from Settings and only from there, which belongs to Settings, with the mini player and the bottom bar. It is one page that scrolls whole:
      - **Title bar**: back, "Statistics", and at the right a button that changes the top of the page between a list and a chart. Its icon is what it changes to: a chart while in list, a list while in chart. The
        period and the tab stay as they were.
      - **Top, as a list**, the one at first: Month, Year and All time, one of them chosen; under them the month or the year in words between two arrows, to the one before and the one after, dimmed where there is
        none; and how many times songs were heard. All time has no arrows.
      - **Top, as a chart**: the year between two arrows, and an "All time" button; a column for each month of the year, as high as the times songs were heard, with its initial; and under them the period in words
        and its times. Tapping a column chooses that month, and tapping it again the whole year; the columns of what is chosen are in the accent colour and the others grey. With a month chosen its column has its number above;
        with a year, the highest. A month with nothing cannot be tapped. With All time there is a column for each year, all with their number, and tapping one opens its months.
      - **Tabs**: Artists, Albums, Genres and Tracks. They stay at the top of the screen when the page scrolls. Each has up to 50 rows, those heard most first, with their place, cover, name, artists in an album
        and a song, and how many times. Behind each row, a faint bar in the accent colour is as long as its times beside those of the first. An artist and a genre have the cover they have in Library.
        In Tracks, the favorites have the heart of REQ-74, before their times (2026-12-30, for spec `046`).

      Tapping an artist, an album or a genre opens its screen, and tapping a song plays it. A song that cannot be played is greyed, as in REQ-43. With nothing heard in the period, the place of the rows says so. If what was
      heard cannot be read, the screen says only that. Chosen by the user on 2026-12-29, for spec `043`; a row in Home and a button in History were left out.
- [ ] **REQ-77 (Importing a playlist)**: When the `.m3u8` file chosen is called as a playlist the user has, a dialog
      must name it and offer Cancel, Make a copy and Add. When the file comes from another app and its name is free, a dialog names it
      and offers Cancel and Import. Either is shown over Playlists. Added on 2026-12-28, for spec `038`.
- [ ] **REQ-19 (Folders)**: Settings must open the folders the user added, each
      with its path, where it is (internal storage or SD card), its song count and its state:
      connected, unavailable or access lost. With none, the screen must say so and invite the user to
      add one. Changed on 2026-12-24 by spec `005`, which replaces the made-up folders.
- [ ] **REQ-20 (Settings)**: Settings must be grouped as Appearance (Home and Library, Lock screen, Eye candy),
      Playback (Crossfade, Fade on pause and play, Mute notifications) and Library (Folders, History, Statistics, Rescan library, Errors, Backup, About), with
      red icons. Statistics opens REQ-84, and says under it how many times songs were heard this month, or nothing with none (spec `043`). Rescan library shows under it the progress of the scan while one runs, and otherwise
      the time of the last one, that none has finished, or that it failed. Errors lists the files that
      could not be read, in connected folders, and is dimmed when there are none. Home and Library has two tabs, Home and Library, and opens on
      Home: each offers its sections or tabs with a switch and a handle to order them, says under Playlists that it needs at least 3
      (spec `042`), and dims the switch of the only tab of Library left on. Under its row it says how many of each are on (specs
      `023` and `049`). Backup says how
      many songs Favorites has and how many playlists there are, and has two buttons: Export opens Android's share sheet with
      the copy, and is dimmed with no favorites and no playlists, smart ones included (spec `024`); Import, under it and with its own explanation, opens
      Android's file picker to bring a copy back, and a notice says how it went (spec `035`). Lock screen shows a preview of each
      choice; Crossfade holds the controls of REQ-59, Eye candy those of REQ-76, Fade on pause and play those of REQ-79, and Mute notifications those of REQ-93. About shows the version, the library's counts,
      the formats, the licence and the source. Changed by the user on 2026-12-26, and on 2026-12-28 for spec `035`: until
      then Backup was called Export and had only that button.
- [x] **REQ-59 (Crossfade)**: Settings must offer a switch "Crossfade" and, under it, a slider "Duration" over
      the seconds of spec `017`, with the chosen value beside its name, and a switch "Off for albums".
      Both are dimmed, still showing their values, and cannot be changed while Crossfade is off. What they
      do, and how they start, is in spec `017`. Added by the user on 2026-12-25.
- [ ] **REQ-76 (Eye candy)**: The Eye candy page must have, in this order: at the top, drawn as that of Crossfade, a switch "Use eye candy" for all of
      it; a switch Battery saver (REQ-69); a switch for the visualizer (REQ-63); and one for the comet (REQ-75) with, under it, a slider "Time between
      comets" from 2 to 8 seconds and the chosen value beside its name. The last three switches have a line that explains them. With Use eye
      candy off all the rest is dimmed, still showing its values, and cannot be changed; so is the slider while the comet is off. Under its row,
      Settings says how many of the two effects are on, or Off. What they do is in spec `037`. Added by the user on 2026-12-28.
- [x] **REQ-79 (Fade on pause and play)**: Its page must have three switches, in this order: "Fade out", "Fade in" and "Fade in on output change", each with a line
      that explains it. None depends on another, nor on Crossfade. Under its row, Settings says how many are on, or Off. What they do, and how they start, is in spec `040`. Added by the user on 2026-12-29.
- [x] **REQ-93 (Mute notifications)**: Its page must have one switch, "Mute while music plays", with a line that says notifications arrive but make no
      sound and do not vibrate, and under both a text that says calls and alarms still sound and notifications sound again a few seconds after a pause. With
      the switch off and no access to Do Not Disturb, the page must add that Android will ask for it; with the switch on and no access, that Blaster cannot
      mute, with "Open settings". Under its row, Settings says While music plays, Off, or No access to Do Not Disturb. What it does is in spec `050`. Added
      by the user on 2026-12-31.
- [x] **REQ-80 (Play without sound)**: When play is tapped in the app with the volume of the music at zero, a notice must say why nothing sounds; the
      controls go on showing a pause. It must be where the notices of REQ-41 are, at the bottom, also on Now playing, where it covers the controls until it goes
      away by itself: the user preferred it on 2026-12-29 to one in the place of the visualizer, to be like the others. When the music starts is in spec `040`.
      Added by the user on 2026-12-29.
- [ ] **REQ-21 (Inert controls)**: Queue rows must be drawn as in the mockup and do nothing when tapped.
- [ ] **REQ-35 (Count not known yet)**: While the song count of a connected folder is not known, a
      moving placeholder must take its place. A folder that is not connected shows its last known
      count, or none, and never the animation. Added by the user on 2026-12-24, for spec `005`.
      During a scan the count rises as songs are read (spec `006`).
- [x] **REQ-36 (Adding a folder)**: Add folder must open the system's folder picker. A folder that
      cannot be added must be explained in a notice that goes away by itself. What is accepted is
      in spec `005`. Added on 2026-12-24.
- [x] **REQ-37 (Removing a folder)**: Remove must ask for confirmation in a dialog that names the
      folder and says that its files are not touched. Added by the user on 2026-12-24, for spec
      `005`.
- [ ] **REQ-39 (Restoring access)**: Tapping a folder whose access was lost must open the system's
      folder picker at that folder. Added by the user on 2026-12-24, for spec `005`.
- [ ] **REQ-38 (Scan progress in Library)**: While a scan reads files, Library must show a thin
      progress bar under its tabs. It must not show while the scan only looks for changes. Added by
      the user on 2026-12-24, for spec `006`.

**Outside the app**

- [ ] **REQ-22 (Lock screen)**: While music plays and the phone is locked, turning the screen on
      must show Blaster's screen over the lock screen. It is laid out as Now playing (REQ-13), with the
      time, in the phone's 12 or 24 hour format, in place of the queue button, and before it the audio output (REQ-86) and what is left of the sleep timer (REQ-81), while one runs; a heart, which does
      nothing, only when the song is a favorite; and under the position, previous, play/pause and next,
      all working. It has no options button, shuffle, menu of REQ-30 or bottom bar. Changed by the user
      on 2026-12-26.
- [ ] **REQ-23 (Unlock)**: Swiping on that screen must lead to the phone's own unlock, and unlocking
      by swipe or fingerprint must leave the user where the phone normally would, not on
      Blaster's lock screen.
- [ ] **REQ-24 (Widget)**: The user must be able to add a home-screen widget, named Player, with the
      current song's cover, previous, play/pause and next, all working even when the app is closed. It
      is 4x1 when added, shows in the widget list as a drawing of that size, with no text, and can be resized, with a layout for each shape (columns x rows). The cover is
      always shown whole.
      - **One row**: the cover on the left, as high as the widget, its right edge fading into an
        ambilight made of the colours of that edge, which fills the rest. From four columns, over the
        ambilight: the song's title, its artist below it, and the three buttons, smaller than in the
        other layouts. With three columns, the three buttons and no text. With fewer and a row under 84dp high,
        the three buttons alone, with no cover; a higher one has the layout of two columns below, which is what
        a 2x1 widget gets in portrait on the phone of record. Changed on 2026-12-27 by the user.
      - **Two columns, two or more rows**: the cover as large as the widget allows, centered, and what is
        left filled with an ambilight of its edges. Over its bottom, "title - artist" on one line and the
        three buttons below it.
      - **Three or more columns, two or more rows**: the cover centered, at 95% of the widget's shorter
        side, so it does not touch the edges, over one blurred copy of itself that fills the widget, its
        four edges fading into it. Over its bottom, the same line and buttons.

      A title, or a "title - artist" line, that does not fit scrolls sideways (marquee). There is no
      shade behind the text or the buttons and no shadow on them: the user accepts that they read badly
      over some covers.

      With a current song the widget is dark whatever the system theme: its background, ambilight, text
      and buttons are those of the dark theme. With none, it follows the system theme.

      While something besides the phone's speaker is connected, the widget must show the icon of the output through which Blaster sounds, that of REQ-86, with no name; some outputs only while the music sounds (`045`, REQ-11). With nothing connected, or no current song, it is not there and
      the widget is as above. It only shows: tapping it does what tapping that place does without it. Chosen by the user on 2026-12-31, among two sketches:
      - **One row with text**: at the right end of the title's line, at its height. The title takes the width that is left, and scrolls if it does not fit.
      - **Two or more rows, or the layout of two columns**: in the top right corner, white on a dark see-through disc, so that it can be seen over any cover.
      - **One row with no text**: in the top left corner of the cover, on the same disc; with the three buttons alone, it is not shown.

      Tapping the cover must open the app. With no current song, the app's icon (Blaster's, or
      Soundwave's in the debug build) takes the cover's place, on a plain square of the theme's
      background sized as the cover, centered in the space above the buttons; no text is shown, and the
      three buttons are dimmed and do nothing. Changed on 2026-12-24, for specs `010` and `011`, and
      again by the user on 2026-12-27: one widget, its layouts, and the light theme only with no song.

### Non-Functional & Operational Requirements

- [x] **NFR-1 (Only the user's folders)**: The app must not read, list or ask for any folder or file on
      the phone beyond the folders of spec `005`. Until spec `007` is built, all music shown is the
      made-up music below, with drawn covers shipped in the APK.
- [ ] **NFR-2 (Calls)**: Blaster's lock screen must never cover an incoming or ongoing call.
- [ ] **NFR-3 (Widget cover)**: Covers must reach the widget scaled down (about 300 px), and the
      pictures of the ambilight with them, under the system's memory cap for widgets.
- [ ] **NFR-4 (Android 11 widget)**: The widget must declare its default size as 250dp by 40dp (four columns by one row),
      let itself be resized down to 40dp of height (one row) and draw its own rounded corners, since
      Android 11 offers neither target cells nor automatic corners.
- [ ] **NFR-5 (Dark and light)**: The app must follow the system theme, with the dark and light
      palettes of `Theme.kt`. Red marks what is tapped or chosen, and every
      heart; the icons of Settings are red; yellow marks headings, progress and the current song in
      an album and in the queue. Blaster's lock
      screen follows it too, and the widget only with no current song (REQ-24). Decided by the user on 2026-12-25; until 2026-12-27 the lock
      screen and the widget were always dark.
- [ ] **NFR-6 (System bars)**: No control or text may be hidden behind the status bar or the
      navigation bar.
- [ ] **NFR-7 (Accessibility)**: Every button with only an icon must have a spoken description.
- [ ] **NFR-8 (001 still holds)**: Background playback, interruptions, the idle service and the
      absence of network from 001 must keep holding. This spec replaces only its single screen
      (REQ-7), the fixed title and stopping at the clip's end (REQ-8, REQ-10).

## Made-up Music

Spec `007` replaces all of this with the user's library.
The acceptance criteria below that name made-up music are checked before `007` is built.

| Album | Album artist | Year | Genres | Songs |
| :-- | :-- | :-- | :-- | :-- |
| Dark Lighthouse | Marea Baja | 2019 | Indie, Dream pop | Dark Lighthouse (Marea Baja, Lu Ferreyra) 4:12; Pier 3 3:38; Southeaster 5:01; Letters to the Port (Marea Baja, Tomás Ibarra) 3:54; Fog 2:47; Last Ferry 6:20 |
| Sea Salt | Marea Baja | 2016 | Indie | Sea Salt 3:33 |
| Low Tide | Marea Baja | 2013 | Emo | Low Tide 4:05 |
| Summer of 98 | Various artists | 2021 | Funk, Folk | Long Weekend (Marea Baja) 3:12; Blue Bicycle (Monte Claro) 2:51; Last Bus (Lu Ferreyra) 3:26 |
| Night Shift | Los Cuarzos | 2018 | Electronic | Night Shift 4:40 |
| Orbits | Nina Saldívar | 2020 | Electronic | Disc 1: Orbits 2:58; Apogee 3:44; Perigee 4:02; Slow Spin 5:16; Night Side 3:09; Free Fall 2:37; Tidal Lock 4:51. Disc 2: Second Orbit 3:23; Static 2:44; Solar Wind 4:18; Drift 6:03; Eclipse 3:57; Re-entry 4:29; Splashdown 5:08 |
| Fourteen Floors | Polo Norte Club | 2017 | Funk | Fourteen Floors 3:21 |
| Into the Hills | Río Quieto | 2015 | Folk | Into the Hills 3:47 |

Songs with no artist in the table are by the album artist, and every song has its album's genres.
Artists are everyone credited on a song, so "Various artists" is not one. The artist and genre
counts come from this table, not from the mockup. Every list is alphabetical, except an album's
songs and the queue. Durations in lists are made up; only Now
playing and the lock screen show the real length of what sounds.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | `android.permission.USE_FULL_SCREEN_INTENT` added: the only way to show the lock screen activity from the background. A normal permission on Android 11 | III, IV |
| Permission | `android.permission.POST_NOTIFICATIONS` added, declared, and asked for since spec `031`: Android 13+ needs it before the user can allow the lock screen notification. Android 11 ignores it | III, IV |
| Permission | `android.permission.RECEIVE_BOOT_COMPLETED` accepted: Glance's WorkManager dependency merges it in. Its `ACCESS_NETWORK_STATE` stays removed | III |
| Component | Lock screen activity added, not exported | VII |
| Component | Widget receiver added | VII |
| Component | Components merged in by Glance and WorkManager accepted, as long as they need no other permission | VII |
| Component | Launcher activity and playback service changed: the full interface, a queue, and widget and lock screen updates | VII |
| Dependency | `androidx.glance:glance-appwidget` added: the stack's choice for the widget | IV, X, XIII |
| Minimum API | None above 30. On Android 14+ the user may have to allow full-screen notifications in settings, and from Android 13 notifications must be allowed; otherwise the system's media card is shown | IV |

`androidx.datastore:datastore-preferences`, already brought in by Glance, is declared to keep the
choice of REQ-33.

No other dependency is added: no navigation, icon or image-loading library.

## User-Facing Text

The names and titles under "Made-up Music" are also resources in `strings.xml`, prefixed `mock_`
and marked as not translatable, so the specs that bring real data can delete them together.
`clip_title` from 001 is removed; the other strings of 001 stay.

| Resource name | Text | Shown when |
| :-- | :-- | :-- |
| `nav_home` | `Home` | Bottom bar |
| `home_recently_played` | `Recently played` | Home, first row |
| `home_for_you` | `For you` | Home, second row |
| `mix_because_you_played` | `Because you played %s` | Mix of REQ-58 |
| `mix_never_played` | `Never played` | Mix of REQ-58 |
| `mix_genre` | `%s mix` | Mix of REQ-58 |
| `mix_decade` | `%02ds mix` | Mix of REQ-58: a decade, such as 90s |
| `mix_artist_of_the_day` | `Artist of the day` | Mix of REQ-58 |
| `mix_together` | `Together` | Mix of REQ-58 |
| `mix_not_heard` | `Not heard in a while` | Mix of REQ-58 |
| `mix_on_repeat` | `On repeat` | Mix of REQ-58 |
| `home_recently_added` | `Recently added` | Home, third row |
| `home_random` | `Random` | Home, fourth row |
| `home_playlists_text` | `Needs at least 3 playlists, Favorites included.` | Home screen, under Playlists |
| `nav_library` | `Library` | Bottom bar |
| `nav_playlists` | `Playlists` | Bottom bar and screen title |
| `nav_settings` | `Settings` | Bottom bar and screen title |
| `tab_artists` | `Artists` | Library tab |
| `tab_albums` | `Albums` | Library tab |
| `tab_genres` | `Genres` | Library tab |
| `tab_decades` | `Decades` | Library tab |
| `tab_tracks` | `Tracks` | Library tab |
| `decade_name` | `%02ds` | A decade, in REQ-90: "90s" |
| `decade_name_old` | `%ds` | The same, one that would share its two digits with a newer one: "1920s" |
| `decade_count` | `%d decade` / `%d decades` | Decades selected, in REQ-88 (plural) |
| `album_count` | `%d album` / `%d albums` | Artist entry (plural) |
| `song_count` | `%d song` / `%d songs` | Artist, genre, playlist and folder entries (plural) |
| `artist_count` | `%d artist` / `%d artists` | Artists selected, in REQ-88 (plural) |
| `genre_count` | `%d genre` / `%d genres` | Genres selected, in REQ-88 (plural) |
| `artist_counts` | `%1$s / %2$s` | Artist and genre entries: albums, then songs |
| `detail_separator` | ` · ` | Between artists, or details on one line |
| `year_range` | `%1$d - %2$d` | The years of an artist or a genre, in REQ-89 |
| `genre_separator` | `, ` | Between genres in the album detail |
| `disc_number` | `Disc %d` | Disc heading in the album detail |
| `queue_title` | `Queue` | Queue title |
| `queue_now_playing` | `Now playing` | Queue heading |
| `queue_up_next` | `Up next` | Queue heading |
| `queue_length_hours` | `%1$d h %2$d min` | Queue title bar and sheet of REQ-85: a length of an hour or more; a shorter one is `sleep_minutes_short` |
| `queue_ends_at` | `Ends at %s` | Queue title bar, after the length |
| `queue_endless` | `∞` | Queue title bar, in place of the end time |
| `queue_endless_spoken` | `Goes on without end` | Spoken: that symbol |
| `queue_options` | `Queue options` | Spoken: the button that opens REQ-85 |
| `queue_radio` | `%s radio` | Heading of REQ-85, for a radio |
| `queue_remove` | `Remove` | Behind a song being swiped to the left (REQ-15 and REQ-87) |
| `queue_remove_song` | `Remove %s from the queue` | Spoken: the same without the gesture |
| `queue_song_removed` | `Removed from the queue.` | Notice of REQ-15 |
| `queue_undo` | `Undo` | Button of the notices of REQ-15, REQ-85, REQ-87 and REQ-88 |
| `queue_save` | `Save as playlist` | Sheet of REQ-85, and title of its dialog |
| `queue_saved` | `%s saved.` | Notice after saving |
| `queue_clear` | `Clear queue` | Sheet of REQ-85 |
| `queue_cleared` | `Queue cleared.` | Notice of REQ-85 |
| `playlist_favorites` | `Favorites` | Entry in Playlists and heading of its screen |
| `playlists_empty` | `No playlists yet.` | Playlists with none |
| `playlist_new` | `New playlist` | Button in Playlists and in the sheet of REQ-61, and dialog title |
| `playlist_name` | `Name` | Field of the dialog |
| `playlist_create` | `Create` | Dialog: confirm |
| `playlist_cancel` | `Cancel` | Dialogs of creating and deleting |
| `playlist_name_taken` | `You already have a playlist with that name.` | Failure: repeated name |
| `playlist_add` | `Add` | Sheet of REQ-61: confirm the ticked playlists |
| `playlist_already_there` | `Already added` | Sheet of REQ-61: a playlist that holds what is being sent |
| `playlist_added` | `Added to %s.` | Notice: sent to one playlist |
| `playlist_added_several` | `Added to %d playlist.` / `Added to %d playlists.` | Notice: sent to several (plural) |
| `playlist_no_songs` | `This playlist has no songs yet.` | An empty playlist |
| `playlist_remove_song` | `Remove from playlist` | A song's options in a playlist, and those of a selection there |
| `playlist_song_removed` | `Removed from the playlist.` | Notice of REQ-87 and REQ-88 |
| `playlist_move_song` | `Move %s` | Spoken: the drag handle |
| `playlist_delete` | `Delete playlist` | Spoken: delete button |
| `playlist_delete_title` | `Delete %s?` | Dialog of REQ-60 |
| `playlist_delete_text` | `Your music files are not touched.` | Dialog of REQ-60 |
| `playlist_delete_confirm` | `Delete` | Dialog of REQ-60, and option in the sheet of REQ-18 |
| `playlist_rename` | `Rename` | Option in the sheet of REQ-18, and its dialog: confirm |
| `playlist_rename_title` | `Rename playlist` | Dialog title: renaming a playlist |
| `playlist_export` | `Export` | Option in the sheet of REQ-18; and spoken: share button of REQ-57 and REQ-60 |
| `playlist_import` | `Import a .m3u8 playlist` | Spoken: import button of Playlists |
| `playlist_import_confirm_title` | `Import %s?` | Dialog of REQ-77: a file from another app |
| `playlist_import_confirm_text` | `It will be added to your playlists.` | Dialog of REQ-77: a file from another app |
| `playlist_import_unnamed` | `Imported playlist` | Name of a playlist whose file has none |
| `playlist_import_title` | `You already have %s` | Dialog of REQ-77 |
| `playlist_import_text` | `Add the missing songs to it, or make a copy?` | Dialog of REQ-77 |
| `playlist_import_join` | `Add` | Dialog of REQ-77 |
| `playlist_import_copy` | `Make a copy` | Dialog of REQ-77 |
| `playlist_imported` | `%s imported.` | Notice: every song of the file was found |
| `playlist_imported_missing` | `%1$s imported. %2$d song was not found.` / `%1$s imported. %2$d songs were not found.` | Notice: some songs were not (plural) |
| `playlist_import_invalid` | `This file is not a playlist, or it is damaged.` | Failure: notice after choosing another file |
| `playlist_import_failed` | `The playlist could not be imported.` | Failure: the file could not be read, or the changes not saved |
| `playlist_export_failed` | `The playlist could not be exported.` | Failure: the file could not be made |
| `playlist_save_failed` | `The change could not be saved.` | Failure: the phone could not store it, such as with no space left |
| `smart_new_sheet` | `New` | Heading of the sheet of "+" in Playlists |
| `smart_kind_manual` | `Playlist` | That sheet: one made by hand |
| `smart_kind_manual_text` | `You add the songs` | Under it |
| `smart_kind_smart` | `Smart playlist` | That sheet: a smart one; and spoken: the brain |
| `smart_kind_smart_text` | `You make rules, and it finds the songs` | Under it |
| `smart_mark_manual` | `Made by hand` | Spoken: the hand |
| `smart_examples` | `Start from an example` | That sheet: heading of the examples |
| `smart_example_unheard` | `Not heard in a while` | Example, and the name it starts with |
| `smart_example_unheard_text` | `Last heard not in the last 90 days` | Under it |
| `smart_example_added` | `Added this month` | Example, and its name |
| `smart_example_added_text` | `Date added in the last 30 days` | Under it |
| `smart_example_most` | `The 50 most heard` | Example, and its name |
| `smart_example_most_text` | `Most heard first, up to 50 songs` | Under it |
| `smart_example_favorites` | `Favorites I forgot` | Example, and its name |
| `smart_example_favorites_text` | `Favorite, and not heard in 90 days` | Under it |
| `smart_new` | `New smart playlist` | Title, and option of an artist, a genre and a decade |
| `smart_edit` | `Edit rules` | Title, option of a smart playlist, and spoken: the box with its rules |
| `smart_save` | `Save` | Title bar |
| `smart_add_rule` | `Add a rule` | Button, and heading of its sheet |
| `smart_remove_rule` | `Remove rule` | Spoken: button of a card |
| `smart_no_rules_text` | `Add a rule to say which songs you want. A song must meet all of them.` | With no rules |
| `smart_no_rules` | `No rules yet` | In place of the count, with no rules |
| `smart_count` | `%d song meets the rules` / `%d songs meet the rules` | The count (plural) |
| `smart_genre` | `Genre` | What a rule asks |
| `smart_artist` | `Artist` | The same |
| `smart_times` | `Times heard` | The same |
| `smart_heard` | `Last heard` | The same |
| `smart_favorite` | `Favorite` | The same |
| `smart_is` | `is %s` | A rule in words: one value |
| `smart_is_any` | `is any of %s` | The same: several |
| `smart_is_not` | `is not %s` | The same: one, left out |
| `smart_is_none` | `is none of %s` | The same: several, left out |
| `smart_before` | `before %d` | The same: year |
| `smart_after` | `after %d` | The same: year |
| `smart_in_last` | `in the last %d day` / `in the last %d days` | The same: date added and last heard (plural) |
| `smart_not_in_last` | `not in the last %d day` / `not in the last %d days` | The same: last heard (plural) |
| `smart_before_last` | `before the last %d day` / `before the last %d days` | The same: date added (plural) |
| `smart_more_than` | `more than %d time` / `more than %d times` | The same: times heard (plural) |
| `smart_fewer_than` | `fewer than %d time` / `fewer than %d times` | The same: times heard (plural) |
| `smart_never` | `never` | The same: times heard |
| `smart_yes` | `Yes` | Favorite |
| `smart_no` | `No` | Favorite |
| `smart_op_any` | `Is any of` | Sheet of a genre or an artist |
| `smart_op_none` | `Is none of` | The same |
| `smart_op_is` | `Is` | Sheet of the year |
| `smart_op_before` | `Before` | The same |
| `smart_op_after` | `After` | The same |
| `smart_op_in_last` | `In the last` | Sheets of date added and last heard |
| `smart_op_not_in_last` | `Not in the last` | Sheet of last heard |
| `smart_op_before_last` | `Before the last` | Sheet of date added |
| `smart_op_more` | `More than` | Sheet of times heard |
| `smart_op_fewer` | `Fewer than` | The same |
| `smart_op_never` | `Never` | The same |
| `smart_days` | `day` / `days` | Beside the number (plural) |
| `smart_times_unit` | `time` / `times` | The same (plural) |
| `smart_a_year` | `A year` | Usual value: 365 days |
| `smart_less` | `Less` | Spoken: button that lowers the number |
| `smart_more` | `More` | Spoken: button that raises it |
| `smart_never_included` | `Songs never heard are in too.` | Sheet of last heard, with "Not in the last" |
| `smart_done` | `Done` | Sheets of a rule, and of order and limit |
| `smart_order_limit` | `Order and limit` | Heading of the sheet |
| `smart_order` | `Order` | Button |
| `smart_limit` | `Limit` | Button and sheet |
| `smart_no_limit` | `None` | Limit |
| `smart_order_added` | `Last added first` | Order |
| `smart_order_most` | `Most heard first` | Order |
| `smart_order_unheard` | `Longest unheard first` | Order |
| `smart_order_random` | `Random` | Order |
| `smart_empty` | `No song meets these rules.` | A smart playlist with no songs |
| `smart_discard_title` | `Discard the changes?` | Dialog: closing with changes not saved |
| `smart_discard` | `Discard` | That dialog |
| `smart_keep_editing` | `Keep editing` | That dialog |
| `smart_save_failed` | `The rules could not be saved.` | Failure: notice of spec `042` |
| `smart_heard_failed` | `What you have heard could not be read.` | Failure: notice of spec `042` |
| `favorites_empty` | `No favorites yet. Tap the heart in the options of a song or album.` | Favorites with no songs |
| `folders_title` | `Folders` | Folders title and button description |
| `folder_connected` | `Connected` | Folder that can be read |
| `folder_unavailable` | `Unavailable` | Folder whose card is out, or that no longer exists |
| `folder_access_lost` | `Access lost. Add it again` | Folder Android no longer lets Blaster read |
| `folder_add` | `Add folder` | Button in Folders, and in Library with no folders |
| `folders_empty` | `No folders yet. Add the one that holds your music.` | Folders with an empty list, and Library with no folders |
| `location_internal` | `Internal storage` | Where a folder is |
| `location_sd_card` | `SD card` | Where a folder is: any removable storage |
| `song_count_unknown` | `Song count not known yet` | Spoken: the animation of REQ-35 |
| `folder_remove_title` | `Remove %s?` | Dialog of REQ-37 |
| `folder_remove_text` | `Blaster will stop using this folder. Your music files are not touched.` | Dialog of REQ-37 |
| `folder_remove_confirm` | `Remove` | Dialog of REQ-37 |
| `folder_remove_cancel` | `Cancel` | Dialog of REQ-37 |
| `folder_overlaps` | `Not added: it overlaps with %s, already in the list.` | Notice: one folder contains the other |
| `folder_already_added` | `%s is already in the list.` | Notice: the same folder chosen again |
| `folder_not_local` | `Not added: only folders on the phone or an SD card can be used.` | Notice: folder offered by another app |
| `folder_add_failed` | `This folder could not be added.` | Notice: Android did not grant lasting access |
| `settings_lock_screen` | `Lock screen` | Settings row |
| `lock_style_blaster` | `Blaster` | Choice of REQ-33 |
| `lock_style_system` | `System` | Choice of REQ-33 |
| `settings_history` | `History` | Settings row and screen title |
| `stats_title` | `Statistics` | Settings row and screen title |
| `stats_this_month` | `%,d time heard this month` / `%,d times heard this month` | Settings, under Statistics (plural) |
| `stats_show_chart` | `Show as chart` | Spoken: button of REQ-84 while in list; in chart it is `action_show_list` |
| `stats_month` | `Month` | Period |
| `stats_year` | `Year` | Period |
| `stats_all` | `All time` | Period, and button of the chart |
| `stats_by_year` | `By year` | Chart with All time, in place of the year |
| `stats_earlier` | `Earlier` | Spoken: arrow to the period before |
| `stats_later` | `Later` | Spoken: arrow to the period after |
| `stats_heard` | `%,d time heard` / `%,d times heard` | Total of the period (plural) |
| `stats_times` | `%,d time` / `%,d times` | Spoken: the number of a row and of a column (plural) |
| `stats_empty` | `Nothing heard in this period.` | Period with nothing |
| `stats_failed` | `What you have heard could not be read.` | Failure |
| `settings_crossfade` | `Crossfade` | Switch of REQ-59 |
| `settings_crossfade_duration` | `Duration` | Slider of REQ-59 |
| `crossfade_seconds` | `%d s` | Value of the slider of REQ-59 |
| `settings_crossfade_albums` | `Off for albums` | Switch of REQ-59 |
| `settings_eye_candy` | `Eye candy` | Settings row and screen title |
| `eye_candy_on` | `%d effect on` / `%d effects on` | Under the Eye candy row (plural) |
| `eye_candy_off` | `Off` | Under the Eye candy row, with Use eye candy or both effects off |
| `eye_candy_use` | `Use eye candy` | Switch at the top of REQ-76 |
| `eye_candy_visualizer` | `Visualizer` | Switch of REQ-76 |
| `eye_candy_visualizer_text` | `Bars that move with the music` | Under it |
| `eye_candy_comet` | `Comet` | Switch of REQ-76 |
| `eye_candy_comet_text` | `Crosses the background, following the colors of the cover` | Under it |
| `eye_candy_comet_rest` | `Time between comets` | Slider of REQ-76 |
| `eye_candy_saver` | `Battery saver` | Switch of REQ-76 |
| `eye_candy_saver_text` | `Turn off moving effects while the phone saves battery` | Under it |
| `settings_fades` | `Fade on pause and play` | Settings row and screen title |
| `fades_on` | `%d fade on` / `%d fades on` | Under its row (plural) |
| `fades_off` | `Off` | Under its row, with the three off |
| `fades_out` | `Fade out` | Switch of REQ-79 |
| `fades_out_text` | `The music fades away when you pause` | Under it |
| `fades_in` | `Fade in` | Switch of REQ-79 |
| `fades_in_text` | `The music rises gently when it starts` | Under it |
| `fades_output` | `Fade in on output change` | Switch of REQ-79 |
| `fades_output_text` | `When the sound moves to headphones, Bluetooth or the speaker` | Under it |
| `settings_mute` | `Mute notifications` | Settings row and screen title (REQ-93) |
| `mute_on` | `While music plays` | Under its row, on and with access |
| `mute_off` | `Off` | Under its row, off |
| `mute_no_access` | `No access to Do Not Disturb` | Under its row, on and without access |
| `mute_use` | `Mute while music plays` | Switch of REQ-93 |
| `mute_use_text` | `Notifications arrive, but make no sound and do not vibrate` | Under it |
| `mute_text` | `Calls and alarms still sound. Notifications sound again a few seconds after you pause.` | Under both |
| `mute_ask` | `Android will ask you to give Blaster access to Do Not Disturb.` | Switch off and no access |
| `mute_blocked` | `Blaster can't mute notifications: it has no access to Do Not Disturb.` | Switch on and no access, with `lock_open_settings` |
| `no_sound_waiting` | `The volume is at zero. Music will start when you turn it up.` | Notice of REQ-80 |
| `settings_rescan` | `Rescan library` | Settings row |
| `settings_home_library` | `Home and Library` | Settings row and screen title |
| `home_sections_count` | `%d section` / `%d sections` | First half of the text under that row (plural) |
| `library_tabs_count` | `%d tab` / `%d tabs` | Second half of it (plural) |
| `settings_home_library_summary` | `%1$s, %2$s` | Under the Home and Library row |
| `home_drag_hint` | `Drag a section to change its order on Home.` | Home and Library, under the list of Home |
| `library_drag_hint` | `Drag a tab to change its order. Library opens on the first one, and at least one stays on.` | Home and Library, under the list of Library |
| `settings_errors` | `Errors` | Settings row and screen title |
| `errors_none` | `No errors` | Under the Errors row |
| `settings_backup` | `Backup` | Settings row and screen title |
| `settings_export` | `Export` | Button of Backup |
| `export_summary` | `Playlists and Favorites` | Under the Backup row |
| `export_text` | `Save a copy of your Favorites and playlists outside Blaster. Your music is not included.` | Backup, over Export |
| `export_failed` | `The copy could not be made.` | Failure: the phone could not write the copy |
| `settings_import` | `Import` | Button of Backup |
| `import_text` | `Bring back a copy. It adds what is missing and deletes nothing. On a new phone, add your music folders and wait for the scan first.` | Backup, over Import |
| `import_done` | `Copy imported.` | Notice: every song of the copy was found |
| `import_done_missing` | `Copy imported. %d song was not found.` / `Copy imported. %d songs were not found.` | Notice: some songs were not (plural) |
| `import_not_a_copy` | `This file is not a Blaster copy, or it is damaged.` | Failure: notice after choosing another file |
| `import_newer` | `This copy was made by a newer Blaster. Update the app to import it.` | Failure: notice after choosing a copy of a later format |
| `import_failed` | `The copy could not be imported.` | Failure: the file could not be read, or the changes not saved |
| `scan_searching` | `Looking for songs…` | Under the rescan row: files to read not known yet. In Library with no songs, during a scan |
| `scan_progress` | `Reading %1$d of %2$d songs` | Under the rescan row, and spoken for the bar of REQ-38 and REQ-78 |
| `scan_last` | `Last scan: %s` | Under the rescan row: date and time in the phone's format |
| `scan_never` | `Not scanned yet` | Under the rescan row: no scan has finished |
| `scan_unreadable` | `%d file could not be read` / `%d files could not be read` | Under the rescan row (plural) |
| `player_empty` | `Nothing playing` | Spoken: the skeleton of REQ-40 |
| `play_song_failed` | `A song could not be played.` | Notice of REQ-41: its file is missing or damaged |
| `play_folder_unavailable` | `Paused: the folder %s is not available.` | Notice of REQ-41: the folder of the current song is out of reach |
| `unknown_artist` | `Unknown artist` | Song or album with no artist |
| `unknown_album` | `Unknown album` | Songs with no album |
| `various_artists` | `Various artists` | Compilation with no album artist |
| `song_unavailable` | `Not available` | Spoken: a greyed entry (REQ-43) |
| `library_no_songs` | `No songs in your folders.` | Library of REQ-44 |
| `history_empty` | `Nothing played yet.` | History with no songs |
| `scan_failed` | `The scan could not finish. Tap to try again.` | Under the rescan row: the last scan failed |
| `after_stop` | `Stop` | Menu of REQ-30 |
| `after_album` | `Continue with the album` | Menu of REQ-30 |
| `after_similar` | `Similar songs` | Menu of REQ-30 |
| `after_random_album` | `Random album` | Menu of REQ-30 |
| `after_repeat` | `Repeat the queue` | Menu of REQ-30 |
| `radio_nothing_similar` | `No similar songs found.` | Failure: notice of REQ-41 when a radio is asked for |
| `action_shuffle` | `Shuffle` | Spoken: shuffle button |
| `action_after_queue` | `When the queue ends` | Spoken: the button of REQ-30 |
| `sleep_timer` | `Sleep timer` | Heading of the sheet of REQ-81, and spoken: its button |
| `sleep_minutes` | `min` | Sheet of REQ-81: under 15, 30 and 45 |
| `sleep_hour` | `hour` | Sheet of REQ-81: under 1 |
| `sleep_song_end` | `End of the song` | Sheet of REQ-81 |
| `sleep_queue_end` | `End of the queue` | Sheet of REQ-81 |
| `sleep_off` | `Turn off` | Sheet of REQ-81, while the timer runs |
| `sleep_minutes_short` | `%d min` | What is left, in the button and on the lock screens; the songs left are `song_count` |
| `sleep_song_short` | `This song` | The same, with "End of the song", or with the last song of the queue |
| `sleep_minutes_left` | `%d minute left` / `%d minutes left` | Top of the sheet, and spoken (plural) |
| `sleep_songs_left` | `%d song left` / `%d songs left` | Top of the sheet, and spoken (plural) |
| `sleep_song_left` | `Until the song ends` | Top of the sheet, and spoken, where the button says "This song" |
| `output_title` | `Play Blaster on` | Heading of the sheet of REQ-86 |
| `output_automatic` | `Automatic` | Sheet of REQ-86 |
| `output_automatic_now` | `Now: %s` | Sheet of REQ-86, under Automatic: the output Android uses |
| `output_speaker` | `Phone speaker` | Sheet of REQ-86, and spoken |
| `output_wired` | `Wired headphones` | The same |
| `output_usb` | `USB audio` | The same, a USB output with no name |
| `output_bluetooth` | `Bluetooth` | The same, a Bluetooth output with no name |
| `output_other` | `Other output` | The same, any other kind with no name |
| `output_spoken` | `Playing on %s` | Spoken: the button of REQ-86 |
| `output_failed` | `The output could not be changed.` | Notice, when Android does not obey |
| `lock_swipe` | `Swipe to unlock` | Lock screen |
| `lock_channel_name` | `Lock screen` | Notification channel in system settings |
| `widget_name` | `Player` | Widget picker |
| `widget_song` | `%1$s - %2$s` | Widget: title and artists on one line |
| `widget_description` | `Cover and playback controls` | Widget picker |
| `action_previous` | `Previous` | Spoken: previous button |
| `action_next` | `Next` | Spoken: next button |
| `action_back` | `Back` | Spoken: back arrow |
| `action_sort` | `Sort` | Spoken: sort button |
| `sort_name` | `Name` | Menu of REQ-64, for albums and songs |
| `sort_year` | `Year` | Menu of REQ-64, for albums |
| `sort_added` | `Date added` | Menu of REQ-64, for albums and songs |
| `sort_no_year` | `No year` | Heading and bubble of the albums with no year, by year |
| `sort_a_to_z` | `A to Z` | Spoken: the order in place, on the button and in the menu |
| `sort_z_to_a` | `Z to A` | Spoken: as above |
| `sort_newest_first` | `Newest first` | Spoken: as above |
| `sort_oldest_first` | `Oldest first` | Spoken: as above |
| `action_search` | `Search` | Spoken: search button |
| `action_close_search` | `Close search` | Spoken: the close button of REQ-67 |
| `search_artists` | `Search artists` | Field of REQ-67 with nothing typed, in Artists |
| `search_albums` | `Search albums` | The same, in Albums |
| `search_genres` | `Search genres` | The same, in Genres |
| `search_decades` | `Search decades` | The same, in Decades |
| `search_tracks` | `Search songs` | The same, in Tracks |
| `search_nothing` | `Nothing found for “%s”.` | No result of REQ-67, with the text typed |
| `action_show_grid` | `Show as grid` | Spoken: toggle while in list |
| `action_show_list` | `Show as list` | Spoken: toggle while in grid |
| `action_show_queue` | `Show queue` | Spoken: queue button |
| `action_song_options` | `Options for %s` | Spoken: a song's options button |
| `option_play` | `Play` | Sheet of REQ-51 |
| `option_add_to_playlist` | `Add to playlist` | Sheet of REQ-51 |
| `option_play_radio` | `Play song radio` | Sheet of REQ-51 |
| `option_play_next` | `Play next` | Sheet of REQ-51 |
| `option_add_to_queue` | `Add to queue` | Sheet of REQ-51 |
| `option_go_to_artist` | `Go to artist` | Sheet of REQ-51, and heading of its list of artists |
| `option_go_to_album` | `Go to album` | Sheet of REQ-51 |
| `option_add_to_favorites` | `Add to favorites` | Spoken: the favorite button when unmarked (REQ-56); and behind a song being swiped to the right (REQ-87) |
| `option_remove_from_favorites` | `Remove from favorites` | Spoken: the favorite button when marked (REQ-56) |
| `favorites_save_failed` | `Favorites could not be changed.` | Failure: the phone could not store it, such as with no space left |
| `favorites_added` | `Added to favorites.` | Notice of REQ-87 and REQ-88 |
| `favorites_removed` | `Removed from favorites.` | Notice of REQ-87 and REQ-88 |
| `selection_start` | `Select` | Spoken: starting a selection without the gesture (REQ-88) |
| `selection_cancel` | `Cancel selection` | Spoken: the X of REQ-88 |
| `selection_all` | `Select all` | Spoken: the button of REQ-88 |
| `selection_options` | `Options of the selection` | Spoken: the button that opens the sheet of REQ-88 |
| `option_information` | `Information` | Spoken: the information button of REQ-51 |
| `info_format` | `FORMAT` | Information, first row |
| `info_format_opus` | `Opus` | Information, first row |
| `info_format_mp3` | `MP3` | Information, first row |
| `info_format_flac` | `FLAC` | Information, first row |
| `info_format_m4a` | `M4A` | Information, first row |
| `info_bitrate` | `BITRATE` | Information, first row |
| `info_kbps` | `%1$d kbps` | Information, first row |
| `info_more` | `Info for geeks` | Information, unfolds the other tags |
| `action_collection_options` | `Options for %s` | Spoken: an album's, artist's, genre's or decade's options button |
| `option_play_album_radio` | `Play album radio` | Sheet of REQ-53 |
| `option_play_artist_radio` | `Play artist radio` | Sheet of REQ-55 |
| `option_play_genre_radio` | `Play genre radio` | Sheet of REQ-71 |
| `option_play_decade_radio` | `Play decade radio` | Sheet of REQ-91 |
| `info_songs` | `SONGS` | Album information |
| `info_discs` | `DISCS` | Album information |
| `info_duration` | `DURATION` | Album information |
| `info_size` | `SIZE` | Album information |
| `action_remove_folder` | `Remove %s` | Spoken: remove folder button |
| `playback_position` | `%1$s of %2$s` | Spoken: position bar |

The only failures that reach the user are those of the folders (spec `005`), their scan (spec `006`),
a song that cannot be played (spec `010`), a folder out of reach (spec `007`), a change to
Favorites (spec `015`) or to a playlist (spec `008`) that cannot be saved, a copy that cannot be made (spec `024`) or imported (spec `035`), a playlist name already taken, a radio with nothing similar (spec `009`) and what was heard that cannot be read (spec `043`).

## Data Model Changes

None.

## Acceptance Criteria

- [x] **AC-1**: `bin/build`, `bin/test` and `bin/lint` exit 0, and the merged release manifest holds
      no permission beyond those of 001 and the three in the Android Surface Delta, apart from any
      app-private one the libraries declare for themselves.
- [x] **AC-2**: Given the app just installed, when it opens, then it shows Home,
      with no mini player.
- [x] **AC-3**: Given the app open, when the user visits each section, each tab, an artist, a
      genre, an album, the queue and Folders, then each matches the mockup's layout and colours,
      and no control sits behind the system bars.
- [x] **AC-4**: Given Artists scrolled down, when the user opens an artist, then an album, and goes
      back twice, then Artists appears at the same scroll position.
- [ ] **AC-5**: When the user opens Marea Baja, then four albums appear, including "Summer of 98" by
      "Various artists", and the Artists entry says "4 albums / 9 songs". Cannot be checked: it names
      made-up music that spec `007` deleted.
- [x] **AC-6**: When the user taps the toggle on Artists, Albums, Genres and an artist's albums,
      then each switches between grid and list; Tracks shows no toggle.
- [x] **AC-7**: Given "Dark Lighthouse" open, when the user taps "Pier 3", then music sounds and the album stays in view; when the
      mini player is tapped, then Now playing shows "Pier 3" with Indie and Dream pop, and the queue lists the four songs after it.
- [x] **AC-8**: Given "Pier 3" playing, when the user taps next, then "Southeaster" appears in the
      app and the notification, the widget shows its cover, and another song starts. The app and the notification were seen on
      2026-12-27; the widget waits for spec `011`.
- [x] **AC-9**: When the user taps a queue row, then nothing changes and the app does not close.
- [x] **AC-10**: Given music playing and the phone locked, when the screen is turned on, then the
      cover is centered over the lock screen, and pause, play, previous and next work.
- [ ] **AC-11**: Given that lock screen, when the user unlocks by swipe, and again by fingerprint,
      then the phone unlocks normally and Blaster's lock screen is gone. Waits for the user: the
      pattern and the fingerprint.
- [x] **AC-12 (failure)**: Given music playing and the phone locked, when a call comes in, then
      it pauses and the call screen is visible and can be answered.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-13**: Given the widget at 2x2, when the music is paused from the app, then the widget
      shows play; when play is tapped on the widget, then it sounds and the app shows pause. Seen on
      2026-12-27 with spec `011`.
- [x] **AC-14 (failure)**: Given a song paused and the app swiped away from recents, when the user
      looks at the widget, then it still shows that song and play; play sounds it from its position, and tapping
      the cover opens the app. With nothing to remember, it shows the app's icon and its buttons dimmed;
      tapping them does nothing, and tapping the icon opens the app. Changed on 2026-12-27: it
      contradicted REQ-17. Seen on 2026-12-27 with spec `011`.
- [x] **AC-15**: Given the system in light theme, when the app opens, then it uses the light
      palette, and so do its lock screen and a widget with no current song; a widget with a song stays
      dark.
      *Seen on the emulator with Android 11, 2026-12-30.*

- [x] **AC-16**: Given Artists and Albums in grid, when compared, then both have the same margins,
      cover size and letter headings; when either is scrolled, then the current letter stays at the
      top.
- [x] **AC-17**: Given a Library list longer than the screen, when the user scrolls down, then the
      title bar and tabs slide away with the finger; when scrolling up, then they come back.

- [x] **AC-18**: Given Genres, then each entry says its albums and songs; when Funk is opened, then
      it is headed "Funk" with the tabs Albums and Tracks, which list only Funk.

- [x] **AC-19**: Given "Orbits" open, when the list is scrolled, then "Disc 1" stays at the top until
      "Disc 2" takes its place, and each disc is numbered from 1.

- [x] **AC-20**: When the user taps shuffle on an album, then music sounds, the shuffle button of
      Now playing is lit and the queue lists the other songs in a random order.
- [x] **AC-21**: When the user pulls down at the top of Library, then the refresh animation shows and
      goes away.
- [x] **AC-22**: Given Settings, then History, Folders and Rescan library are offered; History lists the
      song just played first, and switches between list and grid.

- [x] **AC-23**: Given a queue started from Tracks, then shuffle and Random album are disabled; given
      an album, then both are enabled, and the chosen menu option shows on the button. *Seen before spec `034`, which enables both.*

- [x] **AC-24**: When the user chooses System in Settings, locks the phone while music plays and
      turns the screen on, then only the system's media card shows, with the cover; the choice holds
      after the app is closed and opened again.
- [x] **AC-25**: Given Blaster's lock screen, then its background takes the colours of the current
      cover, and they change with the song.
- [x] **AC-26**: Given a scan reading files, then Library shows the bar under its tabs and Settings the
      number of songs read; when it ends, then the bar is gone and Settings shows the time.

- [x] **AC-27**: Given Tracks longer than the screen, when the user scrolls, then the handle shows;
      when it is dragged to the bottom, then the bubble goes through the letters and the list ends at
      its last song; when left alone, then the handle goes away.

- [x] **AC-28**: Given Tracks, when the user taps the options of a song with two artists, then a sheet
      rises with favorite and information in its header and the seven entries; Go to artist lists both, and choosing one shows their albums. From
      an album's screen the sheet has no Go to album. Back closes the sheet and leaves the screen.

- [x] **AC-29**: Given the options of a song, when the user taps information, then its screen shows the
      header with no Play or shuffle, the format and bitrate first, the numbers, and Info for geeks; tapping it takes its place with the file's other tags, none of them repeating the header, with every value of a repeated one (the
      `MUSICBRAINZ_ARTISTID` of `compilation.opus`); back returns to the list.

- [x] **AC-30**: Given a song of an album playing, shuffled or not, when the user chooses Play next on
      another song, then the queue lists it first under "Up next"; Add to queue lists it last. The
      same song added twice is listed twice.

- [x] **AC-31**: Given an album, when the user holds it in Albums or taps the options button of its
      detail, then the sheet of REQ-53 rises with no Go to artist, and with no Play in the detail; Add to queue lists its songs last,
      in order, and information shows its songs, discs, duration, format, bitrate and size.

- [x] **AC-32**: Given an artist, when the user taps the options button on it, then the sheet of
      REQ-55 rises with no favorite or information, and Play plays their songs album by album.
- [x] **AC-33**: Given any screen with the bottom bar, when the user taps Home, then the rows of
      REQ-58 are shown, each scrolling sideways, within their limits, and tapping an album opens its
      detail.

REQ-43 to REQ-47 are checked by the acceptance criteria of spec `007`.
REQ-48 is checked on the phone with a song whose title is longer than its row.
REQ-64 is checked by the acceptance criteria of spec `021`.
REQ-63 is checked by the acceptance criteria of spec `028`.
REQ-65 and REQ-66, and what changed with them in REQ-1, REQ-3, REQ-4 and REQ-12, are checked by the acceptance criteria of spec `029`.
REQ-67 is checked by the acceptance criteria of spec `022`.
REQ-69, and Shuffle in REQ-53, are checked by the acceptance criteria of spec `032`; what changed in REQ-33 on 2026-12-27, by those of `031`; REQ-70 and REQ-71, by those of `033`; what changed on 2026-12-28 in REQ-5, REQ-14, REQ-15, REQ-29 and REQ-30, by those of `034`; REQ-73 and REQ-74, by those of `036`; REQ-75, REQ-76 and what changed with them in REQ-20 and REQ-69, by those of `037`; REQ-78, by those of `039`; REQ-79 and REQ-80, by those of `040`; REQ-81, by those of `041`; REQ-82, REQ-83 and what changed on 2026-12-29 in REQ-18, REQ-55, REQ-61 and REQ-71 for smart playlists, by those of `042`; and so is Playlists in REQ-58 and REQ-20; REQ-84 and Statistics in REQ-20, by those of `043`; REQ-85 and what changed in REQ-15 on 2026-12-30, by those of `044`; the other REQ-85, and what changed for it in REQ-13 and REQ-22, by those of `045`; REQ-87, REQ-88 and what changed with them on 2026-12-30 in REQ-15, REQ-32, REQ-53, REQ-55, REQ-57, REQ-60, REQ-71 and REQ-84, by those of `046`.
REQ-90 and REQ-91, and what changed with them on 2026-12-30 in REQ-5, REQ-9, REQ-25, REQ-49, REQ-64 and REQ-67, are checked by the acceptance criteria of spec `047`; REQ-89 and the two covers of REQ-47, by those of `048`; REQ-92, by those of `016`.
REQ-68 is checked by the acceptance criteria of spec `025`, and what REQ-20 says of Home screen, Errors and Backup by those of
specs `023`, `024` and `035`.

## Bugs found

- **BUG-1** — **In landscape Now playing shows only the cover (REQ-13).** The cover is as wide as the screen and square,
  so in landscape it is taller than the screen: it lies over the title bar and the bottom bar, the controls have no room,
  and nothing scrolls. Seen on the phone on 2026-12-28 during spec `032`, and reproduced on the emulator with Android 11
  the same day. Blaster's lock screen has the same layout. Fixed on 2026-12-28 (REQ-72) and seen on the emulator, on both
  screens, with portrait unchanged, and seen on the
  phone on Now playing. On 2026-12-29 the user saw Blaster's lock screen look right in landscape on the phone.
- **BUG-2** — **In landscape the play button of Now playing is not round (REQ-72).** The row of controls is the last of
  its column, and on the phone only about 70 dp of height are left for a button of 80 dp: it keeps its width and loses
  height. Seen on 2026-12-28 in screenshots of the phone. Fixed in the code the same day: the button is always as wide as
  it is tall, and smaller where there is no room. Seen on the phone the same day on Now playing: 199 by 199 pixels in
  landscape, and 230 by 230 (80 dp) in portrait. On 2026-12-29 the user saw Blaster's
  lock screen look right on the phone, in landscape and in portrait.
- **BUG-3** — **In Spanish the options button of an album's screen is squeezed (REQ-11).** Beside "Reproducir" and Shuffle
  there is no room left for it, and its three dots show tiny at the edge. Seen on 2026-12-30 during spec `048`, on the
  emulator with Android 11 at the phone's width; not looked for on the phone. The Play button took the width it wanted and
  the options button what was left; a playlist's delete button had the same fate. Fixed on 2026-12-31: Play takes what the
  other buttons leave, narrowing its sides and then dropping its word. Seen on the emulator with Android 11 in Spanish at 375 dp: the word fits and the three buttons are whole, with the text at 1.3 Play is round, and
  a playlist shows its delete button whole; in English on the phone the header looks as before.

## Out of Scope

- **Real music.** Tags, folders, scanning and playlists keep their own entries in the roadmap, and
  each replaces its share of the made-up music.
- **What the inert controls will do.** It belongs to the specs that make them work.
- **Renaming a playlist, and Perceptor's playlists.** As spec `008` says.
- **Remembering anything else between runs.** Only the lock screen choice, the folders, the
  choice of grid or list (REQ-49), the sections of Home (REQ-20), Eye candy (REQ-76), Fade on pause and play (REQ-79), Mute notifications (REQ-93), the list or chart of Statistics (REQ-84) and History (REQ-32) are kept. The current song and the queue are forgotten once the
  app and its service stop.
- **Choosing the theme in Settings.** The app follows the system.
- **The UI language.** English and Spanish (spec `030`); this spec and the mockup use the English text.
- **Repeat.** Neither the mockup nor the discovery notes have it. Search, left out here at first, is REQ-67.
