# AGENTS.md — Wellenreiter (Android radio app)

Guidance for AI agents and developers working in this repository.

## What this is

**Wellenreiter** is a small Android internet-radio app for German and French stations:
Kotlin + Jetpack Compose (Material 3), Media3/ExoPlayer with a `MediaSessionService`
for background playback, OkHttp + kotlinx.serialization for the radio-browser.info search
and the GitHub release check for app updates, DataStore for favorites. Single-module Gradle
project, package `de.wellenreiter.radio`.

- `minSdk 35` (Android 15), `targetSdk`/`compileSdk 36`
- AGP 8.13.2, Gradle 8.14.9, Kotlin 2.2.21 (see `gradle/libs.versions.toml`)

## Repository layout

```
settings.gradle.kts, build.gradle.kts, gradle.properties
gradle/libs.versions.toml            # single source of truth for dependency versions
gradle/wrapper/, gradlew, gradlew.bat
scripts/verify.sh                    # compile check + unit tests WITHOUT the Android SDK
scripts/verify/*.kts                 # Gradle templates used by scripts/verify.sh
app/build.gradle.kts, app/proguard-rules.pro
app/src/main/AndroidManifest.xml
app/src/main/assets/stations.json    # 24 curated DE/FR streams (verified reachable)
app/src/main/java/de/wellenreiter/radio/
├── MainActivity.kt                  # edge-to-edge Compose entry point
├── data/
│   ├── Station.kt                   # @Serializable station model
│   ├── SeedStations.kt              # loads assets/stations.json
│   ├── StationCatalog.kt            # pure search/filter/dedupe/section logic
│   ├── FavoritesCodec.kt            # JSON codec for favorites
│   ├── StationSettings.kt           # DataStore persistence (favorites, recent, update check time)
│   ├── RadioBrowserApi.kt           # radio-browser.info client (OkHttp, mirrors)
│   ├── RadioBrowserMapper.kt        # DTO -> Station mapping/validation
│   └── UpdateChecker.kt             # GitHub Releases client + version parsing/comparison
├── playback/
│   ├── RadioPlaybackService.kt      # MediaSessionService + ExoPlayer
│   └── MediaItems.kt                # Station <-> MediaItem
└── ui/
    ├── RadioUiState.kt              # RadioUiState, PlaybackUiState, UpdateUiState
    ├── RadioViewModel.kt            # state, debounced remote search, MediaController, update check
    ├── RadioScreen.kt               # top bar, search, filter chips, sections, empty states
    ├── UpdateDialog.kt              # update dialog + available-update banner
    ├── StationRow.kt, StationLogo.kt, PlayerBar.kt, NowPlayingSheet.kt
    └── theme/Color.kt, Theme.kt, Type.kt
app/src/main/res/                    # strings (de default, en, fr), drawables, theme, xml rules
app/src/test/java/de/wellenreiter/radio/data/   # JUnit 4 unit tests
docs/DEVICE_TESTS.md                 # manual device-test checklist + tested builds table
.github/workflows/android.yml        # CI: assembleDebug + testDebugUnitTest
.github/workflows/release.yml        # Tag vX.Y.Z -> signed APK + GitHub Release
```

## Toolchain & environment (read this first)

### On this development machine (Raspberry Pi, Debian 13, `aarch64`, user `pi`)

- **There is no system JDK, Gradle, Android SDK, `adb` or `sdkmanager`** — `java` and
  `ANDROID_HOME` do not exist. There is no `sudo`.
- **A real Android build (`./gradlew assembleDebug`) is impossible here**: AGP needs
  Google's `aapt2`/build-tools, which are only published for x86_64 Linux/Windows/macOS.
- A **pre-downloaded verification toolchain** is cached in
  `/home/pi/.cache/wellenreiter-verify/tools` (~630 MB, survives reboots):

  | Path | What |
  | --- | --- |
  | `tools/jdk/` | Temurin JDK 21 (aarch64) — `JAVA_HOME` for everything below |
  | `tools/kotlinc/` | Kotlin 2.2.21 command-line compiler |
  | `tools/gradle/` | Gradle 8.14.9 distribution |
  | `tools/android.jar` | Android API 36 platform jar (compile stub only, not runnable) |
  | `tools/compose-plugin.jar` | Kotlin Compose compiler plugin 2.2.21 (regular, not `-embeddable`) |
  | `tools/serialization-plugin.jar` | Kotlin kotlinx.serialization compiler plugin 2.2.21 |
  | `tools/junit-console.jar` | JUnit Platform Console 6.1.3 (runs the JUnit 4 tests) |
  | `tools/fake-sdk/platforms/android-36/android.jar` | minimal SDK dir for `gradle help` |
  | `~/.gradle/caches/` | Gradle module cache (AGP, Kotlin plugin, all AndroidX artifacts) |
  | `verify/` (sibling of `tools/`) | scratch work dir created by `scripts/verify.sh` |

- If the cache is missing, `./scripts/verify.sh` downloads everything again (network, ~1 GB).
  Override the location with `WELLENREITER_CACHE_DIR`. Never commit anything from the cache.
- In `tools/kotlinc`, `JAVA_HOME` must point at `tools/jdk`; the embeddable compiler plugins
  do **not** work with the `kotlinc` distribution (use the regular plugin jars).

### Verifying changes on this machine (no Android SDK)

```bash
./scripts/verify.sh
```

What it does (all steps must pass):

1. Resolves the Android libraries as plain JARs/AAR-`classes.jar` via `scripts/verify/*.kts`
   (copied to `~/.cache/wellenreiter-verify/verify`, sharing `gradle/libs.versions.toml`).
2. Generates a stub `R.kt` from `res/values/strings.xml` + `res/drawable/*.xml`.
3. Compiles **all** of `app/src/main/java` with `kotlinc` + Compose + serialization plugins
   against `android.jar` and the resolved libraries (errors and warnings are shown).
4. Compiles and runs `app/src/test/java` with the JUnit console (24 tests).
5. Runs `gradle help` on the real project (with the fake SDK) to validate the Gradle
   scripts, version catalog and plugins.

Limits of this check: resource XML, the manifest merger, APK packaging, lint and on-device
behaviour are **not** verified. `scripts/verify/build.gradle.kts` needs an explicit `-android`
coordinate for KMP libraries that would otherwise resolve to desktop/`jvmStubs` variants —
if you add a dependency used by app code, add it to **both** `app/build.gradle.kts` and
`scripts/verify/build.gradle.kts`. If you bump Kotlin/Gradle versions, update
`KOTLIN_VERSION`/`GRADLE_VERSION` in `scripts/verify.sh` as well. The script filters out
`*desktop*`/`*jvmstubs*` jars from the compile classpath.

Quick resource sanity checks (XML well-formedness, string parity across de/en/fr) can be
done with a short `python3` snippet using `xml.etree.ElementTree`.

### Building and running for real (needs Android toolchain)

Requirements: JDK 17+ (JDK 21 recommended), Android SDK Platform 36, Build-Tools 35.0.0
(AGP default), accepted SDK licenses.

- **Android Studio (recommended):** open the repo root, let Gradle sync, select a device or
  emulator with API 35+ and Run.
- **CLI** (from repo root):
  - `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`
  - `./gradlew installDebug` (device/emulator connected via adb)
  - `./gradlew testDebugUnitTest` (plain JVM unit tests)
  - `./gradlew lint`
- **No local SDK? Use CI:** push to GitHub; `.github/workflows/android.yml` runs
  `./gradlew assembleDebug testDebugUnitTest` on `ubuntu-latest` and uploads the debug APK
  as the `app-debug` artifact. CI restores a fixed debug signing keystore from the
  `DEBUG_KEYSTORE_BASE64` repository secret (alias `androiddebugkey`, password `android`).
  The restore step decodes it to `$RUNNER_TEMP/wellenreiter-debug.keystore` and exports
  `WELLENREITER_DEBUG_KEYSTORE`, which `app/build.gradle.kts` uses for the `debug`
  signing config, so successive debug APKs share a signature and update in place. Debug
  builds use `applicationIdSuffix = ".debug"` (package `de.wellenreiter.radio.debug`,
  label „Wellenreiter Debug“) so they can be installed alongside a release build. Never
  commit the keystore; fork PRs without the secret fall back to an ephemeral key.
- Release builds enable R8 (`isMinifyEnabled`/`isShrinkResources`); Gradle does not sign
  them — the release workflow signs the unsigned APK afterwards with `zipalign`/`apksigner`.
  Never commit keystores or `keystore.properties`.
- **Release signing / GitHub Releases:** `.github/workflows/release.yml` runs on version tags
  `vX.Y.Z` and via `workflow_dispatch` with a `tag` input (used to backfill v0.1.0, whose
  commit predates the workflow). It checks that the tag matches `versionName`, runs
  `./gradlew assembleRelease testDebugUnitTest`, signs the unsigned APK with the Android
  SDK's `zipalign`/`apksigner`, and publishes `wellenreiter-vX.Y.Z.apk` as a GitHub Release
  (with generated notes and an install hint). Signing uses a dedicated release keystore
  stored in repository secrets `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`,
  `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`; the owner keeps the only backup outside the
  repo. It is a different key from the debug keystore, so existing debug installs require a
  one-time uninstall before installing a release APK. To publish: bump `versionCode` and
  `versionName` in `app/build.gradle.kts`, commit, create tag `vX.Y.Z` and push it.

## Architecture notes

- **State flow:** `RadioViewModel` combines `StationSettings.favorites` (DataStore),
  `query`, `countryFilter`, `favoritesOnly` and `RemoteSearchState` through
  `StationCatalog.buildSections(...)` into `CatalogUiState`, then combines that with
  `playbackState` into `RadioUiState` (`StateFlow`). UI collects with
  `collectAsStateWithLifecycle` and only calls ViewModel methods.
- **Remote search:** `query`/`countryFilter`/`favoritesOnly`/`searchRetry` → `debounce`
  (350 ms) → `collectLatest` → `RadioBrowserApi.searchStations`. Cancellation exceptions are
  rethrown; any other error sets `failed = true` (UI shows a retry banner). No remote search
  when the query is blank or the favorites-only filter is active.
- **Sections:** Favorites always come first, followed by recently played stations (excluding
  favorites); seed stations exclude favorites and recent stations; remote results are only
  added while a query is active and exclude anything already shown (dedupe by normalized
  stream URL and normalized name, see `StationCatalog`). Recently played stations (max 10,
  most recent first, `RecentStations.add`) are persisted in `StationSettings` and also
  searched/filtered like other local stations.
- **Restore last station:** If no playback is active when the `MediaController` connects,
  `RadioViewModel` sets the last played station as the current media item without preparing
  or autoplaying it, so it appears paused in the player bar. Starting a station records it
  via `StationSettings.recordPlayed`.
- **Playback:** `RadioPlaybackService` owns `ExoPlayer` (audio focus, becoming-noisy,
  network wake mode) and a `MediaSession`. Media3 automatically provides the notification,
  lock-screen and quick-settings controls. The ViewModel connects via `MediaController`
  (`SessionToken` + `ComponentName`), listens with `Player.Listener.onEvents`, and derives
  `PlaybackUiState` from `currentMediaItem`, `playbackState`, `playWhenReady` and
  `playerError`. Clicks on the current station toggle pause/play or restart on error.
- **ICY titles & notification:** `RadioPlaybackService` listens to `Player.Listener.onMetadata`
  (`IcyInfo`), publishes the title via `MediaSession` session extras (read by the
  `MediaController` for the player bar/sheet) and updates the current `MediaItem`'s artist via
  `replaceMediaItem` (metadata-only, stream keeps playing) so the notification shows station
  name + current title. Tap on the notification opens the app via `setSessionActivity`.
  Seed stations have no favicon URL and get a generated monogram PNG as `artworkData`.
  A custom `BitmapLoader` (`StationArtworkBitmapLoader`) falls back to the monogram bitmap if
  a station favicon cannot be loaded.
- **Station metadata in Media3:** `mediaId` = station id; metadata title = name, artist =
  primary tag or country code, artwork = favicon URL. `MediaItem.toStation()` rebuilds a
  minimal station for the player bar.
- **HTTP:** `usesCleartextTraffic="true"` is intentional (many radio-browser streams are
  HTTP-only). Seed streams are all HTTPS.
- **Icons:** plain vector drawables in `res/drawable` (Material icon paths), no
  `material-icons-extended` dependency.
- **Strings:** every user-visible text is a string resource. German is the default
  (`values/`), plus `values-en/` and `values-fr/` — always keep all three files in sync.
- **Seed catalog (`assets/stations.json`):** fields `id` (`seed-…`), `name`, `streamUrl`,
  `countryCode` (`DE`/`FR`), `tags` (first tag is shown as genre; include German/French/
  English synonyms for search), `codec`, `bitrate`, `isSeed: true`. Verify a stream with
  `curl -sL -m 8 -r 0-2000 -o /dev/null -w '%{http_code} %{content_type}' <url>` before
  adding it. `SeedStationsTest` asserts ≥ 20 stations, HTTPS only, unique ids/URLs, DE + FR.
- **radio-browser.info:** base mirrors `all.api.radio-browser.info` (round robin),
  `de1.api.radio-browser.info`, `fi1.api.radio-browser.info` (at1/nl1 did not respond when
  tested). Always send a descriptive `User-Agent`; query params used: `name`,
  `hidebroken=true`, `order=clickcount`, `reverse=true`, `limit`, optional `countrycode`.
  Broken entries (`lastcheckok=0`), blank names and non-HTTP URLs are dropped by the mapper.
- **Tests:** JUnit 4, pure JVM. `SeedStationsTest` reads `src/main/assets/stations.json`
  relative to the `app/` module directory (the working dir Gradle uses for unit tests and
  `scripts/verify.sh` reproduces).
- **Device tests:** `docs/DEVICE_TESTS.md` holds the manual test checklist and the table of
  tested builds (date, version, commit, device, Android version, result). When user-facing
  behavior changes, update the checklist if needed and add a row for every new device test;
  never delete old rows. Current status: v0.1.2 (commit `aae17c3`) passed on Google Pixel 7
  (Android 17); v0.1.0 (commit `38f053a`) passed on Google Pixel 7 (Android 17) and
  Fairphone 4 (Android 15).
- **CI:** `.github/workflows/android.yml` runs on pushes to `main` and pull requests, but only
  when app code/build files changed (`app/src/**`, `app/build.gradle.kts`,
  `app/proguard-rules.pro`, root Gradle files, `gradle/**`, `gradlew*`, and the workflow
  itself). Docs-only changes (`README.md`, `AGENTS.md`, `docs/**`), `.editorconfig`,
  `.gitignore` and `scripts/**` do not trigger a run — keep new build-relevant paths in sync
  with the `paths` filter in the workflow. It runs `./gradlew assembleDebug
  testDebugUnitTest`, then uploads `app-debug` (the APK). The **public** repo is
  `wenzelpaul/radio-app`; `gh run download -n app-debug` fetches the APK.
- **Releases:** tags `vX.Y.Z` trigger `.github/workflows/release.yml`, which publishes the
  signed APK under GitHub Releases (`gh release view vX.Y.Z` / `gh release download`). The
  `workflow_dispatch` trigger takes a `tag` input for re-running or backfilling an existing
  tag. `.github/workflows/release.yml` must be present on the default branch (`main`) for
  manual dispatch to work.
- **Update check:** `UpdateChecker` queries the public GitHub API anonymously
  (`https://api.github.com/repos/wenzelpaul/radio-app/releases/latest`, needs a
  `User-Agent`; 60 requests/hour per IP unauthenticated is plenty). No token is embedded
  in the app. `RadioViewModel` checks silently on start at most once per 24 h
  (`last_update_check_ms` in DataStore) and on manual request via the top-bar overflow
  menu ("Nach Updates suchen"), which opens `UpdateDialog`. When a newer `tag_name` than
  `versionName` (numeric prefix; `-debug` suffix ignored) is found, a banner is shown and
  the release page opens in the browser — downloading/installing stays manual.
  Automatic check failures are silent; manual failures show a retry in the dialog.

## Version pinning / upgrade notes

Current stack is deliberately pinned to the newest versions that still work with
`compileSdk 36` + AGP 8.13.2. Newer releases already require `compileSdk 37` and AGP ≥ 9.1:
`core-ktx 1.19+`, Compose 1.13+/BOM 2026.12+, Material3 1.5+, lifecycle 2.11+
(viewmodel/runtime-compose), and AGP 9.x changes the DSL (built-in Kotlin). AAR metadata
(`META-INF/com/android/build/gradle/aar-metadata.properties` inside the AAR) states
`minCompileSdk` and `minAndroidGradlePluginVersion` — check it before bumping.
kotlinx.serialization 1.9.0 is the last release built with Kotlin 2.2 (1.10+ needs Kotlin 2.3+).

## Known limitations / possible next steps

- No APK build on this development machine (see toolchain section); the APK is built by
  GitHub Actions instead. Device tests are manual and tracked in `docs/DEVICE_TESTS.md`.
- No instrumented/UI tests; UI is verified by compilation plus manual device tests.
- Ideas: sleep timer, recently played, custom stream URL entry, Android Auto, logos for the
  seed stations, home-screen widget, Play Store listing (AAB + store signing).
