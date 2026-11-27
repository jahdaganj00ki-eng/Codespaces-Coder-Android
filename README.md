# Codespaces Coder Android

Eine native Android-App (Kotlin, Jetpack Compose, Material 3) zur Verwaltung von
GitHub-Codespaces und zum Bearbeiten von Repository-Dateien über die GitHub Contents API.

## Funktionen

- Anmeldung per GitHub OAuth **Device Flow** (Custom Tabs, verschlüsselte Token-Speicherung).
- Auflisten von Repositories und Codespaces inkl. Status-Chip.
- Codespaces erstellen, starten, stoppen und löschen (mit Status-Polling).
- Datei-Editor (WebView, lokal gebündelt) mit Laden/Speichern über die Contents API.
- Einstellungen: Konto, Design (System/Hell/Dunkel), Abmelden.

## Voraussetzungen

- JDK 17 (CI und Build verwenden JDK 17; lokal funktioniert auch JDK 21).
- Android SDK mit Platform 36 und Build-Tools 36.
- Eine GitHub-OAuth-App mit aktiviertem Device Flow.

## OAuth-App registrieren

1. GitHub → *Settings* → *Developer settings* → *OAuth Apps* → *New OAuth App*.
2. Name, Homepage-URL und Callback-URL setzen (Callback für Device Flow nicht zwingend).
3. **Enable Device Flow** aktivieren.
4. **Client-ID** kopieren.
5. Scopes: `codespace` und `repo` (werden beim Device-Flow-Request angefragt).
6. Kein Client-Secret in der App.

## Client-ID hinterlegen

Die Client-ID wird als `buildConfigField` `GITHUB_CLIENT_ID` injiziert und **nicht** committet.

Lokal: in `local.properties` (gitignored) eintragen:

```properties
sdk.dir=/pfad/zu/android-sdk
GITHUB_CLIENT_ID=deine-client-id
```

CI: als Repository-Secret `GITHUB_CLIENT_ID` hinterlegen
(*Settings → Secrets and variables → Actions*). Der Workflow schreibt sie vor dem Build
in `local.properties`.

Ohne gesetzte Client-ID schlägt der Login zur Laufzeit mit einer klaren Meldung fehl.

## Bauen

```bash
./gradlew assembleDebug      # Debug-APK unter app/build/outputs/apk/debug/
./gradlew testDebugUnitTest  # JVM-Unit-Tests
./gradlew lint               # Lint
```

## Architektur

MVVM + Clean-Architecture-Grundzüge, drei Schichten pro Feature
(`ui` / `domain` / `data`), Querschnitt in `di` (Hilt), `core` (Netzwerk, Fehler, Theme).

- **Netzwerk:** Retrofit + OkHttp + kotlinx.serialization.
  Zwei Clients: GitHub (`https://api.github.com/`, mit `AuthInterceptor`) und
  Device-Flow (`https://github.com/`, ohne Auth).
- **Token-Speicherung:** DataStore (Preferences) + Android Keystore (AES/GCM).
- **Editor:** WebView mit lokal gebündeltem Editor (`app/src/main/assets/monaco/`),
  geladen über `WebViewAssetLoader` unter `https://appassets.androidplatform.net`.
  Externe Links werden in Custom Tabs geöffnet.

## Sicherheit

- Token verschlüsselt gespeichert, nie geloggt (Logging nur `BASIC`/`NONE`).
- Nur HTTPS (`usesCleartextTraffic=false`), `allowBackup=false`.
- WebView: `allowFileAccess=false`, `mixedContentMode=NEVER_ALLOW`, JS nur im Editor.

## Bekannte Grenzen (MVP)

- Der Editor nutzt die Contents API (nicht die Codespaces-Web-UI); der Device-Flow-Token
  authentifiziert keine github.com-Web-Session im WebView.
- Dateien > 1 MB können nicht bearbeitet werden (Fehler „Datei zu groß für MVP-Editor“).
- Kein Refresh-Token: „Token abgelaufen“ wird über HTTP 401 erkannt → Abmeldung.
- Kein Prozess-Tod-Schutz für das Device-Flow-Polling.
- Kein Multi-Datei-Browser, kein Umbenennen/Löschen von Dateien, keine Suche.
- Release-Signing und Play-Store-Einreichung sind nicht Teil des MVP.