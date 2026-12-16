# Changelog

## 0.3.2+001 — 2026-12-17

### 白い熊 百万瞬間

Everything you can search (`0.3.1+000`):

- With nothing typed, the search field has an (i) at its right, and the strip under it ends
  in the pill “Everything you can search ›”. Both open “What can be searched”: every word the
  search knows, in sections that fold, each word with how many photos it finds. A word that
  finds nothing is dimmed, and can still be touched.
- The sections: Faces first — the named faces cut out of a photo, round, with their names and
  counts, and “All faces”; then Tags, Colours and light (each colour with a dot of its colour),
  Time of day, Animals, People and faces, Vehicles, Street and bags, Sport and play, Food and
  table, At home, Places (the countries, the most photos first, each unfolding into its towns,
  in Japanese by their Japanese names) and When (the years with photos, the months, the
  weekdays). A folded section shows a line of what is in it.
- A touch puts the word into the search; a word held shows its words in English, Japanese and
  Czech, how many photos it finds, and for an animal that “animal” finds it too, with a pill
  that searches it.
- A month is also found by its name standing alone (“leden”, besides “ledna”).
- A single Japanese character finds only that whole word: 熊 no longer finds 熊本, 本 no
  longer 日本, and 1月 no longer 11月. Two characters and more still find longer words.

Correcting the search (`0.3.2+000`):

- “Correct ›” beside “Keep as a book” and “Show in the Gallery” opens every photo a search
  found in a grid. Where the search has several words, a pill chooses the wrong one; a touch
  marks a photo with a red frame and ✕, and under each photo stands why the word found it —
  seen by the finder, in the faces, its colours, the light of the sun, when or where it was
  taken, in the file name, in what was written to it, a name or tag given to it. “Not
  “sheep” (N)” refuses the marked photos the word.
- The same correction in the Gallery's bar of marked photos while a search is shown, and in
  the strip at the foot of the viewer opened from it: “Not “sheep””.
- A refused photo loses the word in every language (“sheep”, 羊, ovce), also where it was found
  in its name, place or text, and keeps it lost when the photos are read again. Refusals are
  kept in the index and travel in Export / Import, merged by file.
- Photos that look nearly the same as a refused one lose the same word too, where the finders
  guessed it (things, animals, faces) — never colours, light or dates.
- The dots of the colour words are colours of the theme, settable on the UI page under
  “Search: colour words”.
- The strip under the search field closes by Back and by a touch anywhere outside it; the ✕ at
  the right of the field clears the words and closes it too.

The ✕ of the strip (`0.3.2+001`):

- The strip's last row has a ✕ at its right end, beside “Everything you can search ›”: it
  closes the strip, takes the focus from the field and clears the words.

## 0.3.0+001 — 2026-12-16

### 白い熊 百万瞬間

The search of the photos (`0.2.0+000`):

- The gallery has a search field: “dog, Hawaiʻi, red, smile …”. A photo is found by the
  things in it (the 80 kinds of COCO — people, animals, cars, food …), its colours (eight
  colours and grey, dark, bright), its faces (a face, a smile, eyes closed), where it was taken
  (the place, the region, the country), when (year, month, day, weekday, “2025-11”,
  “20251103”), its file name and what was written to it. Every word can be typed in English,
  Japanese or Czech; every word of the search must match. It searches whatever the gallery
  shows — every photo, an album, a directory outside the diary, a book.
- The search field on the shelf finds photos too: under it, how many photos the words find,
  with “Show in the Gallery”, which opens the gallery with that search.
- What the search needs is read from every photo in the background, newest first, after the
  other passes: the window is there at once. A line says how far it is (“Search: 4210 of
  22079 photos read so far”), with a Stop of its own that stops that reading alone until the
  next start. What was read is written down in batches as it goes, so a stop keeps it and the
  next start carries on; a search fills in as photos are read. A turned photo is read again.
- What was read is kept in the index with a version of its own, and travels in Export /
  Import: after a restore nothing needs to be read again.
- Everything is recognised on the phone — YOLOX-Nano and YuNet run by ONNX Runtime, MediaPipe's
  Face Landmarker for smiles and eyes (Android 9 and later), the places from GeoNames' table
  packed into the app. Nothing leaves the phone; the network permissions MediaPipe asks for are
  taken out. The app is now about 80 MB.
- The search came over from 白い熊 写真掃除, which no longer has it.

What a search finds stands on the shelf (`0.2.1+000`):

- The shelf's search finds books by their names and photos by what is in them. The photos
  stand on the shelf as books: one for every year of them, a year opens a shelf of its months,
  a month a shelf of its days — and a day is a book that opens the whole diary at that day,
  where the pages turn on as ever. Levels with few photos are skipped: up to twelve photos
  their days stand there at once, a single year opens at its months.
- Above them, where the shelf is (“dog › 2025 › November”, each step a way back up; Back goes
  up too), how many photos were found, “Keep as a book” and “Show in the Gallery”.
- Every word of a search becomes a chip once a space follows it; the next word narrows what
  the others found, a touch on a chip takes it away. So in the gallery too.
- “Keep as a book” puts the search on the shelf for good. A kept search holds what its words
  find now — a photo read after it was kept is in it at once. Its cover counts the photos that
  came since it was last opened (“· +5”), and inside it the years, months and days that hold
  them say so too. A kept search is renamed and removed like any book; words typed while it is
  open narrow it, and can be kept as a book of their own.
- “On a day …” on the shelf opens a calendar: the days with photos are framed, the arrows go a
  month or a year on, a touch on the month shows the years. “Open” opens the whole diary at the
  day chosen; “Keep on the shelf”, at the head of the book and among the pills at its foot, puts
  that day on the shelf as a book of its own. “On a day …” can be taken off the shelf like the
  other books the diary puts there.
- The search knows the light: from a photo's position and time the height of the sun is
  reckoned on the phone, and a photo is found by “sunrise”, “sunset”, “golden hour”, “dawn”,
  “dusk”, “daylight” and “night” — in English, Japanese and Czech (“夕日”, „západ slunce“).
  Nothing has to be read again for it.

The search is taught (`0.3.0+000`):

- “Names and tags” in the strip at the foot of the viewer: every face the search found in the
  photo is shown cut out, and is given a person's name; the whole photo is given tags (“our
  garden”, “Grandma's kitchen”). Names and tags given before stand there to be given with one
  touch.
- A name or a tag is a word the search finds the photo by, on the shelf and in the Gallery —
  in kept search books too, which hold only what was given the name or tag, never a guess.
- Searched for in the Gallery, a name or a tag also offers, under “Perhaps also”, the photos
  that look alike: the same face, the same kind of scene, the closest first. ✓ gives them the
  name or tag, ✗ teaches the search that they are not; every answer sharpens the next search.
  Faces are told apart by SFace, scenes by DINOv2, both on the phone.
- A touch on the empty search field shows the names and tags with how many photos carry each,
  and the latest searches; one touch searches.
- “Names and tags” in the settings of the shelf: rename them (two of the same name become one)
  or forget them.
- Every photo is read once more for the search, to take the fingerprints of its faces and of
  itself; the reading runs in the background as before.
- Export / Import carries the fingerprints, names and tags, merged by file like the rest of the
  index; a name stays with its face when the photo is read again.

Smaller faces, quicker naming (`0.3.0+001`):

- Faces far from the camera can be named too: every face from about 20 points wide (of the
  photo read at 1024) is given a fingerprint, up to eight in a photo. Only faces from 56
  points are read for a smile and closed eyes, and count for the word “face”.
- “Names and tags” says “not read for the search yet” of a photo that was read by an earlier
  version, rather than “no face”.
- Every photo is read once more for the search, for the smaller faces.
- “Names and tags” is a button at the head of the viewer, beside ⋮, and a pill in the
  Gallery's bar of marked photos: one photo opens its faces and tags, several are given a tag
  together.

## 0.1.5+000 — 2026-12-16

### 白い熊 百万瞬間

Move targets (`0.1.5+000`):

- A move target is a directory with a label of your choosing — the directory's own name where
  none is given. Each target is a pill that moves the marked pictures there at one touch: in
  the bar of the gallery when pictures are marked, and in the strip at the foot of the viewer,
  for a photo of the diary and a picture outside it alike.
- “Add a move target ›” stands in the same bar: the system's picker chooses the directory,
  then the label is written. “Move targets ›” in the gallery's settings lists them: change the
  label or the directory, move a target up or down, remove it — which never touches the
  directory itself. A target whose directory is missing is dimmed and says so.
- A move to a target says how many files went where, in a long message. Until the next such
  move — and after the app was closed — the head of the gallery offers “Undo the move to …”
  and “Keep it so”. A file goes back only if it is still where it was put, unchanged in size
  and time of change, and nothing has taken its old place; the others stay and are counted.
  Nothing is ever overwritten, by a move or by its undo.
- A move keeps a file's time of change.

Cleaning with 白い熊 写真掃除 (`0.1.5+000`):

- After every move, rename — one file or many — and undo, 百万瞬間 tells 写真掃除 where the
  files lie now (the broadcast `shiroikuma.shashinsoji.action.MOVED`). What 写真掃除 knew of a
  photo follows it, so that photos gone through in `DCIM/Camera` and moved to the directory of
  their year are not offered for cleaning again (写真掃除 `0.1.2+000` and later).

Fixes:

- A picture deleted in the gallery disappears at once. It used to stand there again for a
  while as “not in the diary yet”, because the system's index forgot it only later; a second
  delete then said “Not possible for: 1” (`0.1.4+007`).
- A file that is already gone when it is deleted counts as deleted (`0.1.4+007`).
- A picture moved out of the camera's directories no longer shows up at its old place for a
  while (`0.1.5+000`).

## 0.1.4+006 — 2026-12-15

### 白い熊 百万瞬間

- The pills of the strip at the foot of a book are carried to reorder, as the pills at the
  head of the shelf are: hold one, and carry it elsewhere. The order is kept; the pills of an
  open page keep their place when no page is open. The book's main pill — the rollercoaster's
  “Stay”, otherwise “Timeline” — has a thick frame, and a pill that opens something has a ›
  (`0.1.4+004`).
- When a pill has been held long enough to be carried, the phone gives a short buzz — at the
  foot of a book and at the head of the shelf alike (`0.1.4+005`).
- The gallery's three round buttons are pills with their names: “All photos”, “Albums”,
  “Directories” (`0.1.4+004`).
- The icons at the top right of the gallery say what they do when held: “Clean in 白い熊
  写真掃除”, “Shuffle”, back to the squares, “Desk” and the settings (`0.1.4+004`).
- On the desk the settings are “How the desk is shown” and offer only what changes the desk:
  photos, videos or both, and whether hidden photos are among them. Headings, order, square
  pictures and the note on two fingers stay with the squares (`0.1.4+006`).

## 0.1.4+003 — 2026-12-14

### 白い熊 百万瞬間

Names of files (`0.1.2+000`):

- The gallery proposes better names for files: `20261214_111301.jpg` — the day and the time,
  and the file's own ending. A boxed line above the squares says how many files of what is
  shown can be renamed; "Show" lists them in place of the squares, each with its picture, its
  name — dim — and the name it would be given, and a tick. All are ticked at first.
- A name that holds its date in another way is rewritten from that date: the camera's `IMG_`
  and `VID_` lose their prefix, and the common other forms (`2026-12-14 11.13.01`,
  `signal-2026-12-14-111301`, `photo_2026-12-14_11-13-01`, thousandths behind the time) are
  read too. What follows the date stays (`IMG_20261214_111301_1.jpg` → `20261214_111301_1.jpg`).
- A name that holds no date is given the moment the photo was taken, as the photo itself
  says it. A photo that does not say when it was taken is not proposed a name. A name of
  Google's camera (`PXL_`) holds Greenwich's time and goes by the photo's own.
- Two files are never proposed one name: the later one is given a number.
- "Rename" renames the ticked files, a few hundred at a time, and the line says how far it
  is; a photo of the diary stays the same photo. "Ignore" never proposes the ticked files
  again. "Not in this directory" chooses directories in which nothing is proposed any more.
- Screenshots are left as they are.
- While files are renamed, a dialog shows how far it is, file by file: a ring that fills,
  with a light going round it and the picture of the file it is at in its middle, the count,
  and the old and the new name; at the end a mark, and what came of it (`0.1.2+001`).
- "How names are proposed", from the list and from "How the gallery is shown", sets all of
  it: either kind of proposal on or off; dates in another form rewritten, only `IMG_` and
  `VID_`, or left alone; photos with no time of their own never proposed, proposed unticked
  or ticked; the number written `_1`, `-1` or `(1)`; what follows the date kept or dropped;
  screenshots; whether "Not in this directory" holds for names with a date and for the
  directories below. The directories and files that were set aside are listed there and can
  be proposed again.

New pictures in the gallery (`0.1.3+000`):

- The gallery looks at what it shows whenever it is entered, and again whenever the app is
  in front after it was away: "All photos" and every album at the system's index, a
  directory outside the diary at the directory itself. What is shown stays in place and
  changes only where something else was found.
- Pictures that are not in the diary yet stand among the diary's own, in "All photos" and
  in the album of their directory, marked with a dot in the accent colour. They are opened,
  marked, renamed, moved and deleted as the pictures of a directory outside the diary are.
- New is what was neither taken in nor left out on the selection screen. A picture that was
  left out there stays in the gallery, without a mark, and is not offered again.
- A boxed line under the one of the names says how many new ones there are — in "All
  photos", in an album and in a directory outside the diary — with two pills: "Import into
  the diary" opens the selection screen with them, all ticked; "Clean in 白い熊 写真掃除" hands
  their directory over, opened at the newest of them.
- The selection screen, opened from there, has three parts: the new pictures, ticked; the
  pictures of the same directory that are in the diary already, dim, with a mark and not to
  be ticked; and those that were left out before, unticked, with a mark of their own, which
  a tap ticks after all. "Tick everything that is not in the diary" ticks the new ones and
  those left out before.
- The gallery has a third round button, "Directories": the directories outside the diary
  stand on a page of their own, and "Albums" holds the albums of the diary alone.
- A photo whose file is gone leaves the diary at that look, as at a start.
- A picture outside the diary keeps its number while the app lives, however often its
  directory is read again: what was marked stays marked.

New pictures from the shelf (`0.1.3+001`):

- The selection screen no longer opens at a start. Where new pictures were found — at a
  start, and whenever the app is in front again — a boxed line on the shelf says how many,
  and "See in the gallery" leads to them, at the head of "All photos".
- The box of the new pictures in the gallery has a third pill, first in the row: "Fix the
  names" renames the new pictures at one touch, to what the list of names proposes for them.
  The pills stand in the order they are gone through: the names, 白い熊 写真掃除, the diary.
- "Look for new camera photos" in the shelf's menu opens the selection screen as before.

The run of new names (`0.1.3+002`):

- Repaired: the dialog of a run of new names could stay for ever at "54 of 54" where the
  system's index answered late; the files had been renamed, but the app had to be closed.
- "Fix the names" in the box of the new pictures no longer renames at once: it opens the
  list of names with the new pictures alone, all ticked, so that some can be unticked.
  "Rename" in the list renames at that touch, without a second question.
- The dialog has "Cancel": the run ends after the file it is at, and what was renamed stays
  renamed. The dialog says what the wait is for — the system is told of each new name — and
  the last picture stays in the ring; at the end the mark stands over it.

The selection screen and the names inside (`0.1.3+003`):

- Opened from the gallery, the selection screen has a red "Cancel" in place of "Later": it
  is left, and nothing is changed.
- The names inside follow the app's name, 百万瞬間 — hyakumanshunkan: a backup is
  `shiroikuma-hyakumanshunkan_<stamp>.zip` and calls itself `shiroikuma-hyakumanshunkan-backup`;
  the app's own state lies in the preferences file `shiroikuma_hyakumanshunkan`, to which what
  was kept under the former name is carried over at the first start; saved pages, PDFs and
  diagnostic files begin with `hyakumanshunkan`. Backups under the former name are still
  listed and restored.
- What Android ties to an installation is asked for by itself when it is needed: the
  permission to read photos whenever the diary holds photos and it is missing, once per
  start; and a directory outside the diary whose grant is missing — as after a diary was
  restored into a new installation — when it is entered, with the system's picker opened at
  that directory.

The app's new name (`0.1.4+000`):

- The app is `shiroikuma.hyakumanshunkan` now, after its name 百万瞬間 — hyakumanshunkan; it
  was `shiroikuma.hyakuman`. To Android it is another app, which stands beside the former
  one and begins with an empty diary: the diary is carried over by "Export" in the former
  app (`0.1.3+003`) and "Import" in this one.
- The APK is `shiroikuma-hyakumanshunkan_<version>_arm64-v8a.apk`, the repository
  `ShiroiKuma0/shiroikuma-hyakumanshunkan`.

What the icons of the shelf do (`0.1.4+001`):

- Holding one of the icons at the head of the shelf — gallery, desk, views of the diary, new
  book, take in photos — opens a dialog that says what it does. The cog is the exception:
  held, it opens the UI page.

Pills at the head of the shelf (`0.1.4+002`):

- The round icons at the head of the shelf are pills, each with its icon in a colour of its
  own and its name; the cog is "Settings". They stand under the app's name, in as many rows
  as the width needs.
- A pill that is held and carried is put where it is let go, the others making room; the
  order is kept and travels in Export / Import. Held and let go, a pill still says what it
  does, and the cog opens the UI page.

The cog and shorter names (`0.1.4+003`):

- The cog is a round icon again, at the right of the app's name; it is no pill and is not
  carried about. Tapped or held, it opens the UI page.
- The pills "Views of the diary" and "Take in photos" are "Views" and "Add photos".

## 0.1.1+023 — 2026-12-13

### 白い熊 百万瞬間

The gallery (`0.1.1+015`):

- A gallery of every photo in the diary, opened by an icon of its own at the head of the
  shelf, first among the icons: squares under the headings of their days — the two newest
  called "Today" and "Yesterday" — with the number of photos and videos at the head.
- Two fingers make the squares larger and smaller; the size is kept. While the list moves, a
  handle at the right edge is dragged through all of it and shows the month it is at.
- "All photos" and "Albums": an album is a directory the photos lie in, shown by its newest
  photo, its name and its count; a tap opens it as a gallery of its own.
- "How the gallery is shown": headings by day, month, year or none; newest or oldest first;
  photos and videos, photos only or videos only; whether a photo fills its square or is whole
  in it; and whether the photos hidden from the pages are shown — dimmed and marked — or not.
  A tap on a heading shuts and opens what stands under it.
- A photo opened from the gallery is looked at in the viewer, which goes through what the
  gallery shows, in its order.
- "Photos and journeys" has the same squares: two fingers change their size there too, and
  the handle goes through its list.

The desk (`0.1.1+016`):

- The desk: the photos of a source shuffled and laid out as a ground of large and small
  pictures. A tap on one lays it on top, loose, in an edge, at a size and a tilt of its own;
  the ground steps back under loose pictures.
- A loose picture is dragged anywhere, also partly off the screen; turned by a corner, made
  larger or smaller by an edge, or both with two fingers. Flicked, it flies off, and another
  picture of the source flies in from the other side, the same way — none twice before all
  have come.
- A second tap soon after the first opens a loose picture in the viewer; a finger that rests
  on it shows its menu ("View", "Put away", and "Import into the diary" for a picture from
  outside the diary). The back button puts the uppermost picture away.
- "Shuffle" at the head clears the desk and deals the ground anew. The desk begins empty
  whenever it is opened.
- It opens by an icon of its own at the head of the shelf, over what the gallery last showed,
  and by an icon at the head of the gallery, which changes between squares and desk.
- The colours of a loose picture's edge and of the shade over the ground are on the UI page,
  under "Viewer". The edge is yellow, and white in the white looks (`0.1.1+017`).
- An edge is caught more easily (`0.1.1+017`): the band along the edges that resizes and
  turns is wider, and reaches a little outside the picture.
- A corner resizes as well as turns (`0.1.1+018`): dragged away from the middle or towards
  it, the picture grows or shrinks; dragged around it, it turns.

Directories outside the diary (`0.1.1+016`):

- "Albums" lists, below the albums of the diary, the directories added by hand: read where
  they lie, with what lies below them, and shown in the gallery and on the desk only. Nothing
  of them is in the diary, on a page or in a journey.
- Each of them has a pill of its own at the head of the gallery, beside "All photos" and
  "Albums" (`0.1.1+019`): a tap shows it, as squares or on the desk, whichever is open.
- The pills at the head (`0.1.1+021`): "All photos" and "Albums" are round buttons that stand
  first and stay; after a line come the pills of the sources, which are pushed to the side
  where they are many. A pill held and let go shows its menu — "Rename" and "Remove the
  pill", which leaves the directory in the list; held and carried, it is put somewhere else
  in the row. The list under "Albums" follows the pills' order.
- "Pill at the head", in the long-touch menu of a directory outside the diary and of an album
  of the diary, gives it a pill or takes it away. "Rename" there and on the pill gives the
  source a name of the gallery's own; the directory on the storage keeps its name.
- A long touch on such a directory: "With subdirectories", "Import into the diary" — the
  diary's own choosing of what is taken in —, "Read again" and "Remove from the list".
- A long touch on a picture in such a directory marks it; the marked ones are imported into
  the diary by a pill at the head. The viewer offers the same for the one picture.
- A long touch on an album of the diary: "With subdirectories".
- The strip at the foot of a book has "Gallery" and "Desk", which show the book's photos.

Files (`0.1.1+022`):

- "Rename the file", "Move", "Copy" and "Delete the file from the phone" for the diary's
  photos and for pictures outside it alike, beside "Information" and "Share": in the menu of
  a loose picture on the desk, in the viewer's strip at the foot, and as pills at the head of
  the squares for the pictures that are marked there. Rename and information are for one
  picture; the others work on all that are marked.
- A long touch marks a picture in every source now, not only in a directory outside the
  diary.
- A photo of the diary that is renamed or moved stays the same photo: its notes, its journeys
  and the pages remembered with it stay with it.
- Where to is asked by the system's directory picker. A file whose name is taken at the new
  place is called "name (2)".
- The files are reached by their paths, for which the app asks once for the permission to
  manage all files, in the system's settings. The app still has no permission to use the
  network.
- "Share" hands several pictures to another app at once.
- "Put away" on the desk is called "Take off the desk".

白い熊 写真掃除 (`0.1.1+023`):

- "Clean in 白い熊 写真掃除" hands a directory over to that app, which opens at its bundles: for
  an album of the diary and for a directory outside it — as a button at the head of the
  gallery, in the long-touch menu of the directory under "Albums" and of its pill. The
  directory goes with its "With subdirectories" as it is set here.
- In the viewer's strip the same hands over the directory of the photo shown, to be opened at
  the bundle that photo is in.
- The entry is there only where 白い熊 写真掃除 is installed. Back from it, the directories are
  read anew, and photos of the diary whose files were put away leave the diary, as at a start.

The viewer (`0.1.1+015`):

- A video plays in the viewer, where it stands: a tap halts it and lets it go on, the line at
  the foot shows how far it is and is dragged to another moment. A video that cannot be
  played there is handed to another app, as before.
- "Information and comment" also says what the file itself holds: the camera, the exposure
  (aperture, time, ISO, focal length), the length of a video, the size of the file, and the
  place — the nearest town from the app's own table, and the coordinates.

## 0.1.1+014 — 2026-12-13

### 白い熊 百万瞬間

The bookshelf (`0.1.1+007`):

- A search field at the head of the shelf: while something is written in it, only the books
  called so stand there. A journey is found by the name it was given, by its places — also as
  the world writes them — and by its dates. What was written stays while a book is open.
- A book held and carried is put somewhere else on the shelves: the others make room where it
  would stand, and at the head and the foot of the screen the shelves move on under it. Every
  book can be moved, the diary's own and the journeys too; a book that comes later stands
  behind the one it follows by itself. Held and let go where it stands, a book shows its menu
  as before. The order travels in Export / Import.
- "Put the books back in their own order", on the UI page's "Bookshelf" (`0.1.1+008`): the
  books moved by hand stand again where they stand by themselves.

The cover and the page (`0.1.1+009`, right since `0.1.1+010`):

- The rollercoaster sets out from the photo on its cover: it opens at the page of that
  photo's day, which is the first of its ride. It opened at its title page, and the ride
  began somewhere else.
- The photo on the cover of "Rollercoaster", "On this day" and "Surprise" is on the page the
  book opens at, as if it were pinned there. It was one of the day's photos, which the page
  might not have drawn.

How a book is read (`0.1.1+007`):

- "How this book is read", in the strip at the foot of a book, is there for every book but
  "All" and the remembered pages — the diary's own books and the journeys too, not only the
  books made by hand.
- It sets "Photos on a page" for the one book as well, beside what a page holds and the order.
- A journey of one day shows every photo of the day, page after page from morning to night
  ("No period", oldest first), until it is set otherwise there.
- Read otherwise, an open book stays at the photos it lay open at.

Journeys (`0.1.1+007`):

- Two days away, one after the other, are two journeys where home was come back to between
  them: where the first day ended with a photo taken at home or the second began with one,
  and where home lies on the way from the one place to the other, both within 350 km of it —
  a visit to the east on one day and one to the west on the next.
- In the home country another place is another journey (`0.1.1+008`): two days are parted
  where the second begins more than 30 km from where the first ended. Abroad, a journey still
  goes from town to town.
- What is parted so is a journey however few its photos (`0.1.1+008`); a lone day away still
  needs eight.
- "Journeys abroad only", a switch of the UI page's "Bookshelf" (`0.1.1+008`): journeys within
  the home country get no book.

Photos and journeys (`0.1.1+011`):

- "Photos and journeys", among the views of the shelf: every photo of the diary as small
  squares, newest first, under its year — shut until it is tapped — and its month. A tap shows
  the photo.
- "Select start" and "Select end" mark two photos, in either order; while one of them is
  chosen, every tap marks that end anew. The photos between the two are marked, and "Add to
  journey" puts exactly those into a journey (photos, not whole days, since `0.1.1+012`): one
  of the diary's or one made by hand — the nearest are offered first, with their dates — or
  a new one, with a name where one is written.
- A journey made by hand holds the photos that were put into it and nothing else; it stands
  among the journeys on the shelf, is always a journey of its own, and is renamed, taken off
  the shelf or deleted from its menu there. A journey of the diary's keeps its days and gains
  the photos.
- "Unmark selection" forgets both ends (`0.1.1+014`).
- The headings of years and months are written in the colour of the app's lists
  (`0.1.1+014`): in a page's colour they were black on black wherever the pages are white.
- "Only photos in no journey", on at first, leaves out what is in a journey already; photos
  that are left out are not added.
- "Undo what was added to journeys by hand", on the UI page's "Bookshelf".
- What was added travels in Export / Import.

Journeys go from photo to photo (`0.1.1+013`):

- A journey the diary found lasts from its first photo taken away from home to its last, and
  holds the photos between them — no longer the whole of its first and last day. The morning
  at home before setting out and the evening after coming back are not part of it.
- "Take out of this journey", among what is done with a photo in a journey's book: the photo
  leaves the journey and stays in the diary. It is among the photos in no journey again, and
  can be put into a journey as before.

"On this day" (`0.1.1+007`):

- The day it opens at and its cover are told by the date alone: they stay as they are until
  midnight, however often a book is opened or the app is come back to. They were drawn anew
  with every book that was opened.
- A year that has photos on the very date comes before a year that only has an earlier day.

## 0.1.1+006 — 2026-12-13

### 白い熊 百万瞬間

Journeys go by their places (`0.1.1+000`):

- A journey is called by where its photos were taken: one town where most of them are from
  ("Vienna"), two or three towns in the order they were come to ("Salzburg · Vienna"), the
  country where there are more ("Austria"), or up to three countries ("Austria · Italy"). A
  journey in the home country always goes by its towns. The dates stand below, on the cover and
  on the book's first page.
- The names are in the app's language: countries as the system calls them, towns in Japanese or
  Czech where the table has such a name, otherwise as the world writes them.
- A journey whose photos carry no coordinates goes by its dates as before. A name given by
  hand comes first; emptied, the journey goes by its places again.
- The places come from a table of 64 763 towns of 5 000 inhabitants and more that is part of
  the app (GeoNames, CC BY 4.0). Nothing is looked up on the network, and the app still has no
  permission to use it. "About" names GeoNames as the source (`0.1.1+001`).
- A PDF made from a journey's book carries the journey's name in its file name.
- The search finds journeys by their names and opens their books.
- A journey's book opened again before the shelf was seen finds its name by itself
  (`0.1.1+001`).

The bookshelf:

- A book's title is shown in full (`0.1.1+001`, right since `0.1.1+002`): where it is long the
  letters are smaller, and where it is longer still it takes two lines of small letters, in the
  room of the one large line. The line below the title is smaller too.
- The shelf answers to two fingers (`0.1.1+005`, smooth since `0.1.1+006`): moved apart, the
  books grow, moved together they shrink, as far as the fingers go. A book moves to another
  shelf only when its shelf has no room for it any more, or has room for one more. What the
  fingers leave is "Cover width" of the UI page, which is now the width a cover really has.
- Less empty wall above the top shelf (`0.1.1+005`).
- The book "Any day" is called "Surprise" (`0.1.1+003`) — 「お楽しみ」, „Překvapení“.
- "On this day" in a diary without an earlier year no longer opens at the day "Surprise" drew
  (`0.1.1+004`): it opens at this year's date, or the last day before it that has photos, and
  stays there.

Fonts:

- The font of the pages and covers, until one is chosen on the UI page (`0.1.1+002`): a sans
  serif in English and Czech, Minchō in Japanese. It was a serif in every language.

## 0.1.0+004 — 2026-12-12

### 白い熊 百万瞬間

The diary chooses the day, and new ways to look at it (`0.1.0+000`):

- "On this day", a book that is always on the shelf: it opens the whole diary at today's date
  in an earlier year, one of them by chance. Its cover shows a photo of the day it will open
  at, and the date.
- The book that holds today's date in every year, a page for each, is now called "On this day,
  year by year".
- Both are there on every day (`0.1.0+001`): a year without photos on today's date gives the
  last day before it that has some — this year too, so the book no longer waits for today's
  first photo.
- "Any day": opens the whole diary at a day drawn by chance, shown on its cover.
- "Rollercoaster": the whole diary with its pages in an order drawn by chance — every swipe
  forward goes to another day, a swipe back to where one came from, and no day comes twice.
  "Stay here" in the book's strip goes on from the open day in the ordinary order.
- "Remembered pages": the pages whose layout was remembered, from every book, as one book.
- Every sticky note that is on photos has its book by itself, unless one was made of it by hand.
- "Journeys": a book for every run of days away from home. A photo counts as taken away when
  it lies further from home than a set distance, or — without coordinates — when its clock was
  set to another time zone than home's. Home is Prague until it is set on the UI page.
- A journey can be given a name by holding its book: "Rename". Its cover then shows the name
  with the dates below; left empty, it goes by its dates again (`0.1.0+004`).
- Each of these books can be taken off the shelf by holding it; the UI page's "Bookshelf" has
  a switch for every kind, and puts the ones taken off singly back.
- Where a photo was taken and what its clock was set to are read from the photo once and kept
  in the index (`diary.db` version 10). The coordinates of photos in the system's index are
  hidden by Android until the app is allowed to read them. The app asks for that once at a
  start — with the photos themselves at the first start — and the UI page can ask again; when
  it is allowed, the photos that gave no coordinates are read again (`0.1.0+002`).
- The pill that reads the places says that it is reading and how many photos have coordinates,
  and its row says whether Android allows them: where Android grants them together with the
  photos, nothing is asked and the pill seemed to do nothing (`0.1.0+003`).
- "Timeline": the months of the diary as bars of how many photos they hold, with the sticky
  notes on them as dots; a tap on a month shows its days, a tap on a day goes to it.
- "Calendar": month after month as a grid of days, a photo in every day that has some.
- "Years side by side": one date in every year that has photos on it, a photo for each year.
- The three views open from the shelf, where they look at the whole diary, and from a book's
  strip, where they look at that book and turn it to the day. They take the place of "Go to a
  date".
- "Search the notes", on the shelf: finds what was written by hand — the notes of pages and
  the comments of photos — and opens the diary at the day.

## 0.0.1+001 — 2026-12-12

### 白い熊 百万瞬間

- The caption of a page no longer cuts its words: a long month or weekday ("listopad 2026")
  makes the letters smaller until the widest line fits. The letters are measured in the style
  they are written in, letter spacing included, on the page and in the page picture alike
  (first in `0.0.0+019`, completed in `0.0.1+001`).
- "Shown on a page", first under "Pages" on the UI page: a switch each for the month heading,
  the day, the weekday, the month, the year, the time, the photo count and the note of the
  page. All are on at first; the preview and the page pictures follow them, and the search
  finds them (`0.0.0+019`).
- The month over a page is its name, large, with the year beside it — "Prosinec 2026". The
  large number before it ("12 Prosinec") read as the twelfth day. Japanese keeps the number,
  "12月" (`0.0.1+001`).
- The version is `0.0.1`; its first build, `0.0.1+000`, was `0.0.0+019` under the new number.

## 0.0.0+018 — 2026-12-12

### 白い熊 百万瞬間

- A search field stands at the head of the UI page, above the chip index, with a magnifier at
  its left and a ✕ that empties it. It finds section headings, rows, their descriptions and the
  names of their options, in Japanese, English and Czech at once, whatever language is set;
  case and accents do not matter, and several words must all occur.
- The hits are listed under the field, each a pill reading "Section › Item" with the section's
  icon; where the words were found in another language or in a description, that text stands
  beneath. Headings come first, then rows found by their label, then the rest.
- A tap on a hit closes the keyboard and the list, unfolds the section, goes to the item and
  lets it flash in the accent colour for about three seconds. The words stay in the field, and
  a tap on the field brings the hits back.

## 0.0.0+017 — 2026-12-12

### 白い熊 百万瞬間

Stage 1 of the plan — the shell and the diary (`0.0.0+000`, 2026-12-12):

- A new app, written from scratch: a photo diary in the manner of Sony's “million moments”.
- The bookshelf with the book “All”: its cover shows the newest photo and the number of photos.
- Finding photos: at every start the camera directory (DCIM) is looked through, and when photos
  are found that were never offered, the selection screen opens with all of them ticked — all,
  none or some can be taken in. By hand at any time: the camera directory again, or a directory
  picked with the system's picker, with those below it. Photos are indexed where they lie and
  never copied. Photos whose files are gone leave the diary.
- Screenshots are left out, and directories under DCIM can be switched off one by one.
- The photo's own EXIF time is read in the background, so that a photo sits on the day and hour
  of the place where it was taken; its progress shows at the foot of the bookshelf.
- The book: one page per day by default (or per week, or no period), newest or oldest first, up
  to 5 photos on a page (1–9), the day beginning at midnight (0:00–12:00). The photos of a page
  are picked by chance and laid out by a random tree of splits, new at every start of the app; a
  month heading stands where a month begins, and every page carries a caption with weekday, date
  and hours, in the app's language and on the 24-hour clock.
- Pages turn with the curl of paper (PageCurl 1.5.1, vendored, with its shadow paint repaired
  for the present Compose) and a page-turn sound synthesised for the app; a switch selects a
  plain slide, another silences the sound.
- A tap on a photo opens the viewer: every photo of the book in its order, from the tapped one,
  with pinch and double-tap enlargement.
- The black-yellow look in full: the UI page “白い熊 百万瞬間 UI” with its chip index, folding
  sections, About block, App language, colour roles for every item (pages, bookshelf, selection
  marks, viewer among them), a settable page font, Export / Import, and Diagnostics with the
  index trace behind a switch that is off by default.
- English, Japanese and Czech, complete.
- The launcher icon: the dog of the original icon traced in yellow on black, the tiles as a grid.

After 白い熊's first look (`0.0.0+001`, 2026-12-12):

- The bookshelf is a bookshelf: shelves down the whole screen, the books standing on them, and
  the book “All” there before the first photo too. Shelf colour and thickness are settable.
- A book opens at its opening page — its name large, the number of photos, one photo — and the
  day pages follow it.
- The dates are larger: the day as a large number with the weekday and the month beside it, and
  the caption gets more of the page.
- Paper: “White with black writing” beside “Black with yellow writing”, on the UI page under
  “Pages”; it sets the roles of the pages and of the bookshelf together.
- The pages beside the open one are read before they are turned to, so they no longer come
  empty; a picture of another size that is in memory is shown until the right one is read.
- The camera pill is gone from the empty bookshelf, and the search of the camera directory no
  longer carries a camera icon. At the very first start the permission to read photos is asked
  for, so that the diary fills itself.

`0.0.0+002` (2026-12-12):

- A photo is recognised by its file — directory and name — and no longer by its address, so a
  photo taken in through the directory picker is not offered again when the camera directory is
  looked through, and no file gets into the diary twice. Photos taken in through the picker are
  given the system index's address and measures when the index knows them; a file that is in the
  diary twice is in it once afterwards.
- Japanese: 「後で」 instead of 「あとで」.

`0.0.0+003` (2026-12-12):

- The bookshelf is drawn as one: a wall of boards with their seams, shelves with thickness,
  grain and a lit front edge on brackets, and what they and the books throw on the wall — a
  shadow on the white wall, a glow on the black one. White paper gives a pale wall with wooden
  shelves on steel brackets and black books with white names. Two books on a shelf at least;
  every part is a colour role.
- A page turns on any swipe, wherever it begins and however short it is.
- Pictures are read exactly as large as they are shown and no larger. Before, a camera photo
  could be read nearly whole, the picture memory overflowed, and pictures on the pages gave way
  to empty frames and came back. A picture that cannot be read at its size is read at half.
- The back of a turning page is black (white on white paper), and an unread picture's place is
  nearly black instead of olive.
- Japanese: common words in kanji (全て, 度, 毎, 他, 時, 下さい, 出来ます, 無し, 直ぐに).

`0.0.0+004` (2026-12-12):

- The launcher icon's dog is traced from the original icon itself, by its colourlessness against
  the green tiles, which gives a smoother outline than the trace from a screenshot.
- Diagnostics, by the rules of the other apps: while a recording is on, a notice says so and
  offers “Mark” (a numbered line in the recording) and “Turn all off”; switching a recording on
  writes which build recorded; a day's file stops growing at 64 MB.
- The “Select all” row of the selection screen has its icon.
- The unused library `lifecycle-service` is gone from the build.

Stage 2 of the plan — menus and gestures (`0.0.0+005`, 2026-12-12):

- Holding a photo on a page opens one menu in two groups. Photo: view, rotate (a quarter turn,
  kept in the diary, the file untouched), information and comment, set as cover, adjust the crop
  (the point that stays in sight), hide from pages, pin to its page, share, remove from the
  diary, delete the file from the phone (asked twice: by the app, then by the system). Page:
  share as a picture, save as a picture, shuffle.
- A saved or shared page is drawn once more from the original photos, 4000 pixels on its longer
  side, and saved to `Pictures/百万瞬間`; the directory's name is a setting.
- A swipe up in the book brings its menu: go to a month, the page's actions, looking for
  photos, the diary's settings, the gestures, back to the bookshelf.
- The gesture guide is shown when a book is opened for the first time and from the menu.
- The viewer has the photo's menu too, and shows hidden photos (marked) so that they can be
  brought back, and a photo's comment.
- A page falls over more slowly, in 0.8 s, and the time is a setting (0.2–3 s).

Strips instead of a menu, and the first of the sticky notes (`0.0.0+006`, 2026-12-12):

- A swipe up slides the page up and lays a strip of pills bare at its foot: go to a month,
  share, save and shuffle the page, looking for photos, settings, gestures, bookshelf. A swipe
  down slides it back. The pop-up menu of +005 is gone.
- A swipe down slides the page down and lays the sixteen sticky notes bare at its head: tap a
  note, then tap photos to put it on them or take it off. A photo shows its notes in a corner.
  The sixteen colours are roles on the UI page.
- The viewer has both strips too: the photo's actions at the foot, its notes at the head.
- Holding a photo now works: only the open page takes touches (the paper curl keeps the
  neighbouring pages lying over it, unseen), and the curl no longer swallows the touch.
  Holding the caption brings the page's own menu.

`0.0.0+007` (2026-12-12): holding a photo in the viewer opens the photo's menu there too.

`0.0.0+008` (2026-12-12): holding the three dots in the viewer opens the UI page.

Following strips, remembered pages, note names and further books (`0.0.0+009`, 2026-12-12):

- The strips follow the finger: the page moves with it from the first moment and settles when
  it is let go — open after a third of the way or a flick, shut otherwise.
- "Remember this layout", in the strip at the foot and in the long-press menu: any number per
  page. Each shows small at the foot of its page; a tap shows it exactly as it was seen, laid
  out at the size of the screen it was seen on and fitted whole into the present one, with bars
  where the shapes differ. It can be forgotten there.
- The sixteen sticky notes can be named on the UI page; a named note carries its name.
- Further books on the bookshelf, made from a sticky note, from a directory or from a range of
  dates. Holding one renames or deletes it. "Set as cover" works for the open book; the viewer
  browses the photos of the open book.

`0.0.0+010` (2026-12-12): every page is picked and laid out anew whenever a book is opened and
whenever the app is come back to — not only at a start of its process. Coming back from a share
sheet, the system's delete question or the directory picker keeps the pages as they were.

The gaps of stages 3 and 4, and stage 5 — diary extras (`0.0.0+011`, 2026-12-12):

- A book made by hand can have a period and an order of its own ("How this book is read" in
  the strip at the foot); left alone, it follows the diary.
- The range of dates of a new book is picked from a calendar.
- Export / Import has a fourth part, the diary's index: the photos' entries, sticky notes,
  comments, books, remembered layouts and page notes. The photos themselves are never in it.
- "On this day": a book that stands on the shelf by itself on days that have photos of the
  same date in any year.
- A page can carry a note, written from the strip or the long-press menu; it stands in the
  caption and in the saved picture.
- Slideshow: the pages turn by themselves, a setting says how long each stays (5 s); the
  screen stays on, and the first touch stops it.
- Videos are found and taken in beside the photos (a switch under "Finding photos"), shown as
  a still with a play mark; in the viewer the mark hands the video to an app that plays it.

Stage 6 of the plan — heavy extras (`0.0.0+012`, 2026-12-12):

- Faces and what stands out are kept in frame. Every photo is looked at once, on the phone:
  the system's own face finder (`android.media.FaceDetector`, chosen by 白い熊) first, else
  skin tones, detail and colour after the idea of smartcrop, in code of our own. The point
  found is where the photo is cropped about; a point set by hand is never touched. A switch
  under "Diary" turns it off.
- A home-screen widget: one photo with its date — of today's date in some year where there is
  one — new every hour and at every start; a tap opens the app.
- Pages as a PDF, from the strip at the foot: this month, this year, or from the open page on;
  at most 150 pages in one file, each drawn as a picture.

All six stages of the plan are in.

After the stages — gaps closed (`0.0.0+013`, 2026-12-12):

- Holding a photo slides up the strip at the foot with what is done with the photo and with
  its page; the pop-up lists are gone, in the book and in the viewer (whose ⋮ opens the strip).
- Remembered layouts keep the shapes they were saved with: a photo that has left the diary
  leaves its place empty instead of changing the page. Those that do not fit at the foot of
  the page stand behind a "+n" tile that opens them all.
- The date jump opens a month into its days. A tap on a page's caption opens its note.
- The slideshow's first touch stops it and still does what it would do otherwise.
- A PDF of more than 150 pages is written as several files into a directory that is chosen;
  "The whole book" is offered. A file that was begun and not finished is taken away.
- A saved picture shows the page's note on two lines, as the page does.
- The widget cuts its photo to its own shape about the point that was found.
- A video is moved to the time zone of a photo taken within twelve hours of it.
- A point set by hand turns with the photo.
- Restoring the index merges instead of replacing: photos are matched by their file, new ones
  are added, notes, books, remembered pages and page notes are carried over to the photos that
  are here. It runs off the main thread. A photo whose address has changed gets its new one
  at the next look through the camera.
- Diagnostics: a second recording, the work trace (faces, widget, PDF, page pictures, backup),
  behind its own switch; the purge warning lists every day with its hours; "Mark" answers in
  the app's own toast while the app is in front; a warning stands on the page while the notice
  is not allowed.
- Theme, after a rule-by-rule comparison with the skill: texts built outside a screen follow a
  change of language at once; explained sliders are ruled rows with a bold label; roles for
  the cursor and the selection handles; the press answers in the accent at 30 %; the two
  pinned languages no longer scroll away; every pill of the strips has its icon in a role.
- Unit tests for books, remembered pages and the merge of an index; a README.

Decisions after the comparison with the theme (`0.0.0+014`, 2026-12-12):

- The sixteen sticky notes have new default colours that stay apart for 白い熊's eye: no violet
  and no magenta, two blues only (a neon light one and a deep one), a heavy green, the rest told
  apart by lightness. A colour already set on the UI page is not touched.
- The categories of Export / Import carry selection marks instead of switches.
- A button that is an icon alone (the bars of bookshelf, viewer and UI page, the reset of a
  slider, the removal of a font) has the thin round frame of a pill.
- The widget's date is written into the picture, in the page's own font and at a size of its
  own that is set on the UI page ("Widget: size of the date").
- Lists of choices in dialogs — period, order, kinds of book, directories, months and days —
  have an icon on every pill.

Dates of several sizes (`0.0.0+015`, 2026-12-12):

- As in the original, the date is not equally large on every page: by the page's seed, about
  half of the pages give the caption a strip, the others a larger part of the page, and the
  letters now fill the room they have instead of stopping at the set size — up to 2.6 times.
  The saved picture and the PDF follow. Pages remembered by earlier builds stay as saved.
- A long press on the cog of the bookshelf opens the UI page, as a tap does.

Heading and time as in the original (`0.0.0+016`, 2026-12-12):

- The month's heading stands at the head of a page where a month begins and, by the page's
  seed, on about one page in four besides.
- A page that shows one photo says when that photo was taken, beside its date, instead of the
  span of the day's hours below it.

Small gaps closed (`0.0.0+017`, 2026-12-12):

- "Look", first in the UI page's "Foundation": black with yellow writing, white pages and
  bookshelf with the rest black, or white everywhere with black writing. The third sets every
  role of the theme's own colours to its counterpart on white; the colours that tell things
  apart (icons, sticky notes) stay, and a colour set by hand is left alone both ways.
- On a page of a day the hours stand beside the date, under weekday and month — the one
  photo's time, or from when to when — no longer on a line below.
- A video finds its time zone from the nearest photo within three days, and from photos read
  in earlier passes too: the shift of the photos' clocks is kept per hour (table `zones`).
- A page remembered by an early build gets the shapes of its photos written down while all of
  them are still here, so that it keeps its layout when one of them leaves later.
- The work trace also says when the look for faces had nothing to do or was stopped, and what
  became of a font that was imported.
