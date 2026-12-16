<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_foreground.png" width="120" alt="白い熊 百万瞬間 icon" />

# 白い熊 百万瞬間

**A photo diary for Android, in black and yellow: the phone's photos as a book, one page per day.**

A few of each day's photos, picked and laid out by chance — anew every time the book is opened.

**📥 Latest release: [`0.3.2+001`](https://github.com/ShiroiKuma0/shiroikuma-hyakumanshunkan/releases/latest)** — [all releases »](https://github.com/ShiroiKuma0/shiroikuma-hyakumanshunkan/releases)

</div>

---

It is written in the manner of Sony's “million moments”, which was abandoned in 2015 and stops
responding with a large camera roll. This is not a fork of it or of anything else: the app is
written from scratch, in Kotlin and Jetpack Compose, and is built for some twenty thousand photos.

## What it does

- **Photos stay where they are.** The diary is an index of addresses; it copies nothing of its
  own accord, and nothing leaves the phone. The app has no network permission.
- **Search by what is in the photos.** “dog Hawaiʻi sunset”, “smile 2025”, “red beach”, “犬”,
  „pes“: every photo is read once in the background, on the phone — the things in it, faces,
  smiles and closed eyes, colours, the place it was taken, the height of the sun — and found in
  English, Japanese and Czech. What a search finds stands on the shelf as years, months and
  days, each day opening the diary there; every word becomes a chip and narrows the rest. A
  search kept as a book stays up to date and counts what came since it was last opened.
- **Teach it.** Name a face, tag a photo — “Hanako”, “our garden” — and that is a word the
  photo is found by. Search for it, and the photos that look alike are offered under “Perhaps
  also”, to be answered with ✓ or ✗; every answer sharpens the next search.
- **See every word, correct every mistake.** “Everything you can search” lists the named faces,
  tags, colours, light, things, places and dates the search knows, each with how many photos it
  finds; a held word shows it in all three languages. A photo found wrongly — “that is not a
  sheep” — is refused the word with one touch, in every language and for good, and photos that
  look nearly the same lose it too.
- **Open on any day.** “On a day …” opens a calendar; the diary opens at the day chosen, and
  the day can be kept on the shelf as a book of its own.
- **A gallery, too.** Every photo as squares under the headings of their days, made larger and
  smaller with two fingers, with a handle that runs through all of it; albums by directory;
  and directories outside the diary, looked at where they lie without entering it, each with a
  pill of its own at the head. Pictures that are on the phone and not in the diary yet stand
  among the others, marked, until they are taken in.
- **The desk.** The photos of a source shuffled into a ground of large and small pictures. Tap
  one and it lies on top, loose: drag it anywhere, turn it by a corner, resize it by an edge,
  flick it away — and another flies in from the other side.
- **Files, at your command.** Rename, move, copy, delete and share, one picture or all that
  are marked. A photo of the diary that is renamed or moved stays the same photo, with its
  notes, journeys and remembered pages.
- **Move targets.** Give a directory a label — “2026”, say — and it becomes a pill: marked
  pictures go there at one touch. The last such move can be undone from the head of the
  gallery, file by file, wherever nothing has changed since.
- **Better names for files.** The gallery proposes `20261214_111301.jpg` — the day, the time
  and the file's own ending — from the date in a file's name or from the photo itself; what
  is ticked is renamed, the rest left alone or never proposed again.
- **Cleaning.** A directory is handed over to
  [白い熊 写真掃除](https://github.com/ShiroiKuma0/shiroikuma-shashinsoji), which bundles shots of
  the same scene and puts the weaker ones away. What it has gone through stays gone through
  when the photos are moved on, by 百万瞬間 or otherwise.
- **The bookshelf.** The book that holds everything, and books of your own — from a sticky
  note, from a directory, or from a range of dates. Each can be read by day, by week or without
  a period, newest or oldest first, and with its own number of photos on a page. Two fingers
  make the books larger or smaller, a book held and carried is put elsewhere on the shelves,
  and a search field leaves only the books called so. What the shelf offers stands at its
  head as pills, in the order you carry them into; held, a pill says what it does.
- **The diary chooses the day.** “On this day” opens at today's date in an earlier year, “On
  this day, year by year” shows that date in every year, “Surprise” opens somewhere by chance,
  and the “Rollercoaster” goes to another day with every swipe.
- **Books that collect by themselves.** One for every sticky note in use, one of the remembered
  pages, and “Journeys”: a book for every time away from home, from its first photo taken
  away to its last, told from where the photos were taken and what their clock was set to. A
  journey is called by its places — “Vienna”, “Salzburg · Vienna”, “Austria · Italy” — from a
  table of towns packed into the app, or by the name you give it.
- **Journeys by hand.** “Photos and journeys” shows every photo as small squares under years
  and months. Mark two photos, and the photos between them are put into a journey, or become
  one of their own — for the photos that carry no place. A photo is taken out again from its
  menu.
- **Looking across the years.** A timeline of how many photos each month and day holds, a
  calendar with a photo in every day, the same date in every year side by side, and a search
  of the notes and comments you wrote, and of the journeys by name.
- **Pages.** A random pick of the period's photos in a random magazine layout, with the date as
  a caption, turned with the curl of paper and its sound, or as a plain slide.
- **A photo's time is the clock of the place where it was taken**, read from the photo itself,
  so that a photo sits on the right day whatever zone the phone is in now.
- **Faces stay in frame.** Every photo is looked at once, on the phone: Android's own face
  finder first, else skin tones, detail and colour. The point can be set by hand.
- **Strips instead of menus.** Swipe a page up for what can be done with it, down for the
  sixteen sticky notes; hold a photo for what can be done with the photo. The same in the viewer.
  The pills of the strip at a book's foot are put in the order you carry them into.
- **Remembered layouts.** Any number per page, shown small at its foot and, on a tap, exactly
  as they were seen.
- **Notes on pages, comments on photos**, hiding a photo from the pages, pinning it to its
  page, turning it, a cover for each book.
- **Out of the app.** A page as a picture drawn again from the original photos, pages as a PDF,
  a slideshow, a home-screen widget.
- **Videos** stand among the photos as stills with a play mark, and play in the viewer.
- **The look is yours.** Every colour, size and font is a role on the app's UI page. Three
  looks set many at once — black with yellow writing, white pages on a wooden bookshelf, or
  white everywhere — and all of it travels, with the diary's index, in Export / Import.
  A search field at the head of that page finds any setting, in all three languages at once.
  What a page writes about its day — weekday, month, year, time, photo count — is switched on
  and off there too.
- Japanese, English and Czech, each complete.

## Building

JDK 21 and the Android SDK are needed.

```sh
./gradlew testDebugUnitTest     # the unit tests
./gradlew assembleRelease       # a signed release build
```

Signing reads a `keystore.properties` beside the build files, which is not in the repository:
it names a keystore, its alias and a file that holds the password. Without it, build
`assembleDebug`.

The version is `APP_VERSION+BUILD_NUMBER` from `gradle.properties`; `CHANGELOG-shiroikuma.md`
says what each build brought.

## Licence

GPL-3.0-or-later; see `LICENSE`.

The page curl is [PageCurl](https://github.com/oleksandrbalan/pagecurl) 1.5.1 by Oleksandr
Balan, Apache-2.0, vendored in `app/src/main/java/eu/wewox/pagecurl` and changed there; its
licence and those of the other parts are in `licenses/`. Finding what stands out in a photo
follows the idea of [smartcrop.js](https://github.com/jwagner/smartcrop.js) (MIT) in code written
anew. The search reads photos with [YOLOX-Nano](https://github.com/Megvii-BaseDetection/YOLOX)
(Apache-2.0), [YuNet and SFace](https://github.com/opencv/opencv_zoo) (MIT, Apache-2.0),
[DINOv2](https://github.com/facebookresearch/dinov2) (Apache-2.0) and MediaPipe's Face Landmarker
(Apache-2.0), run by [ONNX Runtime](https://onnxruntime.ai) (MIT) — all on the phone; the
network permissions MediaPipe asks for are taken out. The page-turn sound is synthesised by a script of this project. The towns the journeys are
named after come from [GeoNames](https://www.geonames.org) (CC BY 4.0), and so do the places the search finds photos by.
