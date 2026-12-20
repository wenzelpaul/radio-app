# Wellenreiter

Schlanke Android-Internetradio-App für deutsche und französische Sender.

## Funktionen

- **Kuratierte Senderliste** mit 24 öffentlich-rechtlichen Streams aus Deutschland (Deutschlandfunk, WDR, SWR, BR, rbb, Radio Bob, FluxFM, sunshine live …) und Frankreich (France Inter, France Info, France Culture, France Musique, FIP, Mouv') – funktioniert offline
- **Suche** über die lokale Senderliste, Favoriten und die offene [radio-browser.info](https://www.radio-browser.info/)-Datenbank (mit 350 ms Debounce, Mirror-Fallback und Ergebnis-Cache)
- **Filter** nach Land (Alle / Deutschland / Frankreich) und Favoriten
- **Favoriten** werden dauerhaft lokal gespeichert (DataStore)
- **Hintergrundwiedergabe** über Media3/ExoPlayer mit `MediaSessionService`: Benachrichtigung mit Play/Pause/Stopp, Lockscreen- und Quick-Settings-Steuerung
- **Mehrsprachige Oberfläche**: Deutsch, Englisch, Französisch – automatisch nach Systemsprache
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
│   └── RadioBrowserMapper.kt    # DTO -> Station
├── playback/
│   ├── RadioPlaybackService.kt  # MediaSessionService + ExoPlayer
│   └── MediaItems.kt            # Station <-> MediaItem
└── ui/
    ├── RadioViewModel.kt        # UI-Zustand, Suche, Player-Steuerung
    ├── RadioScreen.kt           # Startbildschirm
    ├── StationRow.kt            # Senderzeile
    ├── StationLogo.kt           # Favicon/Monogramm
    ├── PlayerBar.kt             # Mini-Player
    └── theme/                   # Material-3-Theme
app/src/main/assets/stations.json   # kuratierte Senderliste
app/src/test/...                    # Unit-Tests
```

## Senderquellen

1. **Basisliste** (`assets/stations.json`): offizielle Streams öffentlich-rechtlicher Sender, manuell gepflegt und auf Erreichbarkeit geprüft. Änderungen erscheinen mit dem nächsten App-Update.
2. **Online-Suche** über radio-browser.info (kostenlos, kein API-Key, community-gepflegt). Ergebnisse werden gefiltert (`hidebroken=true`), nach Beliebtheit sortiert und gegen lokale Sender dedupliziert. Bei Ausfall der Online-Suche bleiben Basisliste und Favoriten nutzbar.

Klartext-HTTP ist erlaubt (`usesCleartextTraffic="true"`), da viele kleine Sender nur HTTP-Streams anbieten. HTTPS-Streams werden in der Basisliste ausschließlich verwendet.

## Bauen & Testen

Voraussetzungen: JDK 17+ und Android SDK (Platform 36). Am einfachsten das Projekt in Android Studio öffnen.

```bash
./gradlew assembleDebug        # Debug-APK bauen
./gradlew testDebugUnitTest    # Unit-Tests ausführen
./gradlew installDebug         # auf angeschlossenem Gerät installieren
```

Der GitHub-Actions-Workflow (`.github/workflows/android.yml`) baut bei jedem Push auf `main` und öffnet Pull Requests und führt die Unit-Tests aus.

## Berechtigungen

- `INTERNET` – Streams und Online-Suche
- `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `WAKE_LOCK` – Hintergrundwiedergabe

## Mögliche nächste Schritte

- Sleep-Timer und Wecker
- Zuletzt gehörte Sender
- Eigene Stream-URLs hinzufügen
- Android Auto / Automotive
- Sender-Logos für die Basisliste
