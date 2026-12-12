# 白い熊 百万瞬間

A photo diary for Android, in black and yellow. It shows the phone's photos as a book: one page
per day, a few of the day's photos picked and laid out by chance — anew every time the book is
opened.

It is written in the manner of Sony's “million moments”, which was abandoned in 2015 and stops
responding with a large camera roll. This is not a fork of it or of anything else: the app is
written from scratch, in Kotlin and Jetpack Compose, and is built for some twenty thousand photos.

## What it does

- **Photos stay where they are.** The diary is an index of addresses; nothing is copied, and
  nothing leaves the phone. The app has no network permission.
- **The bookshelf.** The book that holds everything, a book “On this day” on days that have
  photos of the same date in any year, and books of your own — from a sticky note, from a
  directory, or from a range of dates. Each can be read by day, by week or without a period,
  newest or oldest first.
- **Pages.** A random pick of the period's photos in a random magazine layout, with the date as
  a caption, turned with the curl of paper and its sound, or as a plain slide.
- **A photo's time is the clock of the place where it was taken**, read from the photo itself,
  so that a photo sits on the right day whatever zone the phone is in now.
- **Faces stay in frame.** Every photo is looked at once, on the phone: Android's own face
  finder first, else skin tones, detail and colour. The point can be set by hand.
- **Strips instead of menus.** Swipe a page up for what can be done with it, down for the
  sixteen sticky notes; hold a photo for what can be done with the photo. The same in the viewer.
- **Remembered layouts.** Any number per page, shown small at its foot and, on a tap, exactly
  as they were seen.
- **Notes on pages, comments on photos**, hiding a photo from the pages, pinning it to its
  page, turning it, a cover for each book.
- **Out of the app.** A page as a picture drawn again from the original photos, pages as a PDF,
  a slideshow, a home-screen widget.
- **Videos** stand among the photos as stills with a play mark; another app plays them.
- **The look is yours.** Every colour, size and font is a role on the app's UI page — black
  pages with yellow captions by default, white paper with a wooden bookshelf as the other
  preset — and travels, with the diary's index, in Export / Import.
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
anew. The page-turn sound is synthesised by a script of this project.
