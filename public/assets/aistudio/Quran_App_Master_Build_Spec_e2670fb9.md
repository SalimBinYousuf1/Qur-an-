# Quran App: Master Build Specification

A complete, offline-first Quran reader for Android (Kotlin, Jetpack Compose). The Qur'an shown to the user is the real Qur'an: real Mushaf page images, verified Uthmani text, and recitations from real reciters. The app has no AI-generated content, no AI features, no generated imagery, and no decorative effects that distract from reading.

This document is the single source of truth. Where a reference image and this document disagree, this document wins, and the decision is listed in Section 2.

---

## 0. Principles

1. **The Qur'an is sacred and must be exact.** Every letter, harakat (vowel mark), and verse number comes from a verified source and is checked against it. A single wrong character is a release blocker.
2. **Offline first.** Everything needed to read, listen to downloaded audio, search, bookmark, see prayer times, and find the Qibla works with no network. The network is used only for optional audio downloads and app updates.
3. **Simple over clever.** Every screen has one clear main action. Labels are plain words. No onboarding tours, no pop-up tips, no animated mascots, no gradients that compete with the text.
4. **No AI anywhere.** No AI chat, AI summaries, AI tafsir, AI-generated images, AI voices, or AI-written translations. Any text shown is a licensed, attributed source.
5. **Calm visual language.** Off-white and paper tones, deep green for actions, gold used sparingly. No neon, no sunset gradients, no glow effects, no glassmorphism.
6. **Respect the reader.** No ads, no tracking, no account required, no data leaves the device.

---

## 1. Non-Negotiable Rules

- Never generate, paraphrase, retype, or auto-correct Qur'anic text. All Qur'an text is imported from the sources in Section 3 and verified by checksum (Section 13.1).
- Never display a Qur'an page that does not match the verified page map.
- Never use an AI-generated or stock-AI image anywhere in the app. Illustrations are hand-drawn vectors. Photographs, if used, are real and licensed.
- Never show a fake "loading" delay. The splash waits for the real database to be ready, with a minimum display time of 1.2 seconds so the screen does not flash.
- Never show a dead button. A feature that is not available shows a clear message explaining why (for example, "This recitation is not downloaded. Download it to listen offline.").
- Never play audio without a visible, working stop control.
- Never send reading data, bookmarks, notes, or location to any server.
- Location is requested only when the user taps "Use my location" in Qibla or Prayer Times. The app works with a manually chosen city.
- Night mode dims the page. It never inverts colors, because inversion damages the calligraphy.
- Arabic text is always rendered with a proper Arabic font and right-to-left layout, never as a substitute font.

---

## 2. Resolved Decisions

| # | Topic | Decision |
|---|---|---|
| D1 | Tabs | Four tabs: Home, Quran, Qibla, More. Reference 1 shows Audio as a tab; audio is reached from the Home quick access tile, the reader bottom bar, and More. Reference 3 shows Quran as a tab; this spec follows reference 3. |
| D2 | Page counter | Reference 2 shows "2 / 286", which is not a Mushaf page count. The Mushaf has 604 pages. The reader subtitle shows "Page 2 of 604" and the Juz label. |
| D3 | Qibla value | The reference shows "Qibla: 124° SE" for Kashmir. Kashmir lies to the west-southwest of Makkah, so that value is a mock-up. The app computes the bearing from the user's coordinates (Section 8.8.3). The number is never hard-coded. |
| D4 | Hero art | References 1 and 3 use rendered 3D imagery and a rendered mosque. These are AI-style renders and are replaced by real photography with a verified license, or by hand-drawn vector art. See Section 8.1. |
| D5 | Splash title | The word "Quran" and the calligraphy "القرآن الكريم" are set in real fonts. The calligraphy is typeset, not drawn by a generator. |
| D6 | Reading modes | Two modes: Mushaf (real page images, default) and Text (verified Uthmani text with translation). Reference 2 shows Mushaf mode. |
| D7 | Qibla compass | Drawn with vector shapes. The Kaaba is a hand-drawn vector of the cube. No photograph of the Kaaba is used because the reference image is an AI render. |
| D8 | Verse of the day | Shown on Qibla & Prayer Times, selected from real verses by a fixed, published rotation (day of year modulo 6,236), not by AI or randomness. |
| D9 | Quote text | The quote in reference 3 is a translation. The app shows it from the user's chosen licensed translation with the translator credited. |
| D10 | Languages | English and Arabic interface, with full right-to-left layout in Arabic. Quran text is always Arabic; translation language is a separate setting. |

---

## 3. Content Sources and Licensing

Every content source must be verified before the app is published. The table lists what to use. Confirm each license on the publisher's site on the day of release and store the license text in the repository under `/licenses`.

| Content | Purpose | Recommended source | Verification |
|---|---|---|---|
| Uthmani Qur'an text | All ayah text | Tanzil project Uthmani text (tanzil.net), Creative Commons Attribution 3.0 | Compare total counts (114 surahs, 6,236 ayahs) and SHA-256 with the publisher's published checksum |
| Mushaf page images | Real printed page display | King Fahd Glorious Qur'an Printing Complex Madani Mushaf page images, or scans of a printed Madani Mushaf owned by the publisher | Written permission or published license for redistribution; 604 pages, each page number verified visually against a printed copy |
| Page-to-ayah layout | Tapping an ayah on the page image, and highlighting during audio | Per-word or per-line bounding data matched to the chosen page images (Mushaf layout dataset with page numbers) | Every ayah has at least one bounding box on its correct page; no ayah without a box |
| Surah metadata | Names, revelation place, ayah count | Tanzil metadata file | Counts match the Uthmani text |
| Juz and Hizb boundaries | Juz label, Juz picker | Standard Madani Mushaf boundaries, matched to the page map | Each Juz starts on the expected page |
| Arabic font | Quran text in Text mode | KFGQPC Uthmanic Script HAFS (King Fahd Complex, free for use with its terms) or Amiri (SIL OFL) for Arabic UI | Check the font license file is included |
| Reciter audio | Recitation playback | Recitations from sources that permit offline redistribution or downloads. Recommended: verse-by-verse audio published for download by its owners, with permission confirmed per reciter | Each reciter has a stored permission record; audio is only downloaded from the approved host |
| Translation | Text mode and quote text | A translation whose license allows bundling, such as Tanzil translations with their stated license, or a translation with written permission | Translator and license credited in the app's About screen |
| Tafsir | Optional explanation | Only a classical tafsir text with a license that allows bundling | Credited; optional download pack |
| City list | Manual location | GeoNames city data (Creative Commons Attribution 4.0) | Credit shown in About |
| Prayer calculation | Offline prayer times | Solar position algorithm, implemented in the app, using published method parameters (Muslim World League, ISNA, Umm al-Qura, Egyptian, Karachi, and University of Islamic Sciences, Karachi) | Results compared with a published timetable for three test cities |
| Hijri calendar | Hijri date | Java `java.time.chrono.HijrahChronology` (Umm al-Qura) | Known test dates from a published Hijri calendar |
| Qibla bearing | Compass direction | Great-circle bearing to the Kaaba at 21.4225° N, 39.8262° E | Test against a known value for at least three cities |

Rule: if a source cannot be verified, the feature that depends on it is not shipped. The app is never published with unverified Qur'an text, pages, or audio.

---

## 4. Technology Stack

| Area | Choice |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose with Material 3 base and custom theme |
| Architecture | MVVM, one ViewModel per screen, immutable `StateFlow` UI state |
| DI | Hilt |
| Navigation | Navigation Compose with type-safe routes |
| Quran database | Room, prebuilt and shipped as an asset (`quran.db`), read-only for Qur'an data |
| User data | Room, separate `user.db`: bookmarks, notes, reading progress, downloads |
| Settings | DataStore (Preferences) |
| Page images | WebP, two densities (1x and 2x), delivered as a Play Asset Delivery install-time pack |
| Image loading | Coil, with memory cache for the current page and two neighbours |
| Audio | Media3 ExoPlayer with `MediaSessionService` for background playback and lock-screen controls |
| Downloads | WorkManager with resumable downloads and SHA-256 verification |
| Location | Fused location with coarse permission; manual city fallback |
| Sensors | `TYPE_ROTATION_VECTOR` for the compass; magnetometer fallback |
| Min SDK | 26 |
| Target and compile SDK | 35 |
| Concurrency | Coroutines and Flow; no blocking calls on the main thread |
| Testing | JUnit 5, MockK, Turbine, Compose UI tests, Macrobenchmark |

### 4.1 Size budget
- Application APK without page images: under 25 MB.
- Install-time page pack (604 pages, WebP): target under 150 MB at 2x. Use lossy WebP at quality 85 that visually matches the source scan; verify each page after compression.
- Audio is never installed. It is downloaded per surah or per reciter on demand.
- Tafsir and extra translations are optional downloads.

### 4.2 Data packaging pipeline
A build script (`tools/build_quran_db.py` or Kotlin equivalent) runs before each release:
1. Reads the Tanzil Uthmani text, metadata, and translation files.
2. Verifies counts and checksums; stops the build on any mismatch.
3. Builds `quran.db` with tables described in Section 10.
4. Writes `quran.db.sha256` next to it.
5. Reads the page layout dataset and checks that every ayah appears on a page and every page 1 to 604 exists.
6. Produces a report file listing all checks and their results. The report is archived with the release.

---

## 5. Visual Design System

Color values below are the design targets. Before release, sample the reference images with a color picker and adjust any value that differs visibly, then lock the final values in `Color.kt`. Record the final values in the README.

### 5.1 Colors

| Token | Value | Use |
|---|---|---|
| `Background` | #F7F7F4 | Screen background (warm off-white) |
| `Surface` | #FFFFFF | Cards, sheets, bars |
| `Paper` | #FBF9F3 | Text-mode page background |
| `Primary` | #1E6B3C | Primary buttons, active tab, play button, links |
| `PrimaryDark` | #14462A | Headings on light backgrounds, pressed state |
| `PrimarySoft` | #E6F0E9 | Selected row background, highlight chip |
| `Gold` | #B8912F | Thin dividers on Mushaf frame, ayah number marks in Text mode, rare accents |
| `TextPrimary` | #161B17 | Titles and body |
| `TextSecondary` | #5C655F | Subtitles, metadata |
| `TextTertiary` | #8A928C | Placeholders only |
| `Divider` | #E4E8E3 | Hairlines |
| `Chip` | #EEF1EE | Inactive chips and search field |
| `AyahHighlight` | #1E6B3C at 14% alpha | Currently playing or selected ayah |
| `NightOverlay` | #000000 at 35% alpha over the page image | Night mode |
| `Scrim` | #000000 at 40% | Bottom sheets |

No gradients on text or buttons. The only gradient allowed is a flat tint on the Home header behind the mosque photograph, at most 30% opacity.

### 5.2 Typography

| Token | Font | Size / line height | Weight | Use |
|---|---|---|---|---|
| `DisplayLatin` | Noto Serif | 40sp / 46sp | Bold | Splash "Quran" wordmark |
| `Calligraphy` | Typeset Arabic (Amiri or the KFGQPC Mushaf font) | 44sp | Regular | Splash calligraphy line |
| `Greeting` | Inter | 26sp / 32sp | SemiBold | "Assalamu Alaikum" |
| `ScreenTitle` | Inter | 20sp / 26sp | SemiBold | Top bar titles |
| `SectionTitle` | Inter | 18sp / 24sp | SemiBold | Section headers |
| `Body` | Inter | 16sp / 24sp | Regular | Body text |
| `Label` | Inter | 14sp / 20sp | Medium | Chips, list secondary |
| `Caption` | Inter | 13sp / 18sp | Regular | Metadata |
| `ArabicListName` | Amiri or KFGQPC | 18sp / 28sp | Regular | Arabic surah names |
| `QuranText` | KFGQPC Uthmanic Script HAFS | 26sp to 40sp (user setting) / 1.8× | Regular | Text mode Qur'an |
| `TranslationText` | Inter | 16sp / 26sp | Regular | Translation |
| `QuoteText` | Crimson Pro Italic (OFL) | 18sp / 26sp | Italic | Verse of the day |

All text scales with the system font setting up to 200%. Layouts must not clip.

### 5.3 Shape, Spacing, Elevation

- Screen horizontal padding: 20dp.
- Card radius: 16dp. Sheet top radius: 24dp. Button and chip: fully rounded.
- Gap between list cards: 10dp.
- Top bar: 56dp height, with 44dp circular icon buttons.
- Bottom tab bar: 64dp content height, plus the system navigation inset. White, with a 1dp top divider. Active tab label and icon in `Primary`, with a 3dp indicator line under the label.
- Card elevation: 0dp, separated by a 1dp `Divider` border and a `Surface` fill on `Background`. This keeps the screen calm.
- Primary button: 52dp height, `Primary` fill, white `Label` text, pill shape.
- Play button: 56dp circle, `Primary` fill, white play glyph.
- Icons: outlined, 1.5dp stroke, 24dp. Filled only for active states (bookmark, play).

### 5.4 Motion
- Page change: horizontal slide, 220ms, ease-out. Disabled when "Reduce motion" is on.
- Bottom sheet: standard 250ms.
- Tab switch: no animation beyond the indicator slide, 200ms.
- No parallax, no looping animation, no particle or glow effects.

---

## 6. Reading Experience Rules (Used by All Reader Screens)

- Mushaf page images are shown at full width, with the page's own frame and ornaments intact. They are never cropped, recolored, or stretched.
- Page images keep their native aspect ratio. Letterbox with `Background` if needed.
- Pinch to zoom from 1× to 3×. Double tap toggles 1× and 2×. Zoomed pages pan with one finger.
- Swipe left goes to the next page; swipe right goes to the previous page. Mushaf reading is right to left, so the next page is on the left.
- A single tap toggles the top and bottom bars, so the page can be read without controls.
- The current page number and the Juz label are always visible in the top bar.
- The screen stays on while the reader is open, if the user turns on "Keep screen on" in Settings (default on).
- Night mode applies the `NightOverlay` to the page image and changes the reader background to a dark neutral (#1A1D1B). It does not invert the image.

---

## 7. Global Navigation

### 7.1 Tabs
Home, Quran, Qibla, More.

- Home: greeting, continue reading, quick access, surah list.
- Quran: the same surah list as Home, with a Juz picker and a Page picker at the top (see 8.4).
- Qibla: compass and prayer times.
- More: Audio, Bookmarks, Notes, Search, Settings, About.

### 7.2 Tab rules
- Tabs keep their own back stack; switching tabs restores the last screen in that tab.
- The bottom tab bar is hidden in the full-screen reader, Text mode reader, and the audio player full-screen view. A back arrow returns to the tab.
- The mini player (see 8.9.4) appears above the tab bar on every tab while audio is playing.

### 7.3 Routes
- `Splash`
- `Welcome` (first launch only: language and optional location)
- `Home`, `Quran`, `Qibla`, `More`
- `Reader(surah: Int, ayah: Int, mode: Mushaf | Text)`
- `PageReader(page: Int)` (from Go to Page)
- `Search(query: String?)`
- `Bookmarks`, `Notes`
- `AudioHome`, `AudioPlayer`, `Downloads`
- `Settings`, `Reciter`, `Translation`, `CalculationMethod`
- `About`

---

## 8. Screens

Each screen lists its purpose, the layout from top to bottom, exact values, and behavior. Reference numbers in brackets.

### 8.1 Splash [Reference 1, left]

Purpose: show the app identity while the database and first page are prepared.

- Background: `Background`.
- Top-centre: a hand-drawn vector of a Mushaf arch outline in `Primary` at 6% opacity, 320dp wide. It is an outline, not a rendered scene.
- Centre: the calligraphy line "القرآن الكريم" typeset in the Mushaf font, `Primary` colour, 96dp tall, centred. This is real text rendered in a real font, not an image.
- Below it: "Quran" in `DisplayLatin`, `PrimaryDark`, centred.
- Below that: "The Holy Quran" in `Caption` size, letter-spaced 2sp, `TextSecondary`, centred.
- Lower area (about 55% of height): a real photograph of a printed Mushaf on a wooden rehal (reading stand), taken or licensed with a documented license, 300dp wide, with a soft fade into the background at the bottom. If no licensed photograph is available, use a hand-drawn vector of a Mushaf on a rehal in flat colours. Do not use an AI render.
- Bottom: a thin divider with a small house-outline glyph at the centre (hand-drawn vector), then "Read • Listen • Reflect" in `Caption`, `TextSecondary`.
- Loading indicator: a thin 2dp circular indicator in `Primary`, 28dp, at the bottom. It is an ordinary indeterminate spinner, not a decorative loader.
- Behavior:
  - Shows for at least 1.2 seconds.
  - Advances when `quran.db` is verified and ready. If verification takes longer than 8 seconds, the spinner is replaced with the text "Preparing the Qur'an text. This happens once." It does not crash or skip.
  - Destination: `Welcome` on first launch, `Home` afterwards.
  - Tapping during splash does nothing.

### 8.2 Welcome (first launch only)

Purpose: set language and location once, then continue. Skippable.

- Title: "Welcome" in `ScreenTitle` (English), with the Arabic "أهلاً" below in the same card.
- Language: two options, English and العربية. Selecting one switches the interface immediately.
- Location: a card with the text "Use my location for prayer times and Qibla". Two buttons: "Allow location" (primary) and "Choose city" (text button).
- Bottom: "Continue" primary button.
- "Skip" text button at the top right.
- Nothing else. No tour.

### 8.3 Home [Reference 1, right]

- Top section with `AuroraBackground` replaced by a flat `Primary` tint at 6% and the real photograph of a mosque at the top right, 40% opacity, fading into `Background`. The photograph is licensed or user-supplied. If not available, no photo is shown; the header is plain `Background`.
- Row 1 (top bar, 56dp):
  - Left: a 44dp circle with the app emblem (hand-drawn mosque vector in `Primary`).
  - Right: search icon button (opens Search), settings icon button (opens Settings). 10dp gap.
- Greeting block (20dp horizontal padding, 16dp top):
  - "Assalamu Alaikum" in `Greeting`, `TextPrimary`.
  - "May Allah accept our deeds" in `Body`, `TextSecondary`, 4dp below.
- Continue reading card (16dp below, 20dp horizontal margin):
  - Surface card, 16dp radius, 88dp height, 12dp padding.
  - Left: a 56dp square thumbnail of the page last read (cropped from the real page image, 2x density), 8dp radius.
  - Middle column: surah name in `SectionTitle` (English and Arabic name), below it "Page {n} of 604 • Juz {j}" in `Caption`.
  - Right: 56dp `Primary` circular play button with a white play glyph. It plays the last audio for that surah if downloaded, otherwise opens the reader at the saved page. The button label is "Continue reading" (content description). Long press shows the text "Open reading" in a tooltip.
  - Tapping anywhere on the card opens the reader at the saved page.
- If no reading progress exists, the card shows "Start reading" with the first surah, Al-Fatiha, and a play button that is disabled until audio is downloaded.
- Quick access (16dp below card):
  - Section title "Quick Access" in `SectionTitle`. Right: "See All" link in `Primary`, `Label` size, with a chevron. "See All" opens More.
  - Four tiles in a row, 10dp gap, each 72dp × 84dp, `Surface`, 16dp radius, 1dp `Divider` border. Each tile: 26dp `Primary` outline icon, label `Caption` below, centred. Labels in English (Arabic when the interface is Arabic):
    - "Read Quran": open book icon → Quran tab, Mushaf mode.
    - "Listen": headphones icon → AudioHome.
    - "Bookmarks": bookmark icon → Bookmarks.
    - "Notes": note-with-pencil icon → Notes.
- Surah list (16dp below quick access):
  - Section title "Surah List" in `SectionTitle`.
  - A `Surface` card, 16dp radius, containing 114 rows, 56dp each, with 1dp `Divider` between rows.
  - Row layout: left, a 32dp circle in `PrimarySoft` with the surah number in `Label`, `Primary`. Middle, English name in `Body` `TextPrimary`, with the ayah count and revelation place in `Caption` below ("7 verses • Meccan"). Right, Arabic name in `ArabicListName`, then a chevron.
  - Tapping a row opens the reader at ayah 1 of that surah, in Mushaf mode.
  - The list is a `LazyColumn`, loads from `quran.db`, and does not block the main thread.
- Bottom tab bar, Home selected.

### 8.4 Quran Tab [Reference 3 tabs; list reuse of 8.3]

- Top bar: "Quran" `ScreenTitle` on the left. Right: search icon button.
- Segmented control below the top bar: "Surah", "Juz", "Page" (pill, 40dp, `Chip` track, selected segment `Primary` with white text).
  - Surah: the same surah list as 8.3.
  - Juz: 30 rows, each "Juz 1 • Alif Lam Meem" style Arabic name and its starting surah and ayah.
  - Page: a number field "Go to page (1 to 604)" with a "Go" primary button. Validation shows "Enter a page from 1 to 604." on invalid input.
- Bottom tab bar, Quran selected.

### 8.5 Mushaf Reader [Reference 2, left]

Purpose: read the real printed page.

- Top bar, 56dp, shown and hidden by a single tap on the page:
  - Left: 44dp back button (white circle, 1dp `Divider` border, no heavy shadow).
  - Centre: surah name in `SectionTitle` with a small down chevron (tapping opens Jump to Surah), below it "Page 2 of 604 • Juz 1" in `Caption`, `TextSecondary`.
  - Right: bookmark icon button (filled `Primary` when this page is bookmarked), more icon button (opens the Reader Sheet, 8.6).
- Page image: centred, full width minus 8dp margins, in a `Paper` frame. Pages are loaded from the install-time pack at 2x density when the screen is 2x or denser, otherwise 1x. Only the current page and its two neighbours are kept in memory.
- Page number chip: a small `PrimarySoft` pill at the bottom centre over the page, showing the page number in `Caption`. Shown only while the bars are visible.
- Bottom bar, 72dp, shown and hidden with the top bar. White, 1dp top divider, five items:
  - Rotate: icon and "Rotate". Toggles screen orientation lock. Default: portrait lock.
  - Search: opens Search, scoped to this surah.
  - Play (centre): a 56dp `Primary` circle with a white play glyph. Plays the audio for the ayah at the top of the visible page. If no reciter is downloaded for the surah, opens the Audio screen to download one.
  - Go to: opens Go to Page.
  - More: opens the Reader Sheet (8.6).
- Ayah selection:
  - Tap an ayah on the page image (hit area from the page layout data). The ayah highlights with `AyahHighlight` and a bottom sheet opens (8.7).
  - Long press also selects an ayah.
- Audio highlight: while audio plays, the current ayah is highlighted with `AyahHighlight` and the page follows the audio if "Follow audio" is on (default on).
- Page change: a 220ms horizontal slide. Reading progress is saved on every page change.
- States:
  - Loading: a centred spinner over the `Paper` frame.
  - Missing page file: a message "This page is not in the installed pack. Reinstall the app or download the page pack in Settings." with a Retry button. Never a blank page.
- Behavior by mode: if the user chooses Text mode in Settings, the Mushaf reader is replaced by the Text reader (8.5.1).

#### 8.5.1 Text Reader
- Same top bar, bottom bar, and gestures.
- Content: the surah's ayahs in a `LazyColumn` on `Paper`, 20dp padding.
- Each ayah: the Arabic text in `QuranText` size from settings, right-aligned, with the ayah number in a small gold ornament at the end (a circle outline with the Arabic-Indic numeral). Below, the selected translation in `TranslationText`, left-aligned in English or right-aligned in Arabic.
- Bismillah is shown at the top of every surah except Al-Fatiha (where it is ayah 1) and At-Tawbah (which has no Bismillah). Source: the verified text and metadata.
- Tapping an ayah opens the action sheet (8.7).

### 8.6 Reader Sheet (More) [Reference 2, right]

Opens from the top-right more button in the reader. A bottom sheet, 24dp top radius, drag handle, background `Surface`.

- Header: small thumbnail of the page (48dp), surah name in `SectionTitle`, "Page {n} • Juz {j}" in `Caption`.
- Grid of eight actions, 4 per row, each tile 76dp × 76dp, `Chip` fill, 14dp radius, icon 24dp above label `Caption`:
  - Bookmark: toggles a bookmark for this page.
  - Add Note: opens a note editor for the current ayah or page.
  - Share: shares the ayah text, translation, and reference (for example "Al-Baqarah 2:2") as plain text, and the page image as a PNG if the user chooses. The share sheet is the system one.
  - Copy Text: copies the Arabic text of the selected ayah (or the page's ayahs in Text mode).
  - Translation: opens Translation (8.13.2).
  - Tafsir: opens the Tafsir screen if the optional tafsir pack is installed; otherwise shows "Download the Tafsir pack in Settings to read tafsir."
  - Night Mode: toggles night mode (6). The label shows "On" or "Off" in `Caption`.
  - Settings: opens Settings.
- Rows below the grid, each 52dp, with a divider:
  - Go to Page: value shows the current page, chevron. Opens Go to Page.
  - Jump to Surah: chevron. Opens the surah picker.
  - Page View: value "Single Page" or "Two Pages". Toggles. "Two Pages" shows two Mushaf pages side by side in landscape only; in portrait it stays single.
- Close: full-width outlined button, 52dp, `Primary` text, at the bottom.

### 8.7 Ayah Action Sheet

Opens when an ayah is tapped in the Mushaf or Text reader. Half-height sheet.

- Header: "Al-Baqarah 2:2" in `SectionTitle`, the Arabic text of the ayah in `QuranText` size 26sp, right-aligned, and the selected translation in `TranslationText` below.
- Action rows, each 52dp:
  - Play from this ayah (play icon).
  - Bookmark this ayah (bookmark icon; toggles, shows "Bookmarked" when active).
  - Add or edit note (pencil icon).
  - Copy (copy icon).
  - Share (share icon).
- Close: text button "Close", centred.

### 8.8 Qibla & Prayer Times [Reference 3, right]

#### 8.8.1 Header
- Top bar: back button (left), title "Qibla & Prayer Times" in `ScreenTitle` centred, settings icon button (right) to Calculation method.
- Background: a real photograph of a mosque exterior, licensed, at 30% opacity, fading to `Background` at the bottom 40%. If unavailable, plain `Background`.

#### 8.8.2 Compass
- Centred, 280dp diameter.
- Outer ring: a thin `Primary` circle, 2dp, with 72 tick marks, a `TextSecondary` "N", "E", "S", "W" at the cardinal points (`Label`, `TextPrimary`).
- Inner dial: a 160dp white circle with a hand-drawn vector of the Kaaba (black cube with the gold band), centred.
- A `Primary` triangle marker at the top of the ring.
- Qibla indicator: a small `Primary` needle that points at the computed Qibla bearing relative to the device heading. When the phone points at Qibla within ±3°, the needle and the ring turn `Primary` and a light haptic is sent once.
- Heading: the dial rotates to the device heading using `TYPE_ROTATION_VECTOR`, smoothed with a low-pass filter (alpha 0.15).
- Below the compass: a pill "Qibla: {bearing}° {direction}" in `PrimarySoft`, `Label`, `Primary` text. The bearing is computed (8.8.3).

#### 8.8.3 Qibla calculation
- Input: user latitude and longitude (from location or chosen city).
- Kaaba: 21.4225° N, 39.8262° E.
- Bearing from the great-circle formula, normalised to 0 to 360 degrees, rounded to the nearest whole degree. Direction label from the 16-point compass (N, NNE, NE, ...).
- If the user is at the Kaaba itself (within 1 km), show "You are at the Kaaba. Any direction faces the Qibla." instead of a bearing.
- Tests: at least three known cities with verified bearings.

#### 8.8.4 Location and city
- Location card, shown above the prayer times: "Kashmir" (the chosen city name) with a chevron. Tapping opens the city picker (search over the bundled city list), with "Use my location" at the top.
- Location is used only when the user taps "Use my location". The coordinates are stored on the device and never sent anywhere.

#### 8.8.5 Prayer times
- Card, 16dp radius, `Surface`, 20dp padding.
- Header row: "Today" in `SectionTitle`, the Gregorian date and the Hijri date below in `Caption` ("6 Dec 2026 • 20 Jumada al-Thani 1448" format, computed), right: the city name with a small pin icon and chevron.
- Five prayer columns with a sunrise line below: Fajr, Dhuhr, Asr, Maghrib, Isha. Each shows an icon (dawn, sun, afternoon sun, sunset, moon, as outlined vectors), the prayer name in `Label`, the time in `SectionTitle` ("5:12"), and AM/PM in `Caption`.
- The current or next prayer column has a `PrimarySoft` background and a 16dp radius.
- Times are computed offline for the chosen city, date, and calculation method. Times are shown in the device's 12-hour or 24-hour format setting.
- Sunrise is shown as a small line under the row in `Caption`: "Sunrise 6:34 AM".
- Prayer notifications: optional, in Settings, using local notifications at the prayer time (no network).

#### 8.8.6 Verse of the day
- Card, `Surface`, 16dp radius, 16dp padding, with a 96dp hand-drawn mosque outline on the left in `Primary` at 60% opacity (vector).
- The verse text is the translation from the user's chosen translation, in `QuoteText`, followed by "Quran {surah}:{ayah}" in `Caption`.
- Selection: the verse is taken from the verified Qur'an database by the fixed rotation in D8. It does not change randomly. Tapping the card opens the reader at that ayah.
- If no translation is installed, show the Arabic text in `QuranText` size 22sp with the reference below.

#### 8.8.7 Empty and error states
- Location denied: prayer times use the chosen city, with a note "Using {city}. Turn on location for your exact position." The screen never shows a blank or an error.
- No city chosen and location denied: the picker opens automatically with the message "Choose your city to see prayer times."

### 8.9 Audio

#### 8.9.1 AudioHome
- Top bar: "Audio" `ScreenTitle`, back button.
- Section "Reciter": a card showing the selected reciter's name and style (for example "Mishary Rashid Alafasy • Murattal"). Chevron opens the reciter list. Only reciters with downloaded audio are marked "Downloaded". Others show a download icon.
- Section "Surah": the same 114-row list as 8.3, each row with a download state icon: not downloaded (outlined cloud), downloading (progress ring), downloaded (filled check in `Primary`).
- Tap a downloaded surah: opens AudioPlayer and starts playback at ayah 1.
- Tap a not-downloaded surah: shows a sheet "Download {surah} ({size})" with "Download" primary and "Cancel". Download runs in the background.
- Storage row at the bottom: "Downloaded audio: {size}" with "Manage" opening Downloads.

#### 8.9.2 Audio Player (full screen)
- Top bar: chevron down (minimise to mini player), surah name and reciter name, more icon.
- Current ayah: the Arabic text of the current ayah in `QuranText` 26sp, centred, on a `Paper` card, 16dp radius, with the ayah reference.
- Progress: a 4dp `Primary` slider showing position within the current surah, with elapsed and remaining time in `Caption` at each end.
- Controls row, centred, evenly spaced:
  - Previous ayah (icon), next ayah (icon).
  - Play/pause: 64dp `Primary` circle, white glyph.
  - Repeat: off, ayah, surah (tap cycles, label below in `Caption`).
  - Speed: "1.0x" text button, cycles 0.75x, 1.0x, 1.25x, 1.5x.
- Bottom row: "Follow in reader" toggle; "Auto-advance to next surah" toggle (default on).
- Playback is background-capable with a foreground notification showing surah and ayah, and lock-screen controls.
- Audio is never played without a visible stop control in the notification and on the screen.

#### 8.9.3 Downloads
- List of downloaded reciter and surah packs, each with size and a delete button (confirm dialog: "Delete this audio? You can download it again.").
- Pause, resume, and cancel for active downloads.
- Downloads run only on Wi-Fi by default. A setting "Allow mobile data for downloads" turns this off.
- Every file's SHA-256 is verified before it is marked as downloaded. A failed check deletes the file and shows "The download was incomplete. Try again."

#### 8.9.4 Mini player
- A 64dp bar above the tab bar, `Surface`, 1dp top divider, shows surah and ayah, play/pause, and close. Tapping the bar opens AudioPlayer.
- Appears only while audio is loaded.

### 8.10 Bookmarks

- Top bar: "Bookmarks" `ScreenTitle`, back button.
- List grouped by surah. Each row: surah number chip, "Al-Baqarah 2:2" in `Body`, the Arabic ayah text truncated to one line in `Caption`, and the date saved.
- Tap: opens the reader at the bookmarked ayah. Swipe left: delete with undo snackbar.
- Empty state: a hand-drawn bookmark vector, "No bookmarks yet", "Tap the bookmark icon in the reader to save a place." No button.

### 8.11 Notes

- Top bar: "Notes" `ScreenTitle`, back button.
- List grouped by surah. Each note: reference, the note text in `Body` (two lines max), date.
- Tap: opens the note editor (full screen, text field, Save and Cancel, the ayah text shown above the field).
- Notes are plain text. No formatting, no AI suggestions.
- Empty state: "No notes yet", "Add a note from the reader to remember a reflection." No button.

### 8.12 Search

- Top bar: back button, search field (56dp, `Chip` fill, 16dp radius, placeholder "Search the Qur'an").
- Keyboard: Arabic and English keyboards supported. An option "Search in Arabic" and "Search in translation" as two chips.
- Search types:
  - Arabic text: matched against the normalised Arabic text (Section 10.3). The user can type with or without harakat and with any alef form.
  - Reference: "2:255" or "Al-Baqarah 255" jumps directly to the ayah.
  - Translation: searches the installed translation, if any.
- Results: each row shows the reference (for example "Al-Baqarah 2:255"), the matched ayah with the matching words in `PrimarySoft` highlight, and the page number.
- Results are paged in groups of 50 and load as the user scrolls.
- Search runs off the main thread with a 200ms debounce. The result count is shown above the list.
- Empty states: "No matches for '{query}'. Try a different word or a shorter search." Never an AI suggestion.

### 8.13 Settings [Reference 3, left]

- Top bar: back button, "Settings" `ScreenTitle` centred, search icon button (searches settings labels).
- Profile card at the top: the app emblem (hand-drawn vector in a 56dp circle), "Quran App" in `SectionTitle`, "Read • Listen • Live" in `Caption`. Taps to About.

Sections, each with a `Surface` card, 16dp radius, rows 52dp, dividers inset 16dp. Section headers in `Caption`, `TextSecondary`, above each card.

**Appearance**
- Theme: Light, Dark, or System. Default Light. Chevron opens a picker. (This applies to the whole app. Night mode in the reader is separate.)
- Font size: Small, Medium, Large, Extra Large. Applies to Text mode Qur'an and translation. Default Medium.
- Reading mode: Mushaf or Text. Default Mushaf.
- Page view: Single Page or Two Pages (landscape only).
- Night mode: switch. Applies to the reader.
- Keep screen on: switch, default on.

**Audio & Recitation**
- Reciter: name, chevron, opens reciter list (only reciters with permissions).
- Auto Play: switch. When on, the next surah starts automatically.
- Playback speed: 0.75x to 1.5x. Default 1.0x.
- Follow audio in reader: switch, default on.
- Downloads: chevron, opens Downloads.
- Allow mobile data for downloads: switch, default off.

**Translation & Text**
- Translation: language and translator, chevron, opens Translation (8.13.2).
- Tafsir: chevron, opens tafsir pack manager.
- Show translation in Text mode: switch, default on.

**Prayer & Qibla**
- Calculation method: chevron, picker (8.13.3).
- Asr method: Standard (Shafi'i, Maliki, Hanbali) or Hanafi. Default Standard.
- Time format: 12-hour or 24-hour. Default follows the device.
- Prayer notifications: switch, default off. When on, a choice of which prayers to alert for.
- Location: "Use my location" and "Choose city".

**General**
- Notifications: switch (prayer notifications and audio downloads complete).
- Language: English or العربية, switches the interface and layout direction immediately.
- Backup & Restore: "Export bookmarks and notes" (creates a JSON file via `ACTION_CREATE_DOCUMENT`) and "Import" (`ACTION_OPEN_DOCUMENT`). Export and import never include the Qur'an text or audio.
- Storage: "Page images" (installed size), "Audio" (downloaded size), "Clear audio cache" (confirm).

**About**
- "About Quran App": version (from BuildConfig, format "1.0.0"), chevron to About (8.14).

### 8.13.2 Translation
- List of installed translations, each with language, translator, and license. A radio selects the active one.
- "Download more" lists translations available for download. Each shows its size and license. Downloads are verified by checksum.
- Translation can be "None". In that case the Text mode shows Arabic only.

### 8.13.3 Calculation Method
- A list of the published methods (Section 3, Prayer calculation). Each shows the region it is commonly used in, in one line.
- Selecting one recomputes today's prayer times immediately.

### 8.14 About
- App name, version, build date.
- Sources: Tanzil project (Uthmani text, Creative Commons Attribution 3.0), King Fahd Glorious Qur'an Printing Complex (page images, with the permission reference), reciters (per reciter with name and permission reference), translators, GeoNames (city data, CC BY 4.0), fonts (OFL, KFGQPC terms).
- Open-source licenses screen.
- Privacy: "No account. No ads. Your reading, notes, and location stay on this device."
- Feedback: opens an email draft to the developer address in strings.xml.

---

## 9. Offline and Network Behaviour

| Feature | Offline | Network needed |
|---|---|---|
| Read Mushaf pages | Yes | No |
| Read Text mode | Yes | No |
| Search (Arabic, reference) | Yes | No |
| Search (translation) | Yes, if translation installed | No |
| Bookmarks, notes, progress | Yes | No |
| Prayer times | Yes | No |
| Qibla compass | Yes | No |
| Verse of the day | Yes | No |
| Listen to downloaded audio | Yes | No |
| Download audio | No | Yes (Wi-Fi by default) |
| Download translations and tafsir | No | Yes |
| App update | No | Yes (Play Store) |

Rules:
- First launch after install: all core features work immediately, using the install-time page pack and the bundled database. No download is required to read.
- The app never blocks a screen waiting for the network.
- When offline, download buttons show "Connect to the internet to download this." and never fail silently.

---

## 10. Data Model

### 10.1 `quran.db` (read-only, shipped)

- `surah`: `id` (1 to 114, primary key), `nameArabic`, `nameEnglish`, `nameTransliteration`, `ayahCount`, `revelation` (Meccan or Medinan), `startPage`, `startJuz`.
- `ayah`: `globalIndex` (1 to 6236, primary key), `surahId`, `number` (ayah within surah), `page` (1 to 604), `juz` (1 to 30), `hizb`, `textUthmani`, `textNormalized`, `isSajdah` (boolean), `sajdahType`.
- `ayah_box`: `ayahGlobalIndex`, `page`, `x`, `y`, `width`, `height` (normalised 0 to 1 coordinates on the page image; a single ayah may have several boxes across lines). Used for tap and highlight on Mushaf pages.
- `page`: `page` (1 to 604, primary key), `juz`, `firstAyahGlobalIndex`, `imageFile` (for the install-time pack).
- `translation_ayah`: `translationId`, `ayahGlobalIndex`, `text` (only for installed translations; each translation is its own file or table).
- `search_fts`: FTS4 virtual table over `textNormalized` with `ayahGlobalIndex`.

Indexes: `ayah(surahId, number)`, `ayah(page)`, `ayah_box(page)`.

### 10.2 `user.db` (read-write)

- `bookmark`: `id`, `ayahGlobalIndex` (nullable), `page`, `createdAt`. Unique on `ayahGlobalIndex` and on `page` where ayah is null.
- `note`: `id`, `ayahGlobalIndex`, `text`, `createdAt`, `updatedAt`.
- `progress`: single row: `lastAyahGlobalIndex`, `lastPage`, `updatedAt`.
- `download`: `id`, `kind` (AUDIO, TRANSLATION, TAFSIR), `packId`, `path`, `sizeBytes`, `sha256`, `status`, `updatedAt`.
- `history` (optional): last 20 surahs opened, for quick return.

### 10.3 Arabic text normalisation (for search)
Applied to both the stored index and the user's query:
1. Remove harakat and Qur'anic marks (tashkeel and the small Quranic signs), U+0610–U+061A, U+064B–U+065F, U+0670, U+06D6–U+06ED.
2. Unify alef forms: أ إ آ ٱ → ا.
3. Unify ya and alef maqsura: ى → ي.
4. Unify ta marbuta and ha at word end: ة → ه (for search only).
5. Remove tatweel (ـ).
6. Trim and collapse spaces.
The display text is never normalised. Only the search index uses normalised text.

Tests: normalisation of 50 known query-and-result pairs.

---

## 11. Architecture

```
com.quranapp
├── QuranApp.kt                  // @HiltAndroidApp
├── MainActivity.kt
├── ui/
│   ├── theme/                   // Color, Type, Shape, Dimens, Theme
│   └── components/              // TopBar, IconButtonCircle, SurahRow, PrimaryButton,
│                                // BottomTabBar, MiniPlayer, SegmentedControl, CardSection,
│                                // ActionTile, PrayerColumn, CompassView, EmptyState,
│                                // ProgressRing, ArabicText, AyahHighlightOverlay
├── navigation/                  // NavHost, Routes
├── feature/
│   ├── splash/
│   ├── welcome/
│   ├── home/
│   ├── quran/                   // Surah, Juz, Page tabs
│   ├── reader/                  // Mushaf and Text readers, ReaderSheet, AyahSheet
│   ├── qibla/                   // Compass and prayer times
│   ├── audio/                   // AudioHome, AudioPlayer, Downloads, MiniPlayer
│   ├── bookmarks/
│   ├── notes/
│   ├── search/
│   ├── settings/
│   ├── translation/
│   └── about/
├── data/
│   ├── quran/                   // QuranDatabase (read-only), SurahDao, AyahDao, PageDao, SearchDao
│   ├── user/                    // UserDatabase, BookmarkDao, NoteDao, ProgressDao, DownloadDao
│   ├── prefs/                   // AppPreferences
│   ├── download/                // ResumableDownloader, Sha256Verifier, WorkManager workers
│   └── location/                // LocationSource, CityRepository
├── domain/
│   ├── model/                   // Surah, Ayah, Page, Bookmark, Note, PrayerTimes, Qibla
│   └── usecase/                 // NormalizeArabic, ComputePrayerTimes, ComputeQiblaBearing,
│                                // VerseOfTheDay, ResolveAyahTap, BuildSearchQuery
├── audio/                       // PlaybackService (MediaSessionService), PlaylistBuilder
├── sensors/                     // CompassSensor (rotation vector, low-pass)
└── di/                          // Modules
```

---

## 12. Behaviour Rules by Feature

### 12.1 Continue reading
- Saved on every page change in the Mushaf reader and every ayah change in the Text reader and audio player.
- Home card reads `progress` on resume.

### 12.2 Bookmarks
- Toggle for the current ayah in Text mode or the current page in Mushaf mode.
- Tapping the bookmark icon shows a snackbar "Bookmark added" or "Bookmark removed" with an Undo action for 4 seconds.

### 12.3 Notes
- One note per ayah. Editing an existing note loads its text.
- Saving empty text deletes the note after confirmation.

### 12.4 Audio playback
- One `ExoPlayer` instance, managed by `PlaybackService`.
- Playlist is built per surah, one item per ayah, using the downloaded reciter files.
- Auto-advance to the next surah when "Auto Play" is on and the next surah is downloaded. If it is not downloaded, playback stops and shows "Next surah is not downloaded."
- Ayah repeat and surah repeat supported. Repeat counts beyond one (for example "repeat 3 times") are not in v1.
- Audio focus: pause on phone call, resume only if the user had been playing.
- Headphone unplug pauses playback.

### 12.5 Downloads
- Resumable with HTTP range requests. Files stored in app-specific external or internal storage, not shared storage.
- Source host and file names are fixed in the approved catalogue; the app does not accept arbitrary URLs.
- Each completed file is hashed and compared with the catalogue value before it is marked complete.

### 12.6 Reciter catalogue
- Shipped as a JSON file in the app with: reciter name, style, host base URL, file pattern, per-surah file list with sizes and SHA-256, and a permission reference string.
- Updated by app update only, to keep the audio sources under review.

### 12.7 Prayer times
- Computed with the solar position method for Fajr and Isha angles defined by the chosen calculation method, Dhuhr at solar noon, Asr by shadow length (Standard or Hanafi), Maghrib at sunset, and sunrise at the sun's upper limb.
- High-latitude adjustment: if the sun does not set or rise at the chosen angle (for example in Northern Europe in summer), use the middle-of-the-night rule for Fajr and Isha and show a small note in Settings.
- Recomputed at midnight, on city change, on method change, and when the app returns to the foreground after a date change.

### 12.8 Qibla compass
- Uses rotation vector sensor. If absent, uses accelerometer plus magnetometer.
- If the device has no compass sensor, the screen shows the bearing as text only with the note "This device has no compass. Use the bearing with a map or a known direction." and never shows a broken dial.
- Calibrate prompt: when accuracy is low, show "Move your phone in a figure eight to calibrate." once per session.

### 12.9 Verse of the day
- Index = day of the year modulo 6236, mapped to `globalIndex` from 1 to 6236. This is deterministic and published in About.

### 12.10 Reader gestures
- Single tap toggles bars. Double tap zooms. Long press selects an ayah. Swipe pages.
- Gestures never conflict with the system back gesture; the reader keeps its edges clear by 24dp.

### 12.11 Night mode
- Overlay on the page image, dark neutral background in the reader, and the top and bottom bars take the dark neutral colour. Tab bar stays as in the app theme.

---

## 13. Verification (Before Every Release)

### 13.1 Qur'an text checks (release blockers)
- 114 surahs, 6,236 ayahs, 30 Juz, 604 pages present in the database.
- SHA-256 of the Uthmani text file equals the publisher's published value.
- Each surah's ayah count matches its metadata.
- Spot-check: Al-Fatiha 1:1 and 1:7, Al-Baqarah 2:255 (Ayat al-Kursi), An-Nas 114:6, against the printed Madani Mushaf page.
- Every ayah has at least one `ayah_box` on its correct page.
- No Arabic character outside the approved Arabic blocks appears in Qur'an text.

### 13.2 Human proofreading
- Before first release and before any text update, at least two qualified reviewers who know the Qur'an in Arabic check every page of the Text mode against the printed Madani Mushaf, and the page images against the printed copy.
- Reviewers sign a dated record stored in `/review`. Any discrepancy blocks the release until resolved.

### 13.3 Page image checks
- All 604 pages present.
- Page number printed on each image matches the page index.
- Each page's first ayah matches the `page` table.
- A sample of 30 pages checked by eye at 100% zoom on a phone-sized screen.

### 13.4 Prayer and Qibla checks
- Prayer times for three test cities (for example Makkah, London, and Srinagar) on three dates match a published timetable for the selected method within 1 minute.
- Qibla bearings for three cities match a published value within 1 degree.

### 13.5 Audio checks
- Every audio file's SHA-256 matches the catalogue.
- Each reciter's permission reference is recorded in `/licenses`.
- Playback test on each reciter for the first ayah of Al-Fatiha and the last ayah of An-Nas.

---

## 14. Accessibility

- Every icon button has a content description in the active language.
- Touch targets at least 48dp, including tiles, chips, and bar buttons.
- Text scales to 200% without clipping. Test at 1.0×, 1.3×, and 2.0×.
- Contrast: text meets WCAG AA. `TextTertiary` is for placeholders only.
- TalkBack reads each surah row as "Surah 2, Al-Baqarah, 286 verses, Medinan".
- Arabic text is read with the Arabic language tag so the screen reader uses the right voice.
- Reduce motion turns off the page slide and sheet animation.
- Colour is never the only signal. Selected states also use a check or bold text.
- Large text mode is available in Settings: Extra Large sets Text mode Qur'an to 40sp.

---

## 15. Localisation

- Interface: English and Arabic (full RTL).
- Translations: as installed by the user.
- Numbers: Arabic-Indic numerals (٠١٢٣٤٥٦٧٨٩) when the interface is Arabic, Western numerals when English. Ayah numbers in the Mushaf are printed in the page image and are not re-rendered.
- Dates: device locale. Hijri date always shown with the Arabic month name in Arabic and the transliterated name in English.
- All strings in `strings.xml` (English) and `strings.xml (ar)`.

---

## 16. Performance

- Cold start to Home: under 1.5 seconds on a mid-range device, excluding the splash minimum.
- Page change in the Mushaf reader: under 150ms to show the next page when it is already cached; under 350ms otherwise.
- Surah list scroll: 60fps with 114 rows.
- Search results for a 2-word query: under 300ms.
- Memory: at most 3 page bitmaps in memory at a time in the Mushaf reader.
- Audio start: under 1 second from tap for a downloaded ayah.
- StrictMode enabled in debug. No disk or network on the main thread.

---

## 17. Security and Privacy

- No internet permission is needed for core features. The manifest declares `INTERNET` only for downloads and app updates, with `ACCESS_NETWORK_STATE` to check connectivity.
- Location: coarse by default; fine only if the user chooses it for an accurate Qibla. Permission is requested only on the user's tap.
- No analytics, advertising identifiers, or third-party trackers.
- Crash reporting, if used, must exclude reading content, notes, bookmarks, and location.
- Backup: `allowBackup` is true only for `user.db` and DataStore; `quran.db` and page packs are excluded from cloud backup because they are reinstalled.
- Downloads are fetched only from the approved catalogue host over HTTPS, and every file is verified.
- Notes and bookmarks are stored in app-private storage.

---

## 18. Testing

### 18.1 Unit tests
- Arabic normaliser: 50 query-result pairs.
- Qibla bearing: three known cities within 1 degree.
- Prayer times: three cities, three dates, three methods, against published values within 1 minute.
- Hijri conversion: known dates.
- Verse of the day: deterministic index for specific dates.
- Download verifier: correct and corrupted files.
- Repositories: Room in-memory tests for bookmarks, notes, progress.

### 18.2 UI tests (Compose)
- Splash advances to Home (returning user) and Welcome (first launch).
- Home: continue card opens the saved page; each quick access tile navigates; surah row opens ayah 1.
- Reader: page swipe changes page; tap toggles bars; ayah tap opens action sheet; Go to Page validates input 0, 605, and 300.
- Reader sheet: each of the eight actions works or shows its documented message.
- Search: Arabic query with and without harakat returns the same results; reference "2:255" opens the correct ayah.
- Audio: downloaded surah plays; not-downloaded surah shows download sheet; offline download shows the offline message.
- Settings: each toggle persists after restart; language switch changes layout direction.

### 18.3 Device matrix
- Android 8.0 (API 26), 10, 12, 13, 14, 15 (API 35).
- Phones: 360 × 780 dp, and 412 × 915 dp (Pixel 8 size used for reference comparison).
- Tablet: 600 dp and wider uses two-column surah list and a two-page Mushaf option in landscape.
- Font scale 1.0×, 1.3×, 2.0×.
- Run offline (airplane mode) for the full core flow on the device matrix.

### 18.4 Screenshot comparison
- Screenshot tests per screen at 412 × 915 dp, compared with the references after excluding status bar and navigation areas. Differences larger than 1% of pixels are reviewed by a designer and either fixed or recorded as a decision in Section 2.

---

## 19. Build Order

1. Content pipeline: build `quran.db`, page pack, and the verification report. Do not continue until Section 13.1 passes.
2. Theme, fonts, components.
3. Navigation and Splash with real database readiness.
4. Mushaf reader with page pack, gestures, page change, progress saving.
5. Tap-to-ayah with `ayah_box` data, ayah sheet, bookmarks, notes.
6. Home and Quran tab (surah, Juz, page lists).
7. Search with normalisation and FTS.
8. Text reader with translation.
9. Qibla and prayer times (computation first, then UI).
10. Audio: catalogue, downloads, playback service, mini player, player screen.
11. Settings, About, Backup and Restore, Welcome.
12. Accessibility, RTL, Arabic interface pass.
13. Performance pass, device matrix, offline pass, proofreading sign-off (Section 13.2).
14. Release build and store listing.

---

## 20. Release

- `versionName "1.0.0"`, `versionCode 1`.
- Signing: Play App Signing. Keystore never committed.
- R8 and resource shrinking enabled. Release build passes all tests in Section 18.
- Play listing: app name "Quran App", category Books & Reference, content rating completed, data safety: no data collected, no data shared, all processing on device, privacy policy URL.
- Screenshots come from the built app only. Mock-ups are not used as store screenshots.
- Staged rollout: 10%, then 50%, then 100%, with crash and ANR monitoring.

---

## 21. What Is Explicitly Not in This App

- No AI chatbot, AI summary, AI tafsir, AI translation, or AI-generated image or audio.
- No neon, glow, sunset gradients, glassmorphism, or animated backgrounds.
- No social features, leaderboards, streaks, points, or badges.
- No ads, in-app purchases for Qur'an text, or paywalls on core reading.
- No user accounts.
- No quizzes, gamification, or push marketing.

---

## 22. Known Limits (Stated in the App's About Screen)

- Page images depend on the licensed Mushaf source. If a page is missing from the pack, the app shows the reinstall message; it never shows a substitute.
- Audio is available only for reciters whose publishers permit download. Other reciters are not offered.
- Translations and tafsir are optional and limited to those with permitted licenses.
- Prayer times are calculated and may differ by a minute from a local mosque timetable. Users should follow their local mosque or authority for official times.
- The compass depends on device sensors and calibration. Results near metal or magnets may be less accurate.

---

## 23. Final Acceptance Checklist

- [ ] All 604 Mushaf pages present, correct, and proofread against a printed copy.
- [ ] Quran text verified by checksum and by two qualified reviewers, with the signed record stored.
- [ ] Splash, Home, Quran tab, Mushaf reader, Text reader, Reader Sheet, Ayah Sheet match the references in layout, with the decisions in Section 2.
- [ ] Qibla and prayer times computed offline and verified against published values.
- [ ] Audio plays from downloaded files with background playback and lock-screen controls.
- [ ] Search works with and without harakat and by reference.
- [ ] Bookmarks, notes, and reading progress persist across restarts.
- [ ] Every screen works in airplane mode.
- [ ] Arabic interface renders right to left throughout.
- [ ] No AI-generated content or imagery anywhere in the app.
- [ ] Accessibility, font scaling, and device matrix pass.
- [ ] Release build passes all tests and all licenses are in `/licenses`.
