# 白い熊 百万瞬間 — shiroikuma-hyakumanshunkan

## What this is

An own Android app, not a fork: a photo diary in the manner of Sony's abandoned “million moments”,
in the black-yellow look. It shows the phone's photos as a book — one page per day, a few of the
day's photos picked and laid out by chance, new at every start of the app.

- Label `白い熊 百万瞬間`, UI page `白い熊 百万瞬間 UI`, app ID and namespace `shiroikuma.hyakumanshunkan`.
- Kotlin, Jetpack Compose, one `:app` module, `minSdk 26`. No Fossify commons.
- Licence GPL-3.0-or-later. The page curl is PageCurl 1.5.1 (Apache-2.0), vendored in
  `app/src/main/java/eu/wewox/pagecurl` and repaired there.
- Japanese, English and Czech, all complete in every build: every string added or reworded gets
  its Japanese and its Czech in the same change, and the key sets of `values`, `values-ja` and
  `values-cs` are compared before a build is called done. Czech: vykání in messages, the
  infinitive on buttons, „…“ quotation marks, „adresář“ and never „složka“.

The plan, with every decision 白い熊 took, is
`~/.claude/plans/dynamic-beaming-rabin-of-a9b2d54f-4e44-4285-abda-b6bf80828fa5.md`. Read it before
starting a stage. Its six stages are all in; `CHANGELOG-shiroikuma.md` says what each build brought.

## Repository

- Own project: branch `main` only, no upstream, no mirror branch.
- Sync, commit and release are the global skills “up”, “c”, “p”, with the sheet
  `~/.claude/skills/up/repos/shiroikuma-hyakumanshunkan.md`. “up” has nothing to do here.
- Never commit or push unless 白い熊 says so. The GitHub repository
  `ShiroiKuma0/shiroikuma-hyakumanshunkan` is created at the first “/c”.

## Version and build

- `gradle.properties` holds `APP_VERSION` (ours; it changes only when 白い熊 authorises it, never
  with a stage of the plan — every build up to and including the first release is `0.0.0`),
  `BUILD_NUMBER` (the `+NNN`, back to 0 whenever `APP_VERSION` rises) and `FORK_VERSION_CODE` (a
  plain number, one higher per build, never reset).
- Build, sign, copy to `~/tmp` and raise the counters:
  `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew buildFork < /dev/null`
- `assembleRelease` alone compiles and signs without copying or counting — use it for checks.
- Unit tests: `./gradlew testDebugUnitTest`.
- Signing reads the gitignored `keystore.properties`, which names the keystore and a password
  file outside the tree. No password is ever written here, in a commit or in a chat.

## Where things live

`app/src/main/java/shiroikuma/hyakumanshunkan/`:

| package | holds |
| --- | --- |
| `layout` | the page generator: a seeded random tree of splits; pure Kotlin, unit-tested |
| `diary` | days, weeks, the random pick, the order of a book; the day a book opens at when the diary chooses, and the journeys (`Wander`, `Journeys`); the table of towns and what a journey is called by its places (`Towns`, `JourneyTitle`); which photos a book holds, how a remembered page finds its photos, how a restored index is matched (`BookRule`, `IndexMerge`); the order of the books on the shelf (`ShelfOrder`); the names files are proposed (`NameFix`); pure Kotlin, unit-tested |
| `data` | `Library`: the diary's index (SQLite, `diary.db`) mirrored in memory. Photos are never copied |
| `index` | `Indexer`: finding photos and videos in the system's index and in a picked directory; the EXIF pass. `Focus`: the pass that finds faces and what stands out. `Places`: the pass that reads where a photo was taken and its clock's zone |
| `crop` | `Saliency`: where the eye goes in a picture; pure Kotlin, unit-tested |
| `widget` | the home-screen widget |
| `ui` | the naming of faces and tagging of photos, the suggestions of the search field and the list of names and tags (`Tags`), bookshelf, selection screen, book and pages, viewer, the menus and dialogs of photo and page (`PhotoActions`), the strips that slide out at foot and head with their pills and sticky notes (`Drawers`), the guide and date jump (`BookExtras`), the dialogs of further books and note names (`Books`), the books the diary puts on the shelf by itself (`Wander`), the timeline, calendar, years side by side and search of the notes (`Views`), the stream of every photo, from which runs of photos are put into journeys, and the journeys made by hand (`Stream`: `ByHand`, `Trips`), the gallery of every photo and of the albums, with the grid whose squares two fingers resize (`Gallery`: `PinchGrid`), the desk of shuffled, loose pictures (`Desk`), the directories that are looked at without being in the diary (`Sources`), the pictures the system's index knows and the diary does not hold yet, shown in the gallery (`Fresh`), the hand-over of a directory to 白い熊 写真掃除 (`Soji`: an explicit intent with `path`, `deep` and `photo`; nothing comes back), what is done with the files themselves at a command — delete, rename, move, copy, share (`Files`: `FileOps`), the list of files that can be given a better name, and how names are proposed (`Names`), the large page picture (`PageRenderer`), the list of everything that can be searched (`SeekWords`), the correcting of a search (`SeekCorrect`), the settings sections, the picture loader |
| `sk` | the theme: colour roles, sizes, fonts, pills, switches, dialogs, menus, rows, the UI page, Export / Import, app language (from 白い熊 時間) |
| `seek` | the search of the photos (“dog, Hawaiʻi, red, smile …”): the words a photo is found by in English, Japanese and Czech and how a query matches (`Lookup`), the places of GeoNames by position (`Atlas`), the colours (`Colours`), what is taken from the finders' answers (`Things`, `Faces`), the height of the sun (`Sun`), how a face is set upright (`Align`) and what is found by example (`Teach`), how what a search found stands on the shelf as years, months and days (`Shelving`), the list of what can be searched with the names of its words in three languages (`Catalogue`) — all pure Kotlin, unit-tested; the finders on the phone (`Finder`: YOLOX-Nano, `FaceReader`: YuNet, SFace and MediaPipe, `Looker`: DINOv2), and the reading in the background with what a query finds (`Seek`) |
| `diag` | diagnostics: the index trace and the work trace (faces, widget, PDF, page pictures, backup), each behind a switch that is off by default |

`.scratch/icon/` holds the icon's generator and the screenshot it is traced from;
`.scratch/sound/` the generator of the page-turn sound; `.scratch/places/make.py` makes
`app/src/main/assets/places.tsv`, the towns the journeys are named after, from GeoNames' files.

## Rules of this app

- **Photos are indexed where they lie and never copied.** The index holds addresses. The diary
  never copies, moves, renames or deletes a file of its own accord; 白い熊 does, by a command
  (`FileOps`), and a renamed or moved photo of the diary stays the same photo (`Library.relocate`).
  A photo moved out of the camera's directories is addressed by its path (`file:`), not by the
  system's index, or `Indexer.dropVanished` would take it for gone.
- **A photo's time is the wall clock of the place where it was taken**, kept as milliseconds as
  if that clock showed UTC (`Shot.taken`). It comes from the photo's own EXIF data; the system's
  index only gives a first guess. Never convert it through the phone's time zone.
- **A photo is known by its file** — directory and name (`Library.file`) — never by its address:
  the system's index and the directory picker give one file two addresses.
- **The size of a page's caption comes from its seed** (`PageLayouter.captionStep`): about half of the pages give the date a strip, the others more room, and the letters fill the room. A page remembered before `0.0.0+015` is `plain` and keeps its strip.
- **A page is `seed + photos + page shape`.** The same three always give the same page; the seed
  of a session is new at every start. Remembered pages (stage 4) rest on this.
- **No colour outside the role table.** Every colour is a role in `sk`, set on the UI page. The
  only colour in XML is the window background in `themes.xml`.
- **Designed for 21 000 photos**: nothing but drawing on the main thread; pictures are read at
  about the size they are shown at.
- State other than the index lives in the preferences file `shiroikuma_hyakumanshunkan`; the theme's in
  `shiroikuma_ui`. Both travel in Export / Import. The index itself travels there too and is merged in, photos matched by their file.
- **A journey is a run of photos, not of days**: from its first photo away from home to its
  last (`Journeys.Journey.from`/`to`), plus what was put into it by hand and minus what was
  taken out (`Library.journeyTimes`, `byHand`, `outOf`, all set by `Trips.reckon`). What is
  done by hand is kept in the preferences as runs of time, never as photo ids.
- **How one book is read** (`Reading`): a book made by hand keeps it in the index, one the
  diary made in the preferences; a journey of one day shows every photo unless set otherwise.
- **The app may manage all files** (`MANAGE_EXTERNAL_STORAGE`), for `FileOps` only: files are
  reached by their paths. Reading photos does not depend on it.
- **The app has no permission to use the network.** A journey's name comes from the table of
  towns packed into the app, never from a geocoder.
- **A directory outside the diary is never in the index** (`Sources`): it is read where it lies,
  once per start, and its pictures have numbers below zero that mean nothing after the app was
  closed. Only "Import into the diary" makes photos of them. Look a picture up with `anyPhoto`.
- **A file's proposed name is `yyyyMMdd_HHmmss` and its own ending** (`NameFix`), from the date in
  its name or from `Photo.taken` where that is `exact`. Files are renamed only at 白い熊's command
  (`FileOps.rename`); what was set aside is kept in the preferences by directory and name.
- **The gallery shows what is on the phone** (`Fresh`): at every entry, and when the app is in
  front again, the system's index is looked through; pictures that are not in the diary stand
  among its own with numbers below zero (`Sources.known`), marked, until they are taken in on
  the selection screen. Nothing gets into the diary by that look. New is what is neither in the
  diary nor in the table `seen` (left out on the selection screen); what was left out stays
  visible, unmarked.
- **The app was `shiroikuma.hyakuman` up to `0.1.3+003`** and is `shiroikuma.hyakumanshunkan` from
  `0.1.4+000` on: another app to Android, with a diary of its own, filled by Export / Import.
  A backup of the former name (`shiroikuma-hyakuman_….zip`, format `shiroikuma-hyakuman-backup`)
  is still listed and restored. The keystore keeps its file name and alias.
- **Fast move targets** (`Targets`): directories with a label, kept in the preference
  `move_targets`; each is a pill in the gallery's marked bar and in a photo's strip that moves
  at one touch. The last such move is kept in `last_move` — every file's old and new path, size
  and time of change — and undone from the head of the gallery only file by file where the
  file is still as it was and its old place is free. A move keeps the file's time of change.
- **A photo moved by either app stays the same photo in 白い熊 写真掃除**: after every move or
  rename (`FileOps.run`, `rename`, `undo`) 百万瞬間 sends the broadcast
  `shiroikuma.shashinsoji.action.MOVED` to the package `shiroikuma.shashinsoji`, extras `from`
  and `to` (two `String[]` of absolute paths); 写真掃除 lets its rows follow, and also knows a
  moved file by its size and time of change. Tell the 写真掃除 chat before changing any of it.
- **The search reads every photo in the background, never in 白い熊's way** (`Seek`): newest
  first, after the other passes, in batches written down at once, with a line of its own and a
  Stop that stops that reading alone. What it read lies in the table `looks` with
  `Seek.VERSION`; raise that number whenever what is read or how changes, so that only the
  older ones are read again. The table travels in Export / Import and is merged by file like
  the rest of the index. It came from 白い熊 写真掃除 (its commit `e6d89b9`), which no longer
  has it.
- **What a search found stands on the shelf as books** (`SeekShelf`, `Shelving`): years,
  months, days; a day opens the whole diary there (`openAt`). A kept search is a book of kind
  `SEARCH` whose `arg` is its words — it is never a list of photos, so it is never out of date;
  what it found at its last opening is kept in the preference `seek_seen_<book id>`. A kept day
  is a book of kind `DATE` whose `arg` is the day. Both are never opened by `BookScreen` as books
  of their own (`BookRule` gives `SEARCH` no photos).
- **Nothing the libraries bring may reach the network**: MediaPipe's `INTERNET` and
  `ACCESS_NETWORK_STATE` are removed in the manifest — check the merged manifest after every
  change of a library. MediaPipe asks for Android 9: below it `FaceReader` reads no faces, and
  `minSdk` stays 26.
- **Names and tags teach the search** (`Tags`, `Teach`): a name (kind 0) is given to a face,
  a tag (kind 1) to a whole photo, in the tables `tags` and `tagged`; a given one (`yes` 1) is a
  word the photo is found by, a refused one (`yes` 0, from ✗) only a counter-example. What a
  name or tag perhaps shows besides is offered in the Gallery, never put into a book. Faces are
  numbered in `faceprints` as they were read; when a photo is read again, a name follows the
  face whose frame lies most over the old one (`Library.refollow`). Fingerprints are 8-bit
  (`Teach.pack`) and travel in Export / Import as `{"b64": …}`.
- **A search is corrected by refusals** (`Seek.refuse`, table `refused`): a photo refused a word
  loses the word's whole group in every language (a mark of `Lookup.marks`, “t18”) and, where
  the word was found in its name, place, date or text, the word itself (“w:sheep”). Refusals
  survive a new `Seek.VERSION` and travel in Export / Import, merged by file. A photo that looks
  nearly the same (DINOv2, `Teach.REFUSED_CLOSE`) loses a refused mark of the finders too;
  colours, light and dates are never learned so.
- A word of the list of what can be searched (`Catalogue`) is always made of words the photos
  are found by, in every language — `CatalogueTest` checks it. A single Japanese character
  matches only a whole word (`Lookup.hit`).
- The search's places are `atlas.tsv.gz` (GeoNames cities1000, regions, Japanese and Czech
  names), made by `.scratch/geo/build_places.py`; the journeys keep `places.tsv`.
- No file written on the phone ends in `.log`.
