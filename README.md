<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/branding/ice_logo.svg" />
  <source media="(prefers-color-scheme: light)" srcset="docs/branding/ice_logo_light.svg" />
  <img src="docs/branding/ice_logo.svg" alt="Ice app icon" width="112" height="112" />
</picture>

# ice

**Stay cool. Climb faster. Own Codeforces & AtCoder.**

Your competitive programming edge in one clean space — track rating arcs, grind full contest ladders, verify live judge ACs in a tap, and never sleep through another rated round.

<p>
  <img src="https://img.shields.io/badge/Version-0.0.2--alpha-006493?style=for-the-badge&logo=android&logoColor=white" alt="Version 0.0.2-alpha" />
  <img src="https://img.shields.io/badge/Android-16%2B%20(API%2036)-006B5A?style=for-the-badge&logo=android&logoColor=white" alt="Android 16+" />
  <img src="https://img.shields.io/badge/Kotlin-2.2.10-6750A4?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.2.10" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-9C3D58?style=for-the-badge&logo=gnu&logoColor=white" alt="License GPL-3.0" /></a>
</p>

<p>
  <a href="#screenshots">Screenshots</a> •
  <a href="#features">Features</a> •
  <a href="#themes">Themes</a> •
  <a href="#build--verify">Build</a> •
  <a href="CONTRIBUTING.md">Contributing</a> •
  <a href="docs/ARCHITECTURE.md">Docs</a>
</p>

</div>

---

## Screenshots

<div align="center">
<table>
  <tr>
    <td align="center"><b>Dashboard</b></td>
    <td align="center"><b>Practice & Contest Ladder</b></td>
    <td align="center"><b>Contests & Spotlight</b></td>
    <td align="center"><b>Settings</b></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/dashboard.png" alt="Ice Dashboard showing Codeforces rating, sparkline, Bento stats, 365-day activity heatmap, and rating graph" width="210" /></td>
    <td align="center"><img src="docs/screenshots/practice.png" alt="Ice Practice mode showing Contest Context Ribbon, goal progress header, and grouped Contest Ladder queue" width="210" /></td>
    <td align="center"><img src="docs/screenshots/contests.png" alt="Ice Contests screen with countdown spotlight, Out-of-Range pill, and upcoming timeline" width="210" /></td>
    <td align="center"><img src="docs/screenshots/settings.png" alt="Ice Settings hub" width="210" /></td>
  </tr>
</table>
</div>

---

## Features

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>📊 Dashboard & Insights</h3>
      <ul>
        <li><b>Unified Profile Cards:</b> Live ratings, rank tiers, recent-form sparklines, and next-tier progress for Codeforces & AtCoder with quick <code>All | C | A</code> filtering.</li>
        <li><b>365-Day Heatmaps & Charts:</b> Activity heatmap, rating progression timeline, peak daily difficulty heatmap, and problems solved by rating tier.</li>
        <li><b>Platform Deep Dive:</b> Tap any rating card for <code>1W | 1M | 6M | 1Y | All</code> stats, estimated global percentile, consistency streaks, best contest rank, and tag breakdown.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🪜 Contest Ladder & Practice</h3>
      <ul>
        <li><b>Sequential Contest Ladder:</b> Work through every qualifying problem in order across <code>Div. 1–4</code>, <code>Educational</code>, <code>Global</code>, <code>ABC</code>, <code>ARC</code>, <code>AGC</code>, and <code>AHC</code> from any starting round.</li>
        <li><b>Smart Skip Rules:</b> Automatically handles rounds you joined live, problems already solved out-of-contest, or partially completed contests.</li>
        <li><b>Smart Mix & Revisit Deck:</b> Build tailored daily sets by difficulty & topic tags, bookmark tough problems into flashcards, and verify live ACs in one tap or via pull-to-refresh.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🔍 Full Problemset Explorer</h3>
      <ul>
        <li><b>Complete Archives:</b> Browse synced Codeforces & AtCoder problem catalogs in English out of the box.</li>
        <li><b>Independent Filters:</b> Isolated Codeforces (37+ tags with inline search) and AtCoder category filters, fast instant search, and Table or List layouts.</li>
        <li><b>Quick Actions:</b> Long-press any problem to inspect details, open in-app, or bookmark to your Revisit Deck.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>⏱️ Contests & Timely Alerts</h3>
      <ul>
        <li><b>Countdown Spotlight:</b> Dynamic hero spotlight with live registration checks and out-of-rating-range warnings.</li>
        <li><b>Smart Reminders:</b> Morning digests, 24h & 30m pre-contest alerts, ongoing live countdown notifications, and weekday practice nudges that skip automatically once you've hit your daily goal.</li>
        <li><b>Offline-First Speed:</b> Cached ratings, heatmaps, and problemsets launch instantly even offline.</li>
      </ul>
    </td>
  </tr>
</table>

---

## Themes

Personalize **ice** across **12 curated Light & Dark palettes** plus optional Android **Material You** dynamic colors—with customizable animation feel, haptic strength, and JSON backup/restore:

`Glacial Ice` • `Aurora Mint` • `Violet Nebula` • `Sunset Coral` • `Solar Amber` • `Sakura Rose` • `Emerald Pine` • `Midnight Cobalt` • `Crimson Berry` • `Matcha Sage` • `Forest Sage` • `Monochrome Slate`

---

## Build & Verify

1. **Clone the repository:**
   ```bash
   git clone https://github.com/sidd-exe/Ice.git
   cd Ice
   ```
2. **Compile & run unit tests** *(requires JDK 11+ & Android SDK 37)*:
   ```bash
   ./gradlew compileDebugKotlin testDebugUnitTest
   ```
   On Windows PowerShell:
   ```powershell
   $env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Android Studio\jbr"
   .\gradlew.bat compileDebugKotlin testDebugUnitTest
   ```
3. **Run on a device or emulator (Android 16+ / API 36+):**
   Open in **Android Studio** and run `app`, or install via `./gradlew installDebug`.

<details>
<summary><b>Tech Stack & Developer Documentation</b></summary>

- **Stack:** Kotlin `2.2.10` • Jetpack Compose (Material 3) • Navigation Compose • Room • DataStore • WorkManager • Retrofit / OkHttp • Kotlinx Serialization • Jsoup • Haze
- **[Architecture Guide](docs/ARCHITECTURE.md)** — Layering, per-tab backstacks, caching, Contest Ladder resolver, and notification pipeline
- **[Contributing Guide](CONTRIBUTING.md)** — Setup, coding standards, PR checklist, and commit conventions
- **[Engineering & Agent Guide](AGENTS.md)** — Full package map and design contracts

</details>

---

## Acknowledgements & License

- Contest data, ratings, and problems are powered by public APIs from **[Codeforces](https://codeforces.com/apiHelp)**, **[AtCoder](https://atcoder.jp/)**, and **[Kenkoooo AtCoder Problems](https://kenkoooo.com/atcoder)**.
- **ice** is free and open-source software licensed under the **[GNU General Public License v3.0 (GPL-3.0)](LICENSE)**.
