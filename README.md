# Wellenreiter

Schlanke Android-Internetradio-App für deutsche und französische Sender.

## Funktionen

- **Kuratierte Senderliste** mit 24 öffentlich-rechtlichen Streams aus Deutschland (Deutschlandfunk, WDR, SWR, BR, rbb, Radio Bob, FluxFM, sunshine live …) und Frankreich (France Inter, France Info, France Culture, France Musique, FIP, Mouv') – funktioniert offline
- **Suche** über die lokale Senderliste, Favoriten und die offene [radio-browser.info](https://www.radio-browser.info/)-Datenbank (mit 350 ms Debounce, Mirror-Fallback und Ergebnis-Cache)
- **Filter** nach Land (Alle / Deutschland / Frankreich) und Favoriten
- **Favoriten** werden dauerhaft lokal gespeichert (DataStore)
- **Zuletzt gehört**: Die letzten 10 gestarteten Sender werden lokal gespeichert und als Abschnitt „Zuletzt gehört“ angezeigt; beim App-Start erscheint der zuletzt gehörte Sender pausiert in der Player-Leiste (kein Autoplay)
- **Hintergrundwiedergabe** über Media3/ExoPlayer mit `MediaSessionService`: Benachrichtigung mit Senderlogo (Favicon bzw. Monogramm) und aktuellem Titel, Play/Pause/Stopp, Lockscreen- und Quick-Settings-Steuerung; Tippen öffnet die App
- **Now-Playing-Sheet**: Tippen auf die Mini-Player-Leiste öffnet Senderdetails (Logo, Land, Genre, Codec/Bitrate), Wiedergabesteuerung und Favoriten-Stern; Sender mit ICY-Metadaten zeigen best effort den aktuellen Titel („Was läuft gerade?“)
- **Mehrsprachige Oberfläche**: Deutsch, Englisch, Französisch – automatisch nach Systemsprache oder pro App in den Android-Einstellungen (App-Info → Sprache)
- **Update-Prüfung**: Beim Start wird höchstens einmal pro Tag still geprüft, ob auf GitHub Releases eine neuere Version vorliegt – dann erscheint ein Hinweisbanner. Über das Menü (⋮ → „Nach Updates suchen“) lässt sich der Stand jederzeit manuell prüfen; das Update wird wie bisher im Browser von GitHub Releases heruntergeladen
- Material 3 mit Dynamic Color (ab Android 12) und eigenem Fallback-Farbschema (Hell/Dunkel)

## Technik

| Bereich | Verwendung |
| --- | --- |
| Sprache | Kotlin 2.2 |
| UI | Jetpack Compose, Material 3 |
| Wiedergabe | Media3 (ExoPlayer, MediaSessionService, HLS-Modul) |
| Netzwerk | OkHttp, kotlinx.serialization |
| Persistenz | Preferences DataStore (Favoriten als JSON) |
| Bilder | Coil 3 (Sender-Logos, Monogramm-Fallback) |
| Tests | JUnit 4 (reine JVM-Unit-Tests) |

- `minSdk 35` (Android 15), `targetSdk`/`compileSdk 36`
- AGP 8.13.2, Gradle 8.14.9

## Projektstruktur

```
app/src/main/java/de/wellenreiter/radio/
├── MainActivity.kt
├── data/
│   ├── Station.kt               # Sender-Modell
│   ├── SeedStations.kt          # lädt assets/stations.json
│   ├── StationCatalog.kt        # Suche, Filter, Deduplizierung (pure Kotlin)
│   ├── FavoritesCodec.kt        # JSON-Codec für Favoriten
│   ├── StationSettings.kt       # DataStore-Persistenz
│   ├── RadioBrowserApi.kt       # radio-browser.info-Client
│   ├── RadioBrowserMapper.kt    # DTO -> Station
│   └── UpdateChecker.kt         # GitHub-Releases-Abfrage + Versionsvergleich
├── playback/
│   ├── RadioPlaybackService.kt  # MediaSessionService + ExoPlayer
│   └── MediaItems.kt            # Station <-> MediaItem
└── ui/
    ├── RadioViewModel.kt        # UI-Zustand, Suche, Player-Steuerung
    ├── RadioScreen.kt           # Startbildschirm
    ├── StationRow.kt            # Senderzeile
    ├── StationLogo.kt           # Favicon/Monogramm
    ├── PlayerBar.kt             # Mini-Player
    ├── NowPlayingSheet.kt       # Bottom Sheet: Senderdetails & aktueller Titel
    ├── UpdateDialog.kt          # Update-Dialog & Banner für verfügbare Versionen
    └── theme/                   # Material-3-Theme
app/src/main/assets/stations.json   # kuratierte Senderliste
app/src/test/...                    # Unit-Tests
docs/DEVICE_TESTS.md                # Gerätetests: Checkliste und getestete Builds
scripts/verify.sh                   # Compile-Check + Tests ohne Android-SDK (ARM-Rechner)
AGENTS.md                           # Toolchain-/Agent-Doku (Java, SDK, Cache, Architektur)
```

## Senderquellen

1. **Basisliste** (`assets/stations.json`): offizielle Streams öffentlich-rechtlicher Sender, manuell gepflegt und auf Erreichbarkeit geprüft. Änderungen erscheinen mit dem nächsten App-Update.
2. **Online-Suche** über radio-browser.info (kostenlos, kein API-Key, community-gepflegt). Ergebnisse werden gefiltert (`hidebroken=true`), nach Beliebtheit sortiert und gegen lokale Sender dedupliziert. Bei Ausfall der Online-Suche bleiben Basisliste und Favoriten nutzbar.

Klartext-HTTP ist erlaubt (`usesCleartextTraffic="true"`), da viele kleine Sender nur HTTP-Streams anbieten. HTTPS-Streams werden in der Basisliste ausschließlich verwendet.

## Bauen & Ausführen

Voraussetzungen: **JDK 17+** (JDK 21 empfohlen) und das **Android SDK** mit Platform 36 und Build-Tools 35.0.0 (AGP-Standard), Lizenzen akzeptiert. Am einfachsten das Projekt in **Android Studio** öffnen, Gradle synchronisieren lassen und auf einem Gerät/Emulator mit Android 15 (API 35) oder neuer starten.

Per Kommandozeile (im Projektordner):

```bash
./gradlew assembleDebug        # Debug-APK bauen -> app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug         # auf angeschlossenem Gerät installieren
./gradlew testDebugUnitTest    # Unit-Tests ausführen
./gradlew lint                 # Android Lint
```

**Ohne lokales Android SDK:** Der GitHub-Actions-Workflow (`.github/workflows/android.yml`) baut bei Pushes auf `main` und bei Pull Requests `assembleDebug` inklusive Unit-Tests und stellt die Debug-APK als Artefakt `app-debug` bereit. Er läuft nur, wenn sich etwas am App-Code, an Ressourcen/Assets oder an den Build-Dateien geändert hat – reine Doku-Änderungen (`README.md`, `AGENTS.md`, `docs/**`) lösen keinen Build aus.

## Releases

Fertige, signierte APKs stehen auf der GitHub-Seite des Projekts unter **Releases** zum Download bereit (jeweils als `wellenreiter-vX.Y.Z.apk`). Die APK lässt sich direkt auf einem Gerät mit Android 15 oder neuer installieren; spätere Versionen aktualisieren die App direkt, ohne Favoriten zu verlieren. Die App prüft automatisch (max. einmal täglich) und auf Wunsch über das Menü (⋮ → „Nach Updates suchen“) gegen die öffentliche GitHub-Releases-API, ob eine neuere Version verfügbar ist, und öffnet die Release-Seite im Browser.

> Hinweis: Debug-Builds heißen „Wellenreiter Debug“ und haben die Paket-ID `de.wellenreiter.radio.debug`, sodass sie parallel zur Release-App installiert werden können. Ältere Debug-APKs mit der Release-Paket-ID müssen einmal deinstalliert werden – sie sind mit einem anderen Schlüssel signiert.

Ein neues Release wird von Maintainern so erstellt: `versionCode` und `versionName` in `app/build.gradle.kts` erhöhen, committen, dann einen passenden Tag `vX.Y.Z` pushen. Der Workflow `.github/workflows/release.yml` prüft Tag und Version, baut und testet die Release-APK, signiert sie und legt automatisch ein GitHub-Release mit APK-Anhang an.

**Hinweis zur Entwicklungsmaschine:** Auf dem ARM-Linux-Rechner, auf dem das Projekt erstellt wurde, fehlt die Android-Toolchain (Google veröffentlicht `aapt2`/Build-Tools nur für x86_64). Dort lässt sich kein APK bauen, aber Quellen und Tests lassen sich mit `./scripts/verify.sh` prüfen (kompiliert alle Kotlin-Quellen gegen `android.jar` + AndroidX, führt die Unit-Tests aus und validiert die Gradle-Skripte). Details zu Toolchain-Pfaden, Cache und Arbeitsweise stehen in [`AGENTS.md`](AGENTS.md).

## Tests

- **Unit-Tests:** `./gradlew testDebugUnitTest` (bzw. `./scripts/verify.sh` ohne Android-SDK) – Kataloglogik, radio-browser-Mapping, Favoriten-Codec, Senderliste, Update-Prüfung (Versionsvergleich, Release-JSON).
- **CI:** GitHub Actions baut die Debug-APK und führt die Unit-Tests bei jedem Push auf `main` und bei Pull Requests aus. Version-Tags (`vX.Y.Z`) lösen zusätzlich `.github/workflows/release.yml` aus, das eine signierte Release-APK baut und als GitHub-Release veröffentlicht.
- **Gerätetests:** Manuelle Tests auf echten Geräten mit Checkliste und Historie in [`docs/DEVICE_TESTS.md`](docs/DEVICE_TESTS.md). Zuletzt bestanden mit Version 0.1.2 auf Google Pixel 7 (Android 17); Version 0.1.0 bestand auf Google Pixel 7 (Android 17) und Fairphone 4 (Android 15).

## Berechtigungen

- `INTERNET` – Streams und Online-Suche
- `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `WAKE_LOCK` – Hintergrundwiedergabe

## Mögliche nächste Schritte

- Sleep-Timer und Wecker
- Eigene Stream-URLs hinzufügen
- Android Auto / Automotive
- Sender-Logos für die Basisliste
