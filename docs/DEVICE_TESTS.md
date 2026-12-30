# Gerätetests

Manuelle Tests auf echten Geräten. Release-APKs werden über GitHub Actions gebaut
und auf der GitHub-Seite unter **Releases** veröffentlicht; zusätzlich gibt es den
Workflow „Android CI“ mit dem Artefakt `app-debug` für Debug-Builds.

## Getestete Builds

| Datum | Version | Commit | Gerät | Android | Ergebnis |
| --- | --- | --- | --- | --- | --- |
| 2026-12-22 | 0.1.2 (Release-APK) | `aae17c3` | Google Pixel 7 | 17 | ✅ bestanden |
| 2026-12-20 | 0.1.0 (Debug-APK aus CI) | `38f053a` | Google Pixel 7 | 17 | ✅ bestanden |
| 2026-12-20 | 0.1.0 (Debug-APK aus CI) | `38f053a` | Fairphone 4 | 15 | ✅ bestanden |

Version 0.1.2 (Release-APK von GitHub Releases, Commit `aae17c3`) wurde auf dem Google
Pixel 7 (Android 17) getestet; laut Tester funktioniert die Version. Die 0.1.0-Builds
wurden mit der Debug-APK aus dem CI-Lauf zu Commit `38f053a` getestet; laut Tester
funktionierte alles (Rückmeldung: „hat alles funktioniert“). Die unten stehende
Checkliste dient als Referenz für weitere Testläufe und Regressionstests.

## APK auf ein Gerät bringen

```bash
# Release-APK von der GitHub-Releases-Seite herunterladen (oder per gh)
gh release download -R wenzelpaul/radio-app v0.1.1 -p 'wellenreiter-*.apk' -D ./apk

# Per USB (USB-Debugging aktiviert) installieren
adb install -r ./apk/wellenreiter-v0.1.1.apk
```

Alternativ die APK direkt von der GitHub-Releases-Seite herunterladen und auf das Gerät
kopieren (Installation aus unbekannten Quellen erlauben). Wer zuvor eine Debug-APK aus
CI installiert hatte, muss diese einmal deinstallieren (andere Signatur). Neue Debug-Builds
haben die Paket-ID `de.wellenreiter.radio.debug` und den Namen „Wellenreiter Debug“ und
können parallel zur Release-App installiert werden.

Für Debug-Builds aus dem CI-Workflow:

```bash
# Debug-APK vom letzten erfolgreichen CI-Lauf herunterladen
gh run download -R wenzelpaul/radio-app -n app-debug -D ./apk

# Per USB (USB-Debugging aktiviert) installieren
adb install -r ./apk/app-debug.apk
```

## Checkliste

### Wiedergabe
- [ ] App startet, Senderliste (Deutschland + Frankreich) wird angezeigt
- [ ] Sender antippen → Stream startet (Status „Puffert …“ → „Spielt“)
- [ ] Senderwechsel während der Wiedergabe
- [ ] Play/Pause in der Mini-Player-Leiste
- [ ] Stopp beendet die Wiedergabe und blendet die Leiste aus
- [ ] Mini-Player: lange Sendernamen/Titel rollen langsam durch (Marquee) statt abgeschnitten zu werden
- [ ] Fehlerfall (z. B. Flugmodus während der Wiedergabe) → Fehlerstatus + „Erneut versuchen“

### Now-Playing-Sheet & Titelinformationen
- [ ] Tippen auf die Mini-Player-Leiste (Logo/Text) öffnet das Now-Playing-Sheet mit Logo, Sendername, Land, Genre und Qualität
- [ ] Bei einem Sender mit ICY-Metadaten (z. B. Deutschlandfunk, SWR3 oder Radio Bob) erscheint unter „Was läuft gerade?“ der aktuelle Titel (ggf. erst nach einigen Sekunden) und aktualisiert sich beim Titelwechsel
- [ ] Sender ohne ICY-Metadaten → „Keine Titelinformationen verfügbar“; die Mini-Player-Leiste zeigt weiterhin den Status
- [ ] Senderwechsel → alter Titel verschwindet sofort, neuer erscheint nach dem ersten Metadaten-Update
- [ ] Während der Wiedergabe zeigt die Mini-Player-Leiste den aktuellen Titel; bei Pause, Puffern und Fehler den Status
- [ ] Favoriten-Stern im Sheet fügt den Sender hinzu bzw. entfernt ihn
- [ ] Play/Pause, Stopp und „Erneut versuchen“ (Fehlerfall) funktionieren im Sheet; Stopp schließt das Sheet
- [ ] Rotation bei geöffnetem Sheet → Sheet bleibt offen, Zustand bleibt erhalten

### Hintergrund & Mediensteuerung
- [ ] Home-Taste: Wiedergabe läuft weiter, Benachrichtigung erscheint
- [ ] Benachrichtigung zeigt das Senderlogo (Online-Sender mit Favicon: Logo; Basis-Sender: farbiges Monogramm)
- [ ] Online-Sender mit nicht ladbarem Favicon (z. B. Flugmodus oder ungültige Bild-URL) → Monogramm-Fallback in der Benachrichtigung
- [ ] Bei Sendern mit ICY-Metadaten (z. B. Deutschlandfunk, SWR3, Radio Bob) zeigt die Benachrichtigung den aktuellen Titel unter dem Sendernamen; ohne ICY Genre/Land
- [ ] Titelwechsel aktualisiert die Benachrichtigung, ohne die Wiedergabe zu unterbrechen (kein Neupuffern)
- [ ] Tipp auf die Benachrichtigung öffnet die App bzw. holt sie in den Vordergrund
- [ ] Lockscreen: Sender, Play/Pause/Stopp werden angezeigt und funktionieren
- [ ] Quick Settings: Medien-Player zeigt Sender und Steuerung
- [ ] App aus der letzten-Apps-Ansicht wischen: Wiedergabe läuft weiter, Benachrichtigung bleibt bedienbar
- [ ] Stopp in der Benachrichtigung beendet die Wiedergabe und entfernt die Benachrichtigung
- [ ] Kopfhörer trennen → Wiedergabe pausiert
- [ ] Audio-Fokus: andere Audio-App/Anruf → Wiedergabe pausiert bzw. wird geduckt

### Senderliste, Suche & Filter
- [ ] Suche nach lokalem Sender (z. B. „Deutschlandfunk“, „FIP“) filtert sofort
- [ ] Online-Suche nach weiteren Sendern (z. B. „Rock“, „France“) liefert den Abschnitt „Weitere Sender“
- [ ] Filter-Chips: Alle / Deutschland / Frankreich
- [ ] Favoriten-Chip zeigt nur Favoriten; ohne Favoriten erscheint „Noch keine Favoriten“
- [ ] Keine Treffer → „Keine Sender gefunden“ + „Filter zurücksetzen“
- [ ] Flugmodus + Suche → Hinweisbanner zur nicht verfügbaren Online-Suche, lokale Sender bleiben nutzbar

### Zuletzt gehört & Wiederherstellung
- [ ] Sender starten → erscheint oben im Abschnitt „Zuletzt gehört“; zuletzt gestarteter Sender steht oben, keine Duplikate, maximal 10 Einträge
- [ ] Favorit aus „Zuletzt gehört“ → erscheint unter „Favoriten“ und nicht doppelt unter „Zuletzt gehört“ oder „Sender“
- [ ] Suche und Länderfilter gelten auch für „Zuletzt gehört“ (auch zuletzt gehörte Online-Sender)
- [ ] App-Neustart nach Wiedergabe → letzter Sender erscheint pausiert in der Mini-Player-Leiste, startet nicht automatisch; Play setzt die Wiedergabe fort
- [ ] App-Neustart bei laufender Wiedergabe → laufender Sender bleibt erhalten und wird nicht durch den letzten Sender überschrieben
- [ ] App-Neustart ohne vorherige Wiedergabe → keine Mini-Player-Leiste
- [ ] Zuletzt gehörter Online-Sender bleibt nach App-Neustart abspielbar (inkl. Logo/Infos)

### Favoriten
- [ ] Stern in der Senderzeile → Sender erscheint im Abschnitt „Favoriten“
- [ ] Favorit eines Online-Senders (radio-browser.info) bleibt nach App-Neustart erhalten und ist abspielbar
- [ ] Favorit entfernen
- [ ] App-Neustart: Favoriten weiterhin vorhanden

### Updates
- [ ] Menü (⋮) → „Nach Updates suchen“ öffnet den Update-Dialog; bei aktueller Version erscheint „auf dem neuesten Stand“ mit der installierten Version
- [ ] Bei neuerer Version auf GitHub: Dialog zeigt die neue Version und „Im Browser öffnen“ öffnet die Release-Seite im Browser
- [ ] Flugmodus → manuelle Update-Prüfung zeigt „Update-Prüfung derzeit nicht möglich.“; „Erneut versuchen“ funktioniert nach Verbindung wieder
- [ ] Automatische Prüfung beim App-Start (max. einmal pro 24 h) ist bei aktueller Version still; bei neuerer Version erscheint das Banner „Neue Version … verfügbar“, „Ansehen“ öffnet die Release-Seite
- [ ] Fehlgeschlagene automatische Prüfung (z. B. Flugmodus beim Start) zeigt keine Fehlermeldung und blockiert die App nicht

### Sprachen & Darstellung
- [ ] Systemsprache Deutsch / Englisch / Französisch → UI-Texte wechseln entsprechend
- [ ] App-Info → Sprache: Deutsch, Englisch oder Französisch wählen → App startet mit gewählter Sprache neu; „Systemstandard“ stellt die Systemsprache wieder her
- [ ] Heller und dunkler Modus
- [ ] Edge-to-Edge: Inhalte werden nicht von Status- oder Navigationsleiste verdeckt

### Stabilität
- [ ] Rotation/Größenänderung während der Wiedergabe → Wiedergabe läuft weiter
- [ ] Aktivität beenden (Entwickleroptionen „Aktivitäten nicht behalten“) während der Wiedergabe → Wiedergabe läuft weiter

## Neuen Testlauf eintragen

1. Oben in der Tabelle eine Zeile ergänzen: Datum, Version (`versionName` aus
   `app/build.gradle.kts`), Commit-Hash des getesteten CI-Builds, Gerät, Android-Version,
   Ergebnis (✅ bestanden / ❌ fehlgeschlagen).
2. Bei Fehlern die betroffenen Checklistenpunkte in einer kurzen Notiz unter der Tabelle
   festhalten (Gerät, Schritte, beobachtetes Verhalten) und ein Issue daraus machen.
3. Alte Einträge nicht löschen – die Historie zeigt, welche Version auf welcher
   Android-Version zuletzt funktioniert hat.

Hinweis: Der CI-Workflow läuft nur bei Änderungen an App-Code, Ressourcen/Assets oder
Build-Dateien. Soll für einen reinen Doku-Commit trotzdem eine frische APK gebaut werden,
auf der GitHub-Actions-Seite den letzten Lauf öffnen und **„Re-run jobs“** wählen.
