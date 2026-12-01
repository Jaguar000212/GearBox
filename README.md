<div align='center'>
  <img src="docs/icon.svg" width="96" height="96" alt="GearBox icon" />
  <h1>GearBox</h1>
  <img src="https://img.shields.io/github/v/release/Jaguar000212/GearBox" alt="release badge" />
</div>

GearBox is the Kotlin + Jetpack Compose rewrite of the original Java
[Tool-Kit](https://github.com/Jaguar000212/Tool-Kit) Android app — a suite of handy mini-tools.

<br clear="left" />

## Tools

`main` contains **62 tools in seven categories**. Published APKs reflect their own source
revision and may contain fewer tools or an earlier layout.

| App category | Count | Tools |
| --- | ---: | --- |
| Calculators | 11 | Average Calculator, Geometry Calculator, Percentage Calculator, Ratios, BMI Calculator, Number to Words, Number to Roman, Decimal to Fraction Converter, Aspect Ratio & Image Size, Decision Matrix, Scientific Calculator |
| Money | 6 | Loan Calculator, Tip Calculator, Discount Calculator, GST / Tax Calculator, Fuel Cost Calculator, Bill Splitter |
| Time | 9 | Age Calculator, Date Calculator, Days Until, Counter, Deadline & Milestone Planner, Time Zone Converter, Business-day Planner, Focus Timer, Timer / Stopwatch |
| Utilities | 11 | Base Converter, Morse / Binary Translator, Image Studio, Code Formatter, Text Diff, Color Blend, Color Picker, Text Tools, Password Generator, Hash Generator, QR Code Generator |
| Games | 7 | Tambola Numbers, Spin the Bottle, Rock Paper Scissors, Dice Roll, Tic-tac-toe, Scoreboard, Chess Scoreboard |
| Random | 4 | Random Number Generator, Flip Coin, 1 of 2, Team / Name Picker |
| Device | 14 | Unit Converters, Bubble Level, Barcode / QR Scanner, Magnifier, Sensor Checker, Proximity Checker, Barometer / Altitude Estimate, Battery Information, Pitch Tuner, Sound-level Meter, Light Meter, Compass, Flashlight, Screen Ruler |

The [UI redesign walkthrough](docs/tool-ui-redesign.md) groups the same tools by screen pattern,
not by the app's navigation categories. See the [documentation index](docs/README.md) for setup,
testing, privacy, and release guides.

## Features

- **Local tool memory**: opt-in bounded history, remembered modes/results, and explicit
  presets/workbench saves. See [refresh scope and privacy details](docs/toolbox-refresh.md) for
  supported flows and retention limits.

- **Jetpack Compose** UI with Material 3 and dynamic colour (Android 12+).
- **Navigation Compose** single-activity architecture. Each tool is a `Tool` entry that owns its
  own screen composable, so the nav graph is a one-line loop over the tool registry rather than
  a `composable(...)` call per tool.
- **Home screen**: tools grouped by category, with a search field and category filter chips;
  tap a tool to open it, long-press to see its description.
- **Favourites** persisted with `SharedPreferences`, with ordering and dynamic launcher shortcuts.
- **Recent tools** provide quick access to the five most recently used tools.
- **Home-screen widgets** for Counter and Timer / Stopwatch.
- **Persistent tool state**: selected tools store state beyond the lifetime of their navigation
  destination. `rememberSaveable` supports saved-state restoration, but it is not durable storage.
  Tools where losing progress would actually hurt (Tambola's called numbers, Counter, RPS's tally,
  the Timer/
  Stopwatch, Color Picker's saved palette, both scoreboards) persist through a small generic
  `SimplePrefsStore` key-value layer backed by `SharedPreferences`.
- **Result actions**: eligible outputs offer explicit Copy and Share. Sensitive content may require
  review, and some live device readings do not offer retention or sharing.
- **Settings / About** screen.

## Architecture

```
com.jaguar.gearbox
├── MainActivity.kt          # Nav host (one loop over Tools.all), bottom navigation, snackbar
├── data/
│   ├── Tool.kt              # Tool model (name/icon/route/category + its own @Composable content)
│   ├── Tools.kt             # Tool registry + routes (was ToolList.java)
│   ├── FavoritesStore.kt    # SharedPreferences-backed favourites
│   ├── ScoreboardStore.kt / ChessMatchStore.kt   # Per-feature persistence
│   └── SimplePrefsStore.kt  # Generic key-value persistence for simpler per-tool state
├── logic/                   # Pure, unit-tested functions extracted out of UI files
│                             # (number-to-words, BMI, ratios, decimal↔fraction, RGB↔HSL, ...)
└── ui/
    ├── components/           # ToolCard, ToolScaffold, ResultCard, DecimalField, ValueRow, ...
    ├── screens/              # Home (search + grouping), Favorites, Settings
    └── tools/                # One composable per tool + clipboard/share helpers
```

## Testing

The [CI workflow](.github/workflows/ci.yml) runs on pull requests, pushes to `main`, and
manual dispatch. Full validation builds debug, debug-instrumentation and unsigned release APKs
and runs JVM tests and lint. Eligible docs-only PRs run the lightweight policy gate. Selected
Image Studio changes run focused API 30 emulator tests; the full phone walkthrough is manual.
CI does not sign or publish releases. See the [testing guide](docs/testing-guide.md).

Run the same checks locally:

```bash
bash ./gradlew --continue :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :app:testDebugUnitTest :app:lintDebug
```

Pure logic (number-to-words, BMI, ratio simplification, decimal↔fraction, RGB↔HSL, random-range
generation) lives in `logic/` and is covered by JVM unit tests under `app/src/test`:

```bash
./gradlew testDebugUnitTest
```

On a connected Android 11+ device or emulator, run instrumentation separately:

```bash
bash ./gradlew :app:connectedDebugAndroidTest
```

Run the [physical-device checklist](docs/testing-guide.md#gearbox-ui-refresh-device-check) for
camera, microphone, sensors, and accessibility.

## Build

Prerequisites: JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. Point Android Studio,
`ANDROID_HOME`, or an untracked `local.properties` at your SDK. The checked-in wrapper uses
Gradle 8.10.2; the first build needs network access to download Gradle and dependencies.
The app supports Android 11 (API 30) and newer.

Open in Android Studio and run the `app` configuration, or:

```bash
./gradlew assembleDebug
```

A release build is minified and resource-shrunk (`isMinifyEnabled` / `isShrinkResources`):

```bash
./gradlew assembleRelease
```

Debug builds install as `com.jaguar.gearbox.beta` with a `-b` version suffix, alongside
production `com.jaguar.gearbox`.

Locally this produces an **unsigned** release APK. Signing only kicks in when `KEYSTORE_PATH`,
`KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` are set in the environment — see
[Releasing](#releasing) below.

## Releasing

Stable and beta version tags trigger [Release](.github/workflows/release.yml) and create
signed GitHub **drafts** for owner review. The rolling **Preview** is separate and updates
only when the Developer Preview workflow is manually run on `main`. There is no automatic
Preview publication after a merge. See the [release checklist](docs/releases.md) and
[Preview guide](docs/preview-testing.md) for signing, naming, and update checks.

### Launch screen

Settings → Launch screen chooses Home or Favorites for a fresh app session (Home by
default). Changing it does not move the current screen. Returning to an existing task
restores its navigation state; shortcuts and clock notifications continue opening their
intended tool, with the session's launch tab underneath for Back navigation.
