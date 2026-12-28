<p align="center">
  <img src="design/icono-app/play_store_512.png" width="120" alt="LeemosTodos icon">
</p>

<h1 align="center">LeemosTodos</h1>

<p align="center">
  <b>One Android app to read every document — no ads, no accounts, no internet, nothing leaves your phone.</b><br>
  <a href="README.es.md">Leer en español</a>
</p>

<p align="center">
  <img src="docs/screenshots/library.jpg" width="200" alt="Library">
  <img src="docs/screenshots/reader.jpg" width="200" alt="Book reader">
  <img src="docs/screenshots/pages.jpg" width="200" alt="Page viewer">
</p>

LeemosTodos ("we all read") is a reader for every format I keep on my phone — books, comics, manga and office documents. It once included a file manager too; that part now lives in its own app, **Gestionando**, so LeemosTodos can stay a focused reader that needs no storage permissions. Everything is built natively in Kotlin and Jetpack Compose with a hand-made pixel-art look.

## Features

**Reads 9 formats**

| Format | How it's shown |
|---|---|
| PDF | Page viewer (Android `PdfRenderer`) |
| EPUB, FB2 | Reflowable book reader ([Readium](https://github.com/readium/kotlin-toolkit)) |
| DOCX | Converted to EPUB 3, then read like a book |
| PPTX | Own slide renderer on Android `Canvas` |
| XLSX | Spreadsheet viewer with sheets and number formats |
| CBR, CBZ | Comic / manga viewer ([libarchive](https://github.com/zhanghai/libarchive-android)) |
| TXT | Text reader with automatic encoding detection |

**Reading**
- Swipe page by page or scroll continuously (remembered per format), right-to-left manga mode, pinch and double-tap zoom.
- Page slider with a live thumbnail of the page you're pointing at.
- Night mode for PDFs and comics that darkens the paper but keeps image colors.
- Books: font size up to 250 %, themes, table of contents, reading position saved per document.
- Bookmarks in every format; highlights in four colors with notes for EPUB, FB2 and DOCX.
- Accent- and case-insensitive search inside EPUB, FB2, DOCX and TXT, with previous/next result navigation.
- Turn pages with the volume keys (optional) and keep the screen on while reading.
- At the end of a PDF or comic, continue with the next volume in the same folder.
- Define words with your dictionary app and keep the ones you like, with their sentence, in "My words" (exportable to CSV).

**Library**
- Add as many folders as you like with Android's own folder picker, each with a category (manga, comics, books, articles, documents or your own) shown as a card on the library home.
- The category sets how its files open: manga right to left, comics page by page, articles as a continuous scroll; changing it in the reader applies to the whole category.
- Cover thumbnails for every format, a "Continue reading" row and recents with progress.
- Indexed search by file name across every folder, ignoring accents and word order.
- "Continue reading" home screen widget that adapts to its size, with a privacy setting to hide titles or everything.

**Interface**
- 7 languages: Spanish, English, German, French, Italian, Chinese and Japanese.
- 60+ pixel-art icons drawn on 16×16 grids and turned into Compose vectors.
- Custom light ("paper") and dark ("night") palettes and 6 interface fonts.

## Under the hood

Some of the parts I enjoyed building the most:

- **PPTX without an external engine.** The renderer parses the OOXML package and draws each slide on a `Canvas`: slide → layout → master inheritance for placeholders, theme colors and fill styles, gradients, picture fills, custom geometry paths, SmartArt (from its pre-rendered drawing part) and charts (bar, line, area, pie, doughnut and scatter) drawn from the values cached in the file.
- **DOCX and FB2 to EPUB 3.** Both are converted on the device and opened with Readium, so they get pagination, search, highlights and bookmarks for free. Images are streamed into the EPUB zip to keep memory flat on documents full of photos.
- **Memory-aware page rendering.** Hardware bitmaps, LRU caches sized from the available heap, higher-resolution re-renders only while zoomed, streaming text decoding for very large TXT files, CBZ, DOCX, XLSX and PPTX read in place, and a size-capped cache for extracted CBRs.
- **No storage permissions.** The library is a folder the user grants through the system picker (Storage Access Framework). To read zip-based formats in place without file paths, a small read-only zip reader (`ChannelZip`) works on the `FileChannel` of the document's file descriptor: positional reads, ZIP64, stored and deflated entries, safe to use from several threads.
- **Accent-insensitive search** that folds characters one by one without changing the text length, so matches map straight back to the original text to highlight them.
- **Room database with migrations**, so new features (like annotations) never wipe the user's reading progress.
- **A home screen widget written like Compose.** Jetpack Glance with responsive layouts (a 2×2 tile, a row of covers, a list), covers scaled under the launcher's bitmap limit, debounced refreshes so paging through a comic doesn't redraw it on every page, and an internal entry point that only opens documents already in the recents.

## Tech stack

- Kotlin 2.2, Jetpack Compose (Material 3), Navigation Compose
- Coroutines and Flow, ViewModels, manual dependency injection
- Room 2.8 (KSP)
- Readium Kotlin Toolkit 3.3 (navigator, streamer, shared)
- libarchive-android 1.1.6
- Jetpack Glance 1.1 (home screen widget), Core SplashScreen
- Android Gradle Plugin 9, `minSdk` 26, `targetSdk` 36, core library desugaring

## Project structure

```
app/src/main/java/dev/edgardeleonortega/leemostodos/
├── data/          # One package per format and concern
│   ├── pdf/  comic/  epub/  fb2/  book/      # Readers and EPUB writer
│   ├── office/docx|xlsx|pptx/                # OOXML parsing and rendering
│   ├── storage/  index/  cover/              # Folder access, zip reader, search index, thumbnails
│   └── local/  settings/                     # Room database and preferences
├── domain/model/  # Plain models shared by every layer
├── i18n/          # In-app language switching
├── widget/        # "Continue reading" home screen widget (Glance)
└── ui/            # Compose screens
    ├── main/  library/  search/  settings/  words/
    ├── reader/paged|book|txt|sheet/
    └── theme/  icons/
```

## Building

1. Clone the repository and open it in a recent version of Android Studio (AGP 9 needs JDK 17 or newer).
2. Let Gradle sync, then run the `app` configuration on a device or emulator with Android 8.0 or newer.

## Permissions

None for your files. LeemosTodos only sees the library folder you choose in Android's folder picker (and any document you open with it from another app), and you can change or revoke that at any time. It doesn't request internet access either.

LeemosTodos has no ads, analytics or accounts. Reading progress, bookmarks, highlights and settings are stored only on the device.

## Download

Coming soon to Google Play.

## Credits

- [Readium Kotlin Toolkit](https://github.com/readium/kotlin-toolkit) — BSD 3-Clause License
- [libarchive-android](https://github.com/zhanghai/libarchive-android) — Apache License 2.0
- Fonts Anta, Pixelify Sans, Silkscreen, VT323 and Jacquard 12 — SIL Open Font License (see `app/src/main/assets/licenses/`)

## License

Copyright 2026 Edgar De León Ortega.
Licensed under the [Apache License 2.0](LICENSE).

## Author

**Edgar De León Ortega** — [github.com/degar098](https://github.com/degar098)
