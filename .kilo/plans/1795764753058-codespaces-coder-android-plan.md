# Implementierungsplan: Codespaces Coder Android

Status: implementierungsreif (MVP), verfeinert
Zielplattform: Android (Kotlin, Jetpack Compose, Material 3)
Package: `com.codespacescoder.android`
Letzte Recherche: GitHub REST API `2026-03-10`, Play-Store-Ziel API 36 (ab 31.08.2026).

---

## 0. Annahmen (vom Planer getroffen, nicht vom Nutzer bestätigt)

- **A1 – Build:** AGP 8.x, Kotlin 2.x, Gradle-KTS-DSL, Version Catalog (`gradle/libs.versions.toml`). `minSdk=26`, `compileSdk=36`, `targetSdk=36`.
- **A2 – Client-ID:** öffentliche OAuth-App-Client-ID wird als `buildConfigField` `GITHUB_CLIENT_ID` injiziert (aus `local.properties`/`gradle.properties` bzw. CI-Secret). Kein Client-Secret.
- **A3 – Token-Speicherung:** **DataStore (Preferences)** mit einem per Android Keystore (AES/GCM) verschlüsselten Token-Wert. `EncryptedSharedPreferences` wird **nicht** verwendet, da `androidx.security:security-crypto` deprecated ist (dokumentierte Alternative in Abschnitt 5).
- **A4 – Editor (wichtigste Designentscheidung):** Der OAuth-Device-Flow-Token kann die **github.com-Web-Session in einem WebView nicht authentifizieren** (Web-Login nutzt Session-Cookies, nicht Bearer-Token). Daher ist der **Monaco-Editor im WebView + GitHub Contents API** der **primäre, zuverlässige MVP-Editor**. **Entscheidung: Monaco wird lokal gebündelt** (`app/src/main/assets/monaco/`, via `WebViewAssetLoader` unter `https://appassets.androidplatform.net`), **kein CDN** — das vermeidet CSP-/Mixed-Content-Risiken und Play-Review-Probleme. Der WebView-Ansatz (Codespaces-Web-UI) bleibt optional/erweitert und wird klar als unzuverlässig markiert (Abschnitt 5, E1).
- **A5 – Navigation:** ein einziges `NavHost` in `MainActivity`, Routen als typisierte Strings.
- **A6 – Theme:** Material 3, dynamische Farbe (Android 12+) + Hell/Dunkel/System, manuelles Theme-Override in DataStore.
- **A7 – Netzwerk:** Retrofit + OkHttp + kotlinx.serialization. Basis-URL `https://api.github.com`.
- **A8 – Tests:** JUnit4 + `kotlinx-coroutines-test` + Turbine + MockWebServer (okhttp) für API/Device-Flow; keine Instrumentierungstests im MVP.
- **A9 – minSdk 26 / `java.time`:** minSdk 26 unterstützt `java.time` nativ (API 26+), kein Desugaring nötig. Datumsfelder der API werden als ISO-String belassen (keine `java.time`-Umwandlung im MVP nötig).
- **A10 – OAuth-Token-Ablauf:** GitHub-OAuth-App-Token (Device Flow) laufen standardmäßig **nicht** ab (kein Refresh-Flow). „Token abgelaufen“ wird praktisch über **HTTP 401** erkannt → Token löschen → Re-Login (Abschnitt 5, E10).

---

## 1. Architekturübersicht

MVVM + Clean-Architecture-Grundzüge, 3 Schichten pro Feature:

- **Presentation** (`ui/…`): Compose-Screens + ViewModel (StateFlow/UiState).
- **Domain** (`domain/…`): Entities, Repository-Interfaces, UseCases (dünn).
- **Data** (`data/…`): Retrofit-API, DTOs, Mapper, Repository-Implementierungen, Token-Store, Device-Flow.

Quer geschnitten: `di/` (Hilt), `core/` (Netzwerk, Fehler, Theme, Util), `MainActivity`, `Navigation`.

### Geplanter Dateibaum

```
.github/
  workflows/
    android-build.yml                (CI: assembleDebug APK + Artefakt-Upload)
app/
  build.gradle.kts
  src/main/AndroidManifest.xml
  src/main/java/com/codespacescoder/android/
    CodespacesCoderApp.kt                (@HiltAndroidApp Application)
    MainActivity.kt                      (Edge-to-Edge, setContent, NavHost)
    di/
      NetworkModule.kt                   (OkHttp, Retrofit, Json, Header-Interceptor)
      RepositoryModule.kt                (bind Repository-Interfaces -> Impl)
      DataStoreModule.kt                 (SettingsDataStore, TokenDataStore)
      DispatchersModule.kt               (IO/Default Dispatcher-Qualifiers)
    core/
      network/
        TokenAuthenticator.kt            (401 -> Logout/Refresh-Signal, optional)
        AuthInterceptor.kt               (fügt Authorization: Bearer hinzu)
      error/
        AppError.kt                      (sealed: Network, Unauthorized, MissingScope, Auth, Api, CodespaceNotReady, Unknown)
        ErrorMapper.kt                   (HttpException/IOException -> AppError)
      theme/
        Theme.kt  Color.kt  Type.kt
      util/
        Result.kt                        (optional; sonst Kotlin Result)
    data/
      auth/
        DeviceFlowApi.kt                 (Retrofit: device/code, access_token)
        DeviceFlowRepository.kt          (Interface + Impl)
        DeviceFlowModels.kt              (DTOs + Errors)
      token/
        TokenStore.kt                    (Interface)
        TokenDataStore.kt                (Impl, Keystore-verschlüsselt)
      github/
        GitHubApi.kt                     (Retrofit: user, repos, codespaces, contents)
        GitHubDto.kt                     (DTOs)
        GitHubMapper.kt                  (DTO -> Domain)
      repository/
        UserRepositoryImpl.kt
        RepoRepositoryImpl.kt
        CodespacesRepositoryImpl.kt
        ContentsRepositoryImpl.kt
    domain/
      model/                             (User, Repository, CodeSpace, CodeSpaceState, ContentFile)
      repository/                        (UserRepository, RepoRepository, CodespacesRepository, ContentsRepository)
      usecase/                           (GetUserUseCase, ListReposUseCase, ListCodespacesUseCase,
                                          CreateCodespaceUseCase, StartCodespaceUseCase,
                                          StopCodespaceUseCase, DeleteCodespaceUseCase,
                                          GetFileUseCase, SaveFileUseCase, LogoutUseCase)
    ui/
      navigation/
        Destinations.kt  CodespacesNavHost.kt
      login/
        LoginScreen.kt  LoginViewModel.kt  LoginUiState.kt
      repos/
        ReposScreen.kt  ReposViewModel.kt  ReposUiState.kt
      codespaces/
        CodespacesScreen.kt  CodespacesViewModel.kt  CodespacesUiState.kt
      editor/
        EditorScreen.kt  EditorViewModel.kt  EditorUiState.kt
        MonacoWebView.kt                     (WebView mit Monaco + Bridge)
        MonacoBridge.kt                      (JS-Interface, @JavascriptInterface)
      settings/
        SettingsScreen.kt  SettingsViewModel.kt
      components/
        ErrorStateView.kt  LoadingView.kt  CodeSpaceCard.kt  StatusChip.kt
  src/test/java/com/codespacescoder/android/
    ... (siehe Abschnitt 7)
```

---

## 2. Modul- und Klassenstruktur (Kernverträge)

### 2.1 Domain-Models
- `data class User(val login: String, val name: String?, val avatarUrl: String?)`
- `data class Repository(val id: Long, val name: String, val fullName: String, val defaultBranch: String, val private: Boolean)`
- `enum class CodeSpaceState { AVAILABLE, CREATED, STARTING, RUNNING, STOPPING, STOPPED, SHUTTING_DOWN, DELETING, DELETED, FAILED, UNKNOWN }` (Mapping aus `CodeSpaceDto.state`, case-insensitiv; unbekannt → `UNKNOWN`).
- `data class CodeSpace(val name: String, val state: CodeSpaceState, val repoFullName: String?, val webUrl: String?, val lastUsed: String?)`
- `data class ContentFile(val path: String, val content: String, val sha: String)`

### 2.2 Repository-Interfaces (domain)
- `UserRepository { suspend fun me(): User }`
- `RepoRepository { suspend fun list(): List<Repository>; suspend fun get(owner:String, name:String): Repository }`
- `CodespacesRepository { suspend fun list(): List<CodeSpace>; suspend fun create(owner:String, repo:String, ref:String?): CodeSpace; suspend fun start(name:String): CodeSpace; suspend fun stop(name:String): CodeSpace; suspend fun delete(name:String) }`
- `ContentsRepository { suspend fun get(owner:String, repo:String, path:String, ref:String?): ContentFile; suspend fun put(owner:String, repo:String, path:String, content:String, sha:String?, message:String): ContentFile }`

### 2.3 Device Flow
- `DeviceFlowApi` (beide Endpunkte `@FormUrlEncoded`, **kein** Auth-Interceptor):
  - `@FormUrlEncoded @POST("login/device/code") suspend fun requestCode(@Field("client_id") id:String, @Field("scope") scope:String): DeviceCodeResponse`
  - `@FormUrlEncoded @POST("login/oauth/access_token") suspend fun pollToken(@Field("client_id") id:String, @Field("device_code") dc:String, @Field("grant_type") gt:String): TokenResponse`
- `DeviceFlowRepository`
  - `suspend fun requestDeviceCode(scope: String): DeviceCode` (bevorzugt `verification_uri_complete` inkl. `user_code`; Fallback `verification_uri` + `user_code` anzeigen)
  - `suspend fun awaitToken(deviceCode: DeviceCode, onSlowDown: () -> Unit): Result<OAuthToken>` (internes Polling mit `interval`, `slow_down` +5s, `expired_token` -> Fehler)
- Wichtige Header: `Accept: application/json` für Device-Endpoint (JSON-Fehler statt Query-String). `grant_type=urn:ietf:params:oauth:grant-type:device_code`.

### 2.4 TokenStore
- `interface TokenStore { suspend fun save(token:String); suspend fun get(): String?; suspend fun clear() }`
- `TokenDataStore` (Impl): DataStore-Preferences, Wert mit Keystore-AES/GCM verschlüsselt (Base64). Key-Alias `codespaces_coder_token_key`.

### 2.5 GitHubApi (Retrofit)
- `GET user` → `UserDto`
- `GET user/repos` (paging `per_page=100`, `sort=updated`) → `Array<RepoDto>`
- `GET user/codespaces` → `Array<CodeSpaceDto>`
- `POST repos/{owner}/{repo}/codespaces` (Body: `CreateCodeSpaceRequest(ref, geo?, machine?)`) → `CodeSpaceDto`
- `POST user/codespaces/{name}/start` → `CodeSpaceDto`
- `POST user/codespaces/{name}/stop` → `CodeSpaceDto`
- `DELETE user/codespaces/{name}` → `Unit` (202)
- `GET repos/{owner}/{repo}/contents/{path}` (Query `ref?`) → `ContentDto`; `path` mit `@Path(value="path", encoded=true)` (Slashes im Pfad nicht encodieren).
- `PUT repos/{owner}/{repo}/contents/{path}` (Body: `message`, `content` base64, `sha?`, `branch?`) → `ContentDto`; `content` ist Base64-kodierter UTF-8-Text, `branch` = `ref` oder Default-Branch.
- Header injiziert per `AuthInterceptor`: `Authorization: Bearer <token>`, `Accept: application/vnd.github+json`, `X-GitHub-Api-Version: 2026-03-10`, `User-Agent: Codespaces-Coder-Android`.

### 2.6 ViewModels (je Screen, StateFlow<UiState>)
- `LoginViewModel`, `ReposViewModel`, `CodespacesViewModel`, `EditorViewModel`, `SettingsViewModel` — alle `@HiltViewModel`, `MainActivity` `@AndroidEntryPoint`.
- UiState-Pattern: `data class XUiState(val loading:Boolean=false, val data:…=null, val error:AppError?=null)`.

### 2.7 DI-Module (Hilt)
- `NetworkModule`: zwei Retrofit-Instanzen — (a) **GitHub** mit `AuthInterceptor` (injiziert `Authorization: Bearer`) + `HttpLoggingInterceptor` Level **BASIC** in Debug, **NONE** in Release (nie `HEADERS`/`BODY`, da sonst Token im Log landet); (b) **Device-Flow** (Basis `https://github.com/`) **ohne** `AuthInterceptor`. `@Provides Json { ignoreUnknownKeys = true }`, `@Provides GitHubApi`, `@Provides DeviceFlowApi`.
- `RepositoryModule`: `@Binds` für alle Repository-Interfaces.
- `DataStoreModule`: `@Provides DataStore<Preferences>` (Settings + Token via `@Named`).
- `DispatchersModule`: `@Named(IO/Default) CoroutineDispatcher`.

### 2.8 Versionen & Build (verbindlich, Version Catalog)
- Gradle 8.x, AGP 8.7.x, Kotlin 2.0.x, KSP 2.0.x, `org.jetbrains.kotlin.plugin.compose` (Kotlin 2.x Compose-Compiler).
- Compose BOM 2024.10.x, Material3, Navigation-Compose 2.8.x, Lifecycle 2.8.x.
- Hilt 2.52, Retrofit 2.11.0, OkHttp 4.12.0 (+logging-interceptor), kotlinx-serialization-json 1.7.x + retrofit2-kotlinx-serialization-converter.
- DataStore-preferences 1.1.x, androidx.browser 1.8.x, androidx.webkit 1.12.x.
- Test: junit 4.13.2, kotlinx-coroutines-test, turbine 1.x, mockwebserver (okhttp), mockk (optional).
- `gradle/libs.versions.toml` zentral; `app/build.gradle.kts` referenziert nur Aliase. `compileSdk=36`, `minSdk=26`, `targetSdk=36`, `jvmTarget=17`.
- `proguard-rules.pro`: Retrofit-Interfaces + kotlinx-serialization `@Keep` (Standard-Regeln der Plugins); `isMinifyEnabled=true` für Release.

### 2.9 Fehler-Mapping (HTTP → `AppError`)
| Bedingung | `AppError` | UI-Text |
|---|---|---|
| `IOException`/kein Netz | `Network` | „Kein Netzwerk“ |
| 401 | `Unauthorized` | „Anmeldung abgelaufen – bitte erneut anmelden“ (→ Logout) |
| 403 + fehlende Scopes | `MissingScope` | „Fehlende Berechtigung (codespace/repo)“ |
| 403 (Rate/Forbidden) | `Api` | „Zugriff verweigert“ |
| 404 | `Api` | „Nicht gefunden“ |
| 409 / Codespace STARTING | `CodespaceNotReady` | „Codespace noch nicht bereit“ |
| 5xx / sonstige | `Api` | „GitHub-API-Fehler“ |
| Device-Flow-Fehler | `Auth` (error-Code) | je `error`-Feld |

---

## 3. Meilensteine (Implementierungsreihenfolge)

> Pro Meilenstein: Dateien anlegen, dann `assembleDebug` + `test` grün. Keine Code-Kommentare im Code (Projektregel).

### M1 – Projektgerüst, DI, Theme, Navigation
1. `settings.gradle.kts` (Repositories `google()`, `mavenCentral()`; `dependencyResolutionManagement`), Root-`build.gradle.kts`, `app/build.gradle.kts`, `gradle/libs.versions.toml`.
   - Plugins: `com.android.application`, `org.jetbrains.kotlin.android`, `com.google.devtools.ksp`, `com.google.dagger.hilt.android`, `org.jetbrains.kotlin.plugin.serialization`, `org.jetbrains.kotlin.plugin.compose`.
   - Deps: Compose BOM, Material3, Navigation-Compose, Hilt, Retrofit, OkHttp(+logging), kotlinx-serialization-json/converter, DataStore-preferences, androidx.security nicht nötig, androidx.browser, androidx.webkit, lifecycle-viewmodel-compose, coroutines.
   - `buildConfigField("String","GITHUB_CLIENT_ID", ...)` aus `local.properties` (Fallback leer + Laufzeitfehler mit klarer Meldung).
   - `proguard-rules.pro` anlegen (Retrofit/k kotlinx-serialization Standard-Regeln); `isMinifyEnabled=true` nur Release.
   - **Gradle-Wrapper** committen (`gradlew`, `gradle/wrapper/*`), damit CI ihn nutzt.
   - **`.gitignore`** anlegen: `local.properties`, `build/`, `.gradle/`, `*.apk`, IDE-Dateien.
2. `AndroidManifest.xml`: `INTERNET`, `Application = .codespacescoder.android.CodespacesCoderApp`, `MainActivity` (exported, LAUNCHER), `android:usesCleartextTraffic=false`, `android:allowBackup=false` (Token-Schutz), `android:dataExtractionRules=@xml/data_extraction_rules` (leer/none).
3. `CodespacesCoderApp.kt` (`@HiltAndroidApp`).
4. `core/theme/Theme.kt|Color.kt|Type.kt`, `MainActivity.kt` (Edge-to-Edge, `setContent { CodespacesCoderApp theme }`).
5. `ui/navigation/Destinations.kt` + `CodespacesNavHost.kt` (Platzhalter-Screens).
6. `di/DispatchersModule.kt`, `di/DataStoreModule.kt` (Settings-DataStore), `di/NetworkModule.kt` (Grundgerüst), `di/RepositoryModule.kt` (leer).
- **Validierung:** App startet, Navigation zwischen Platzhalter-Screens, Theme wechselt.

### M2 – Device Flow + Custom Tabs + Token-Speicherung
1. `data/auth/DeviceFlowModels.kt`: `DeviceCodeResponse(device_code, user_code, verification_uri, verification_uri_complete?, expires_in, interval)`, `TokenResponse(access_token?, token_type?, scope?, error?, error_description?)`. (Request-Parameter als `@Field` direkt in `DeviceFlowApi`, keine Body-DTOs nötig.)
2. `data/auth/DeviceFlowApi.kt`, `data/auth/DeviceFlowRepository.kt` (Polling-Schleife, `slow_down`, `expired_token`, `access_denied`, `authorization_pending`, Timeout via `withTimeout`).
3. `data/token/TokenStore.kt` + `TokenDataStore.kt` (Keystore AES/GCM).
4. `core/network/AuthInterceptor.kt` (Token injizieren, nie loggen).
5. `ui/login/LoginScreen.kt` + `LoginViewModel.kt` + `LoginUiState.kt`:
   - Button „Mit GitHub anmelden“ → `requestDeviceCode(scope="codespace repo")`.
   - Anzeige `user_code` + `verification_uri`(bzw. `verification_uri_complete`), Button „Im Browser öffnen“ → **Custom Tabs** via `androidx.browser` `CustomTabsIntent`.
   - Hintergrund-Polling im `viewModelScope`; Erfolg → `TokenStore.save` → Navigation zu Repos.
   - **Scope-Prüfung:** `TokenResponse.scope` parsen; fehlt `codespace` oder `repo` → `AppError.MissingScope` anzeigen (kein Login-Erfolg).
   - Fehler → `ErrorStateView`.
6. `di/NetworkModule.kt` Device-Flow-Retrofit ergänzen; `RepositoryModule` bindet `DeviceFlowRepository`.
7. **Token-gesteuerte Start-Navigation:** `MainActivity`/`CodespacesNavHost` prüft beim Start `TokenStore.get()`; vorhanden → Start-Destination `repos`, sonst `login`. Nach Logout → `login` (Navigation `popUpTo(0)`).
- **Validierung:** MockWebServer liefert device_code + token; Login-Flow grün; Token liegt verschlüsselt vor; Log enthält kein Token; Start-Destination korrekt (mit/ohne Token).

### M3 – Repo- und Codespace-API + Listen
1. `data/github/GitHubDto.kt` (UserDto, RepoDto, CodeSpaceDto inkl. `state`-Mapping), `GitHubMapper.kt`.
2. `data/github/GitHubApi.kt` (Endpunkte oben), `AuthInterceptor` aktiv.
3. `domain/model/*`, `domain/repository/*`, `domain/usecase/*` (GetUser, ListRepos, ListCodespaces).
4. `data/repository/UserRepositoryImpl.kt`, `RepoRepositoryImpl.kt`, `CodespacesRepositoryImpl.kt` (Teil: list/create).
5. `core/error/AppError.kt` + `ErrorMapper.kt`.
6. `ui/repos/ReposScreen.kt` + `ReposViewModel.kt` (LazyColumn, Suche optional), `ui/codespaces/CodespacesScreen.kt` + `CodespacesViewModel.kt` (Liste + Status-`StatusChip`).
7. Navigation Repos → Codespaces → Editor (Platzhalter).
- **Validierung:** Mock liefert Repos/Codespaces; Listen rendern; Fehler (401/403/kein Netz) → `ErrorStateView`.

### M4 – Codespace-Lifecycle-Aktionen
1. `CodespacesRepository` create/start/stop/delete implementieren; UseCases ergänzen.
2. `CodespacesViewModel`: Aktionen mit Lade-/Fehlerzustand, Pull-to-refresh, Status-Polling (alle 5 s, nur bei transienten Zuständen `CREATED/STARTING/STOPPING/SHUTTING_DOWN/DELETING`; stoppt bei terminalen — siehe E7).
3. `ui/components/CodeSpaceCard.kt` (Name, Repo, Status-Chip, Aktionsmenü Start/Stop/Delete/Öffnen), `StatusChip.kt`, `LoadingView.kt`, `ErrorStateView.kt`.
4. Create-Dialog (Repo wählen, optional Branch/Geo/Machine) in `ReposScreen`/`CodespacesScreen`.
5. Delete mit Bestätigungsdialog.
- **Validierung:** Lifecycle-Aktionen gegen Mock; Status wechselt korrekt; „Codespace nicht bereit“-Fall (202/STARTING) handled.

### M5 – Editor/WebView-Integration (Monaco + Contents API)
1. `data/github/GitHubApi.kt` Contents-Endpunkte; `ContentsRepositoryImpl`, `GetFileUseCase`, `SaveFileUseCase`; `domain/model/ContentFile`. `ContentDto` enthält `content` (Base64), `encoding`, `sha`, `size`.
2. `ui/editor/MonacoWebView.kt`: WebView mit `WebViewAssetLoader` lädt lokale `editor.html` + gebündeltes Monaco aus `app/src/main/assets/monaco/` (Origin `https://appassets.androidplatform.net`). Sichere Settings: `javaScriptEnabled=true` (nur hier nötig), `allowFileAccess=false`, `allowContentAccess=false`, `mixedContentMode=NEVER_ALLOW`, `domStorageEnabled=true`, `safeBrowsingEnabled=true`. `WebViewAssetLoader` **nur** für lokalen Pfad; kein `file://`.
3. `ui/editor/MonacoBridge.kt`: `@JavascriptInterface`-Methoden `loadFile(path, content)`, `onSave(path, content)`; `WebViewClient.shouldOverrideUrlLoading` blockt externe Navigation → **Custom Tabs/Browser**. Bridge wird nur am Asset-Origin registriert.
4. `ui/editor/EditorScreen.kt` + `EditorViewModel.kt` + `EditorUiState.kt`:
   - **Datei-Auswahl:** Pfad-Textfeld (z. B. `src/Main.kt`); Fallback-Standarddatei `README.md` beim Öffnen ohne Pfad.
   - Ablauf: `GetFileUseCase` → Monaco `loadFile` → bei Speichern `SaveFileUseCase` (PUT mit `sha` aus GET, `message="Update <path>"`).
   - **Large-File-Grenze:** Dateien > 1 MB liefern `encoding="none"`/leeren `content` → `AppError.Api` „Datei zu groß für MVP-Editor“.
5. Navigation: CodeSpace-Karte „Öffnen“ → Editor mit Repo+Path. `CodeSpace.webUrl` wird **nicht** für den Editor genutzt, sondern nur für „Im Browser öffnen“ (Custom Tabs).
- **Validierung:** Datei laden/bearbeiten/speichern gegen Mock; externe Links im Browser; keine Mixed-Content; >1-MB-Datei → Fehler.

### M6 – Fehlerbehandlung, Tests, README
1. `ErrorStateView` für alle Screens; zentrale `AppError` → User-Text (kein Netz, Token abgelaufen → Re-Login, fehlende Scopes, Codespace nicht bereit, API-Fehler).
2. `SettingsScreen` + `SettingsViewModel`: Logout (Token löschen, Navigation zu Login), Theme-Umschalter (System/Hell/Dunkel), Konto anzeigen.
3. `TokenAuthenticator`/401-Behandlung: bei 401 Token löschen + Login erzwingen.
4. Tests (Abschnitt 7) grün; `lint` + `assembleDebug` grün.
5. `README.md` befüllen: OAuth-App-Registrierung, Build, Client-ID, Scopes, bekannte Grenzen (WebView-Editor).

### M7 – GitHub Actions CI (APK-Build)
1. `.github/workflows/android-build.yml` anlegen:
   - Trigger: `push` (main), `pull_request`, `workflow_dispatch`.
   - `runs-on: ubuntu-latest`.
   - Steps: `actions/checkout@v4` → `actions/setup-java@v4` (Temurin, JDK 17) → `android-actions/setup-android@v3` → `gradle/actions/setup-gradle@v4` (Caching) → `chmod +x gradlew`.
   - **Client-ID injizieren:** `GITHUB_CLIENT_ID` aus GitHub-Secret in `local.properties` schreiben (oder `-PGITHUB_CLIENT_ID=$SECRET` an `gradlew` übergeben). `local.properties` wird nicht committet.
   - Build: `./gradlew assembleDebug` (Debug-APK; Release/Signing bleibt out of scope).
   - Artefakt: `actions/upload-artifact@v4` mit `app/build/outputs/apk/debug/*.apk`.
   - Optional: `./gradlew test` + `lint` vor dem Build.
2. Validierung: Workflow läuft auf GitHub grün, APK-Artefakt ist herunterladbar; ohne Secret schlägt Build mit klarer Meldung fehl.

---

## 4. Konkrete Dateiinhalte (Stichpunkte pro Datei)

- `app/build.gradle.kts`: `defaultConfig { minSdk=26; targetSdk=36; buildConfigField GITHUB_CLIENT_ID }`, `buildFeatures { compose=true; buildConfig=true }`, `packaging { resources.excludes += "/META-INF/*" }`.
- `AuthInterceptor`: `addHeader("Authorization","Bearer $token")` (Token aus `TokenStore` via `runBlocking` **oder** besser: Token wird pro Request injiziert; im MVP `runBlocking` nur im OkHttp-Interceptor, dokumentiert). `HttpLoggingInterceptor` Level `BASIC` in Debug, `NONE` in Release; **keine Header loggen**.
- `TokenDataStore`: Keystore-Key `AES/GCM/NoPadding`, IV mitgespeichert (Base64), `get()`/`save()`/`clear()`.
- `DeviceFlowRepository.awaitToken`: `while` mit `delay(interval*1000)`, `slow_down` → `interval+=5`, `expired_token`/`access_denied` → `Result.failure`, `authorization_pending` → weiter.
- `MonacoBridge`: `@JavascriptInterface fun onSave(path:String, content:String)` → Callback an ViewModel; `evaluateJavascript("editor.setValue(...)")` für load.
- `CodespacesViewModel`: `_state.update { … }`, Aktionen in `viewModelScope` mit `runCatching`/ErrorMapper.

---

## 5. Offene Designentscheidungen & Risiken (vom Ausführungs-Agenten zu beachten)

- **E1 (kritisch) – WebView-Editor-Authentifizierung:** Der Device-Flow-Token authentifiziert **nicht** die github.com-Web-UI im WebView (Session-Cookie-basiert). **Entscheidung: Monaco + Contents API ist der MVP-Editor.** WebView-Variante nur optional, falls Session via separatem Web-Login machbar — im MVP nicht umsetzen.
- **E2 – Monaco-Ladung (aufgelöst):** Monaco wird **lokal gebündelt** (`app/src/main/assets/monaco/` + `WebViewAssetLoader`), kein CDN. Trade-off: ~+2–5 MB APK-Größe, dafür keine Netz-/CSP-Abhängigkeit im Editor.
- **E3 – Token-Speicherung:** DataStore + Keystore (A3). Alternative `EncryptedSharedPreferences` (deprecated) nur falls Keystore-Ansatz scheitert.
- **E4 – `geo` statt `location`:** GitHub-API nutzt jetzt `geo` (`EuropeWest|SoutheastAsia|UsEast|UsWest`); `location` wird abgeschafft. Create-Request nutzt `geo`.
- **E5 – API-Version:** Header `X-GitHub-Api-Version: 2026-03-10` mitsenden.
- **E6 – Paging:** `user/repos` mit `per_page=100`; im MVP erste Seite + „mehr laden“-Button. `user/codespaces` ohne Paging (kleine Menge).
- **E7 – Polling-Last:** Codespace-Status-Polling nur bei transienten Zuständen (`CREATED/STARTING/STOPPING/SHUTTING_DOWN/DELETING`), max. 5 s Intervall; stoppt bei terminalen Zuständen (`AVAILABLE/RUNNING/STOPPED/DELETED/FAILED/UNKNOWN`).
- **E8 – Secrets:** `GITHUB_CLIENT_ID` nicht committen (in `local.properties`/CI). `local.properties` ist gitignored.
- **E9 – `runBlocking` im Interceptor:** nur im OkHttp-Interceptor akzeptiert (kurz, IO), Alternative wäre Token-Cache; im MVP dokumentiert akzeptiert.
- **E10 – Token-Ablauf (aufgelöst):** OAuth-App-Token laufen nicht ab; „abgelaufen“ = HTTP 401 → `TokenStore.clear()` + Login. Kein Refresh-Token im MVP.
- **E11 – Large Files:** Contents-API > 1 MB → kein `content`; MVP zeigt Fehler (E1 im Editor). Kein Download-Umweg im MVP.
- **E12 – `webUrl`-Nutzung:** `CodeSpace.webUrl` nur für „Im Browser öffnen“ (Custom Tabs). Editor läuft ausschließlich über Contents API (nicht über `webUrl`).
- **E13 – Prozess-Tod/Configuration-Change:** Device-Flow-Polling läuft in `viewModelScope` und übersteht Config-Change, aber **keinen Prozess-Tod**; im MVP akzeptiert (Polling startet bei erneutem Öffnen neu, `device_code` kann verloren gehen → `expired_token`). Kein `SavedStateHandle`/Foreground-Service im MVP.
- **E14 – Status-Mapping:** `CodeSpaceDto.state` case-insensitiv auf `CodeSpaceState` mappen; unbekannte Werte → `UNKNOWN` (kein Crash).

---

## 6. Akzeptanzkriterien (Checkliste)

- [ ] OAuth-Device-Flow: Code anfordern, Custom Tabs öffnen, Polling, `access_token` verschlüsselt gespeichert.
- [ ] Scope-Prüfung: fehlende `codespace`/`repo`-Scopes → `MissingScope`-Fehler.
- [ ] Fehlerfälle `authorization_pending/slow_down/expired_token/access_denied` korrekt behandelt.
- [ ] Repos-Liste lädt (inkl. Paging-Button), Codespaces-Liste mit Status.
- [ ] Codespace erstellen/starten/stoppen/löschen funktioniert; Status aktualisiert sich.
- [ ] Editor: Datei laden, ändern, speichern (Contents API) funktioniert; >1-MB-Datei → Fehler; `webUrl` nur für „Im Browser öffnen“.
- [ ] Logout löscht Token; Theme-Umschalter wirkt; Konto wird angezeigt.
- [ ] Fehlerzustände: kein Netz, Token abgelaufen (→ Re-Login), fehlende Scopes, Codespace nicht bereit, API-Fehler.
- [ ] WebView: JS nur im Editor, `mixedContentMode=NEVER_ALLOW`, externe Links im Browser, `allowFileAccess=false`.
- [ ] Keine Secrets im Repo; Token nie in Logs; nur HTTPS; `usesCleartextTraffic=false`.
- [ ] `assembleDebug`, `test`, `lint` grün.
- [ ] GitHub Actions baut Debug-APK und lädt Artefakt hoch; `GITHUB_CLIENT_ID` kommt aus Secret.

---

## 7. Teststrategie

- **Unit (JVM, `src/test`):**
  - `DeviceFlowRepositoryTest` (MockWebServer): pending→token, slow_down (interval +5), expired_token, access_denied.
  - `TokenDataStoreTest`: save/get/clear (Robolectric oder In-Memory-Fake).
  - `CodespacesRepositoryTest` / `ContentsRepositoryTest`: MockWebServer, Status-Mapping, 401/403/404 → AppError; >1-MB-Fall (`encoding="none"`).
  - `LoginViewModelTest` (inkl. `MissingScope`), `CodespacesViewModelTest`, `EditorViewModelTest` (Turbine + `StandardTestDispatcher`), Fehler-States.
  - `ErrorMapperTest` (Tabelle 2.9), `DeviceFlowScopeTest` (fehlende Scopes).
- **Mocks:** `okhttp3.mockwebserver.MockWebServer`, `kotlinx-coroutines-test`, `app.cash.turbine`, `io.mockk` (optional).
- **Nicht im MVP:** Instrumentierungs-/UI-Tests, Screenshot-Tests.

---

## 8. OAuth-App-Registrierung (einmalig, zu dokumentieren)

1. GitHub → Settings → Developer settings → **OAuth Apps** → **New OAuth App**.
2. Name, Homepage-URL, Callback-URL (für Device Flow nicht zwingend, aber setzen).
3. **Enable Device Flow** aktivieren.
4. **Client-ID** kopieren → als `GITHUB_CLIENT_ID` in `local.properties`/CI hinterlegen.
5. Scopes: `codespace`, `repo` (Device-Flow-Request).
6. Kein Client-Secret in der App.
7. **GitHub-Actions-Secret:** Client-ID als Repository-Secret `GITHUB_CLIENT_ID` hinterlegen (Settings → Secrets and variables → Actions), damit der Workflow (M7) sie injizieren kann.

---

## 9. Out of Scope (MVP nicht umsetzen)

- OAuth-App-Registrierung selbst (nur dokumentieren, nicht ausführen); Client-ID wird vom Nutzer/CI bereitgestellt.
- CI/CD: GitHub-Actions-Workflow für **Debug-APK-Build + Artefakt** (M7). Release-Signing, Play-Store-Einreichung bleiben out of scope.
- Instrumentierungs-/UI-/Screenshot-Tests.
- Multi-Datei-Browser/Dateibaum, Datei-Umbenennen/-Löschen, Suche über Repo.
- Offline-Modus, Caching, Refresh-Token/Token-Erneuerung.
- Organisations- und PR-Codespaces (`/orgs/...`, `/pulls/.../codespaces`).
- WebView-Variante (Codespaces-Web-UI) — siehe E1.
- Download-Umweg für >1-MB-Dateien.
- `SavedStateHandle`/Foreground-Service für Device-Flow-Polling (E13).