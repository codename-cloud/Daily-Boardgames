<div align="center">

# Daily Boardgames

**Eight timeless card, logic, and word classics in one clean, ad-free Android app.**

[![Platform](https://img.shields.io/badge/Platform-Android%20(API%2024%2B)-16A34A?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Material 3](https://img.shields.io/badge/UI-Material%20Design%203-1D4ED8?style=flat-square)](https://m3.material.io)
[![Version](https://img.shields.io/badge/Version-3.2.x-F59E0B?style=flat-square)](version.properties)

<br />

<img src="docs/images/home-screen.png" alt="Daily Boardgames home screen" width="280" />

</div>

---

## Overview

**Daily Boardgames** brings eight classic tabletop favorites together behind a fast, cohesive home screen with daily win tracking, automatic game resume, crisp synthesized audio, tactile haptics, and deep customization. Every game supports portrait and landscape orientations, adapts gracefully from compact phones to tablets and foldables, and works completely offline.

---

## Games Included

### Card Games

<p align="center">
  <img src="docs/images/solitaire.png" alt="Solitaire in-game screenshot" width="220" />
  &nbsp;&nbsp;
  <img src="docs/images/freecell.png" alt="FreeCell in-game screenshot" width="220" />
  &nbsp;&nbsp;
  <img src="docs/images/spider-solitaire.png" alt="Spider Solitaire in-game screenshot" width="220" />
</p>

| Game | Modes & Highlights |
| :--- | :--- |
| **Solitaire** | Classic Klondike with **Draw 1** and **Draw 3**, undo, single-tap auto-move, smooth **Auto-Finish**, deal replay from the reset dialog, and customizable card backs and felt tables. |
| **FreeCell** | Open-board strategy with all cards visible, optional **Auto-Move to Foundation**, single-tap auto-move, undo, clear toast feedback explaining blocked moves, deal replay from the reset dialog, and customizable table felt. |
| **Spider Solitaire** | **1 Suit**, **2 Suits**, and **4 Suits** modes with undo, an intelligent two-phase **Auto-Finish** solver, smooth gliding animations, empty-column draw reminders, deal replay from the reset dialog, and custom card backs and felt. |

---

### Logic & Word Puzzles

<p align="center">
  <img src="docs/images/minesweeper-dark.png" alt="Minesweeper Expert dark mode screenshot" width="220" />
  &nbsp;&nbsp;
  <img src="docs/images/sudoku.png" alt="Sudoku in-game screenshot" width="220" />
  &nbsp;&nbsp;
  <img src="docs/images/nonogram.png" alt="Nonogram in-game screenshot" width="220" />
</p>

<p align="center">
  <img src="docs/images/word-guess.png" alt="Word Guess in-game screenshot" width="220" />
  &nbsp;&nbsp;
  <img src="docs/images/word-connect.png" alt="Word Connect in-game screenshot" width="220" />
  &nbsp;&nbsp;
  <img src="docs/images/minesweeper-light.png" alt="Minesweeper Beginner light mode screenshot" width="220" />
</p>

| Game | Modes & Highlights |
| :--- | :--- |
| **Minesweeper** | Orientation-aware **Beginner** (`9×16` / `16×9`), **Intermediate** (`12×21` / `21×12`), **Expert** (`16×30` / `30×16`), and **Custom** boards, with optional satisfied-number dimming, neighbor highlighting, and over-flag warnings. |
| **Sudoku** | **Easy**, **Medium**, **Hard**, and **Expert** puzzles featuring pencil notes, erase, undo, remaining digit counts, optional action swapping, and left/right-handed control layouts. |
| **Nonogram** | **5×5 Easy**, **10×10 Medium**, and **15×15 Hard** picture-logic grids with Fill/Cross tool toggling, zoom controls, smooth drag-stroke input, satisfied-clue feedback, and optional mistake checking. |
| **Word Guess** | **Standard**, **Hard**, and multi-round **Hurdle** modes with color-coded on-screen keyboard states and left/right-handed layout options. |
| **Word Connect** | **Progressive** or fixed **4–8 letter** word wheels paired with crossword-style boards, letter shuffling, skip option, and letter hints earned by discovering bonus words. |

---

## Themes, Daily Streaks & Quality of Life

<p align="center">
  <img src="docs/images/daily-streak.png" alt="Daily streak dialog" width="220" />
</p>

- **Daily Wins & Sweep Streaks** — Track daily wins per game, choose which games count toward your **Daily Sweep**, jump straight to your next unfinished game, and tuck extra games into a collapsible **Other Games** folder.
- **Six Curated Board Themes** — Switch between **Classic Slate**, **Warm Paper**, **Sage Meadow**, **Ocean Breeze**, **Midnight Indigo**, and **Velvet Berry**, paired with **System**, **Light**, **Dark**, and true **OLED Black** modes.
- **Selectable App Icons** — Choose from four adaptive launcher icons: *Circle Medallion*, *Rounded Squircles*, *Fanned Tiles*, and *Clover Crest*.
- **Balanced Audio & Haptics** — Procedurally synthesized sound effects leveled across all eight games, master volume control, and adjustable haptic strength.
- **Accessibility & Comfort** — Left/right-handed controls across supported games, compact home card mode (also automatic at larger font scales), optional timers and counters, keep-screen-on toggle, status bar hiding, and built-in welcome & per-game illustrated tutorials.
- **Stats, Backup & Updates** — All-games statistics overview, local backup and restore, and an integrated GitHub Releases update checker.

---

## Architecture & Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose with Material Design 3 & custom typography
- **State & Concurrency:** ViewModel, StateFlow (`collectAsStateWithLifecycle`), Kotlin Coroutines & Flow
- **Persistence & Networking:** SharedPreferences backup/restore, Moshi, OkHttp (for optional GitHub release checks)
- **Testing:** JUnit, Kotlinx Coroutines Test, Robolectric

```text
app/src/main/java/com/example/
├── MainActivity.kt        # App entry point, navigation & shared state wiring
├── home/                  # Adaptive launcher grid, Daily Sweep banner, stats & artwork
├── common/                # Settings, themes, streaks, audio, haptics, tutorials, updater
├── cards/                 # Shared playing card rendering, felt themes & glide/flip motion
├── solitaire/             # Klondike Solitaire engine, ViewModel & UI
├── freecell/              # FreeCell engine, ViewModel & UI
├── spider/                # Spider Solitaire engine, Auto-Finish solver, ViewModel & UI
├── minesweeper/           # Minesweeper logic, difficulty presets & UI
├── sudoku/                # Sudoku generator/validator, notes mode & UI
├── nonogram/              # Nonogram puzzle engine, drag-stroke input & UI
├── wordguess/             # Word Guess (Standard / Hard / Hurdle) engine & UI
├── wordconnect/           # Word Connect wheel & crossword puzzle engine & UI
└── ui/theme/              # Color palettes, typography & Material 3 theme
```

---

## Building Locally

### Prerequisites
- Android Studio (latest stable)
- JDK 21 (or compatible toolchain configured in Android Studio)
- Android SDK (API 36 compile/target, API 24 minimum)

### Build & Test Commands

```bash
# Build a debug APK
./gradlew assembleDebug

# Run local unit and Robolectric tests
./gradlew :app:testDebugUnitTest
```

### Automated Releases

This repository includes a GitHub Actions workflow (`.github/workflows/build-apk.yml`) that builds, verifies, and publishes signed APKs to GitHub Releases on pushes to `main` / `master` using semantic versioning sourced from `version.properties`.

---

## Documentation Assets

All README screenshots live under [`docs/images/`](docs/images/) so they stay completely separate from Android app resources and do not increase APK size.
