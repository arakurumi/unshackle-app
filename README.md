<h1 align="center">Unshackle</h1>

<p align="center"><strong>A native Android client for the unshackle REST API — browse, search, queue downloads and track series from your phone.</strong></p>

<p align="center">
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-2.5.0-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.5.0"></a>
  <a href="https://developer.android.com/jetpack/compose"><img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4284F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose Material 3"></a>
  <a href="https://developer.android.com"><img src="https://img.shields.io/badge/minSdk-26-3DDC84?logo=android&logoColor=white" alt="minSdk 26"></a>
  <a href="https://developer.android.com/build"><img src="https://img.shields.io/badge/AGP-9.5.3-3DDC84?logo=android&logoColor=white" alt="AGP 9.5.3"></a>
  <a href="../../releases"><img src="https://img.shields.io/badge/version-1.0.0-E91E63" alt="version 1.0.0"></a>
  <a href="LICENSE.md"><img src="https://img.shields.io/badge/License-GPLv3-blue.svg" alt="License: GPL v3"></a>
</p>

<p align="center">Built with Kotlin, Jetpack Compose and Material 3, a Hilt-injected MVVM architecture,<br>
Room and WorkManager for device-local tracking, and a Liquid Glass navigation shell.</p>

> **The device never downloads media itself.** Unshackle on your server fetches, decrypts and muxes the files; this app configures the server, starts jobs, monitors them and tracks series.

The app talks to a self-hosted [unshackle](https://github.com/unshackle-dl/unshackle) server over its REST API. Keep an optional clone of the upstream [web client](https://github.com/unshackle-dl/unshackle-ui) in `reference/unshackle-ui/` for feature parity — it is not built, packaged or shipped as part of the Android app.

---

## Contents

- [Features](#features)
- [Architecture](#architecture)
  - [Package layout](#package-layout)
  - [Key libraries](#key-libraries)
- [Repository structure](#repository-structure)
- [Prerequisites](#prerequisites)
- [Installation](#installation)
  - [From a release](#from-a-release)
  - [From source](#from-source)
- [Configuration](#configuration)
  - [App settings](#app-settings)
  - [Release signing](#release-signing)
- [Quick start](#quick-start)
- [First connection](#first-connection)
- [Usage examples](#usage-examples)
- [API contract](#api-contract)
- [Title tracking](#title-tracking)
- [Design system](#design-system)
- [Development](#development)
- [Testing](#testing)
- [Building](#building)
- [Deployment](#deployment)
- [Troubleshooting](#troubleshooting)
- [Security notes](#security-notes)
- [Known limitations](#known-limitations)
- [Contributing](#contributing)
- [License](#license)

---

## Features

- **Discover home** — a JustWatch-powered browse experience: a swipeable, auto-rotating hero carousel over an ambient artwork backdrop, Trending Movies and Trending Series rows, and a discover search entry point. Data comes straight from JustWatch's public GraphQL API; no Node proxy is involved.
- **Discover search and title pages** — search JustWatch, open a title for synopsis, genres and where-to-watch offers, then hand it to Unshackle search in one tap.
- **Search** — query any unshackle service with its connection options (service, credential profile, proxy or country, no-proxy), or open a title directly by ID or URL. Recent searches are stored on the device.
- **Title details** — poster and metadata, seasons/episodes or track lists, per-episode selection, download filters (quality, video codec, dynamic range, audio/subtitle language), the advanced option form, and **Start download**.
- **Downloads** — the live queue with server-sent progress and a polling fallback, sort and filters, retry, move-to-front, cancellation, clear-finished, and the prompts a server asks for mid-job (free-text input, notices, and the QR code of an interactive sign-in).
- **History** — the server's finished jobs, filtered by service, paginated with **Load more**, and removable one by one.
- **Library** — a single destination with three tabs: **Downloads**, **History** and **Tracking**.
- **Tracking** — series tracked on the device: unseen episode badges, mark-seen, downloading a new episode with the stored preset, and background sweeps.
- **Profiles** — named credential profiles exposed by the server (read-only).
- **Settings** — appearance, connection, tracking, maintenance and about, including server update notices, environment checks and server-side configuration.
- **Adaptive shell** — a bottom navigation bar on phones and a navigation rail at 840 dp and wider; edge-to-edge; Auto, Dark and Light themes; motion follows the system animator scale.

---

## Architecture

The app is a single Gradle module (`:app`) with package-level separation, chosen so the build stays reproducible while boundaries remain clear. Each package could be promoted to its own module later without changing call sites.

MVVM throughout: ViewModels expose immutable UI state in `StateFlow` (consumed with `collectAsStateWithLifecycle`), repositories return `AppResult`, and Retrofit/Room types never reach composables. Hilt wires the graph, Kotlinx Serialization handles JSON, and all network and database work runs off the main thread.

```mermaid
graph TD
    Screens[Compose screens] --> VMs[ViewModels]
    VMs --> Repos[Repositories]
    Repos --> Api[UnshackleApi · Retrofit]
    Repos --> Discovery[JustWatchApi · GraphQL]
    Repos --> Room[(Room)]
    Repos --> Prefs[(DataStore)]
    Api --> OkHttp[OkHttp · interceptors]
    Discovery --> OkHttp
    Room --> Worker[WorkManager sweeps]
```

The OkHttp stack for the API uses a `ServerUrlInterceptor` that rewrites requests onto the configured server base URL, an `AuthInterceptor` that adds `X-Secret-Key`, and a one-shot GET retry for transient I/O failures. A second, separate client is used for long-lived SSE streams (`readTimeout = 0`). JustWatch discovery uses its own client pointed at `https://apis.justwatch.com/`.

### Package layout

```
app/src/main/java/kurumi/unshackle/
├── UnshackleApplication.kt     Hilt application + WorkManager Configuration.Provider
├── MainActivity.kt             edge-to-edge Compose host
├── core/
│   ├── common/                 AppResult, AppError, JSON, serializers, formatters
│   ├── designsystem/           theme tokens, glass, components, artwork, status labels
│   ├── network/                UnshackleApi, JustWatchApi, interceptors, SSE stream
│   ├── datastore/              SettingsRepository + Android Keystore secret store
│   └── database/               Room entities, DAO and database
├── domain/model/               settings, API models, discover models, options, presets, requests
├── data/
│   ├── repository/             UnshackleRepository, DiscoveryRepository, TrackingRepository
│   ├── tracking/               tracking sweep worker + scheduler
│   └── notifications/          tracking notification channel and notifier
└── feature/
    ├── home/ discover/ search/ details/ library/
    ├── downloads/ history/ tracking/ profiles/ settings/
    └── navigation/             routes, adaptive shell, motion
```

### Key libraries

| Area | Library |
| --- | --- |
| UI | Compose BOM `2026.12.00`, Material 3, `material-icons-extended` |
| Navigation | `androidx.navigation:navigation-compose` 2.10.2 |
| DI | Hilt 2.61 (+ `hilt-work`, `hilt-navigation-compose`) |
| Network | Retrofit 3.0.0, OkHttp 5.5.1 (`okhttp-sse`), `retrofit2-kotlinx-serialization-converter` 1.0.0 |
| Serialization | Kotlinx Serialization JSON 1.13.0 |
| Persistence | DataStore 1.3.0, Room 2.8.5 (KSP) |
| Background | WorkManager 2.12.0 |
| Images | Coil 3.6.3 (`coil-network-okhttp`) |
| QR | ZXing core 3.5.4 |
| Glass material | `io.github.kyant0:backdrop` 2.0.2 |
| Tests | JUnit 4.13.2, `kotlinx-coroutines-test`, MockWebServer |

All versions live in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

---

## Repository structure

```
.
├── app/                          the Android application module
│   ├── build.gradle.kts          SDK levels, signing, R8, dependencies
│   ├── lint.xml                  the one narrow lint ignore (debug cleartext config)
│   ├── proguard-rules.pro        keep rules for serialization, Retrofit, Room, OkHttp
│   ├── schemas/                  exported Room schemas
│   └── src/
│       ├── main/                 manifest, Kotlin sources, resources, launcher icons
│       ├── debug/                debug manifest + cleartext network security config
│       ├── test/                 34 JVM unit tests in 8 classes
│       └── androidTest/          one Compose UI test
├── gradle/
│   ├── libs.versions.toml        the single version catalog
│   └── wrapper/                  Gradle 9.9.3 wrapper
├── .github/workflows/
│   ├── build.yml                 unit tests + debug APK on push/PR
│   └── release.yml               signed APK + GitHub Release on v* tags
├── reference/unshackle-ui/       optional upstream web client checkout (reference only)
├── keystore.properties.example   release signing template
├── build.gradle.kts              root build: plugin aliases applied false
├── settings.gradle.kts           repositories and the :app module
├── gradle.properties             Gradle/Kotlin flags, heap size, configuration cache
├── gradlew / gradlew.bat
├── LICENSE.md                    GPL-3.0 license text
└── README.md
```

There are no convention plugins, formatter, ktlint, detekt or spotless configuration: the module's build script states everything, and Kotlin's official code style is enabled in `gradle.properties`.

> `tools/` (launcher-icon generation) and `reference/` are local helpers excluded from version control. Neither is required to build or run the app.

---

## Prerequisites

| Requirement | Version | Notes |
| --- | --- | --- |
| JDK | **25** | `compileOptions` and the Kotlin `jvmTarget` are both 25; CI uses Temurin 25 |
| Android SDK platform | **37.2** | `compileSdk = 37`, `compileSdkMinor = 2`, `targetSdk = 37` |
| Android build-tools | **37.0.0** | used by CI and by `apksigner` |
| Gradle | **9.9.3** | supplied by the checked-in wrapper — nothing to install |
| Android Gradle Plugin | **9.5.3** | built-in Kotlin; the `kotlin-android` plugin is not applied |
| Kotlin / KSP | **2.5.0** / **2.3.15** | resolved from the version catalog |
| Android Studio | a release with AGP 9.5 support (2026.x or newer) | for the IDE and debugger |
| Device / emulator | **Android 8.0 (API 26)** or newer | `minSdk = 26` |

Everything else (Compose, Hilt, Retrofit, OkHttp, Room, Coil, ZXing, backdrop) is resolved from `gradle/libs.versions.toml`.

---

## Installation

### From a release

Signed APKs are attached to [Releases](../../releases):

```bash
adb install -r unshackle-v1.0.0.apk
```

The application id is `kurumi.unshackle`. A build signed with a different key is treated as a separate app and must be uninstalled first, which clears local tracking data.

### From source

Point Gradle at the Android SDK with `ANDROID_HOME` or a git-ignored `local.properties` in the repo root:

```properties
sdk.dir=/path/to/Android/Sdk
```

On Windows, escape the path or use forward slashes, e.g. `sdk.dir=C:/Users/you/AppData/Local/Android/Sdk`.

```bash
./gradlew :app:assembleDebug          # debug APK
./gradlew :app:installDebug           # build + install on a connected device
```

| Output | Path |
| --- | --- |
| Debug APK | `app/build/outputs/apk/debug/app-debug.apk` |
| Release APK | `app/build/outputs/apk/release/app-release.apk` |

On Windows use `gradlew.bat` instead of `./gradlew`. Open the repository root in Android Studio to run with the debugger; set the **Gradle JDK** to 25.

Debug builds carry the `.debug` application-id suffix and a `-debug` version-name suffix, so they install alongside a release build and keep their own settings. Launcher resources live in `res/` as adaptive-icon XML; the artwork can be regenerated with `tools/generate-launcher-icons.sh` (requires `ffmpeg`), which is a local helper excluded from version control.

---

## Configuration

Everything is configured in the app under **Settings**. There are no environment variables or build-time flags; the server URL and secret are entered in the UI and stored on the device.

### App settings

Settings live in one Preferences DataStore (`unshackle_settings`, app-private, not backed up). The groups, in order:

| Group | Setting | Default | Purpose |
| --- | --- | --- | --- |
| **Appearance** | Theme | **Auto** (follow the device) | `Auto` / `Dark` / `Light`; there is no accent or effect customisation |
| **Connection** | Server URL | empty (hint `http://10.0.2.2:8786`) | Base URL of your unshackle server, without `/api`; trailing slashes and a trailing `/api` are stripped |
| **Connection** | Secret key | none | Sent as `X-Secret-Key` when set; encrypted with AES/GCM under an Android Keystore key, only ciphertext is stored |
| **Connection** | Service source | This server | Shown when the server advertises remote service sources; picks where services are loaded from |
| **Connection** | Save / Test & save | — | Calls `GET /api/health` and reports status and version; once configured the button becomes **Delete** |
| **Tracking** | Check interval | **360 minutes** (6 h) | Options 15 min, 30 min, 1 h, 3 h, 6 h, 12 h, 24 h; clamped to 15 min … 7 days |
| **Tracking** | New episode notifications | On | One summary notification per sweep that finds new episodes |
| **Maintenance** | Clear cache / Clear temporary files / Refresh services | — | Server maintenance calls, plus the `GET /api/env/check` report and read-only server configuration and directories |
| **About** | App version, License | — | `versionName` and `GPL-3.0` |

### Release signing

Release builds pick up signing from an optional, git-ignored `keystore.properties` in the project root. Copy the template and fill it in:

```properties
storeFile=/absolute/path/to/release.jks
storePassword=change-me
keyAlias=release
keyPassword=change-me
```

Generate a keystore if you do not have one:

```bash
keytool -genkeypair -v -keystore unshackle-release.jks \
  -alias release -keyalg RSA -keysize 2048 -validity 10000
```

Back the keystore up and keep it forever: every update to an installed copy must be signed with the same key. With a PKCS12 keystore the key password must equal the store password. Signing is configured with v3 enabled.

Without `keystore.properties`, `assembleRelease` still produces an **unsigned** APK (`app-release-unsigned.apk`) for inspection; Android will not install it. Never commit `keystore.properties`, a `.jks` file or a secret.

---

## Quick start

1. Start your unshackle server. For local testing the upstream project documents `unshackle serve --no-key`.
2. Install the debug APK and open **Settings → Connection**.
3. Enter the server base URL **without** `/api`, and the secret key if the server uses one.
4. Press **Save** (it tests `GET /api/health` first). A successful test shows the server status and version.
5. Go to **Home** for the discover carousel and rows, or **Search** to query a service.
6. Open a title, pick episodes/tracks and options, then **Start download**.
7. Watch progress in **Library → Downloads**; finished jobs appear in **History**.

---

## First connection

| Where the app runs | Server address |
| --- | --- |
| Android emulator, server on the same computer | `http://10.0.2.2:8786` |
| Physical phone, server on the LAN | `http://<computer-LAN-IP>:8786` (for example `http://192.168.1.10:8786`) |
| Anywhere, secured | `https://unshackle.example.com` behind a TLS reverse proxy or VPN |

`localhost` and `127.0.0.1` on the phone refer to the phone itself, not your computer. Make the server listen on an interface reachable from the LAN and allow the port through the host firewall.

### HTTP and HTTPS

Android's network security policy is not disabled globally.

- **Debug builds** include a debug-only network security config that permits cleartext HTTP, which is what allows `http://192.168.x.x:8786` during development. The matching lint warning is narrowly ignored in `app/lint.xml`.
- **Release builds** enforce HTTPS (`android:usesCleartextTraffic="false"`). For a release install on a LAN, put the server behind a TLS reverse proxy (Caddy, nginx, Traefik) or use a VPN such as Tailscale. Do not weaken the release manifest to work around this.

---

## Usage examples

**Browse and hand off to Unshackle.** Home → tap a hero or row card → the discover title page → **Search on Unshackle** opens the service search with the title prefilled.

**Download a series.** Search → pick a service → open a title → select episodes → set filters or advanced options → **Start download**. The new job appears in **Library → Downloads**.

**Answer a job prompt.** Some servers ask for input mid-job. In the expanded job card, type a response and press **Send**; interactive sign-ins show a QR code to scan.

**Track a series.** On a title's details page, start tracking with the current preset. New episode codes (`SxxEyy`, `SxxEyy.N`) are detected by background sweeps, shown as unseen badges, and can be marked seen or downloaded with the stored preset.

**Clear server clutter.** **Settings → Maintenance** clears the server cache or temporary files, refreshes services, and shows the environment report and server directories.

---

## API contract

Authentication is the `X-Secret-Key` header on every request when a key is configured. The app never implements its own DRM, decryption or media pipeline.

| App area | Unshackle endpoint |
| --- | --- |
| Home, Settings | `GET /api/health`, `GET /api/services`, `GET /api/config` |
| Search | `POST /api/search`, `GET /api/profiles`, `GET /api/services` |
| Details | `POST /api/list-titles`, `POST /api/list-tracks`, `GET /api/profiles`, `GET /api/services` |
| Start download | `POST /api/download` |
| Queue | `GET /api/download/jobs`, `GET /api/download/jobs/{id}`, `DELETE /api/download/jobs/{id}`, `POST .../retry`, `POST .../priority`, `POST .../input`, `POST .../clear-finished` |
| Live progress | `GET /api/download/jobs/{id}/events` (SSE, `secret_key` query parameter) with polling fallback |
| History | `GET /api/history`, `DELETE /api/history/{id}` |
| Maintenance | `POST /api/maintenance/clear-cache`, `POST /api/maintenance/clear-temp`, `POST /api/maintenance/refresh-services`, `GET /api/env/check` |

HTTP statuses map to typed errors (401, 403, 404, 409, 422, 5xx, timeout, refused connection, invalid URL, unreadable body). `204 No Content` and structured `{error|message}` bodies are handled. Requests are not replayed except one idempotent GET retry on a transient I/O failure.

While at least one job stream is open the queue polls every 10 s as a safety net; with no open stream it polls every 2 s. The stream closes itself after a terminal event, and a failed stream falls back to polling.

**Discover** is separate from the unshackle API: the app queries `https://apis.justwatch.com/graphql` directly with the same queries the reference UI uses. Region comes from the device locale (falling back to `US`); lists are cached for 6 h, search for 10 min and title details for 1 h. If the `TRENDING_NOW` ranking is rejected, the trending rows fall back to the same real `POPULAR` list.

---

## Title tracking

The web UI's tracker is a Node process with SQLite and a poller. That server-side tracker is **not** part of the unshackle REST API, so the app implements an equivalent **device-local** tracker instead of pretending a server endpoint exists:

- Room stores tracked series, the original download preset, and one row per detected episode code (`SxxEyy`, `SxxEyy.N`). The schema is exported under `app/schemas/`.
- `WorkManager` runs a periodic sweep (interval configurable, clamped to 15 minutes … 7 days, default 6 hours, network-constrained with exponential backoff) plus a one-time forced sweep for **Check all**. The scheduler is wired at startup from `MainViewModel`.
- Each sweep re-lists a series with `POST /api/list-titles` using the stored transport/service options, inserts new codes, clears codes that return, and marks vanished codes gone.
- Existing episodes can be baselined as already seen when tracking starts, so only later arrivals are new.
- New episodes are shown as unseen badges and, with notification permission, one summary notification per sweep.
- Episode items can be marked seen, or downloaded with the stored preset via `POST /api/download`.

Differences from the web tracker: no server-side SQLite shared across devices, no tracking webhook, no cross-device sync, and no checks while WorkManager is prevented from running. Per-track intervals only skip sweeps; they cannot make a sweep run more often than WorkManager's floor and the global interval.

---

## Design system

The design system is centralised in `core/designsystem`. There are exactly two palettes — dark and light — each with fixed, hand-tuned colours; the only appearance choice is Auto (follow the device), Dark or Light. Colours are never generated at runtime and there are no accent, glass or blur controls.

The visual language is a restrained adaptation of Apple's grouped-list and Liquid Glass ideas: flat near-black (or off-white) canvases, solid content surfaces, hairline separators, a short corner ladder, one accent hue, and an Apple-style type scale. Depth comes from typography and spacing rather than gradients or glows.

Liquid glass is a material, not a decoration. `GlassSurface` is the single floating material, used only for the floating navigation bar. It is genuinely refractive: the page stack is recorded into a backdrop layer (`Modifier.appBackdropSource`, wired once in `AppNavigation`) and sampled through a gaussian blur with a specular edge highlight, so artwork scrolling underneath stays visible and softly blurred. This uses `io.github.kyant0:backdrop` (Apache-2.0). On devices without a hardware `RenderEffect` (below API 31) the same geometry is painted as a solid translucent surface, so layout and contrast never change. Everything else — content, sheets, dialogs — is a solid surface.

`Components.kt` holds the shared library (buttons, chips, segmented controls, text and secret fields, select fields, settings rows, status badges, progress bars, dialogs, bottom sheets, empty states, QR view and cover images). Motion follows the platform animator duration scale, so the system accessibility setting is respected without an in-app switch.

The browsing composition (hero, shelves, ambient artwork backdrop) and the box-blur routine are adapted from [NuvioMobile](https://github.com/NuvioMedia/NuvioMobile) (GPL-3.0); no Nuvio branding or unrelated functionality is included.

---

## Development

### Common commands

| Command | Purpose |
| --- | --- |
| `./gradlew :app:assembleDebug` | debug APK |
| `./gradlew :app:installDebug` | build and install on the connected device |
| `./gradlew :app:assembleRelease` | minified, shrunk, signed release (when `keystore.properties` exists) |
| `./gradlew :app:bundleRelease` | release AAB |
| `./gradlew :app:testDebugUnitTest` | all 34 JVM tests |
| `./gradlew :app:testDebugUnitTest --tests "*ApiContractTest"` | one suite |
| `./gradlew :app:assembleDebugAndroidTest` | compile the Compose UI test |
| `./gradlew :app:connectedDebugAndroidTest` | run it on a device/emulator |
| `./gradlew :app:lint` | Android Lint (abort-on-error, release checks in `app/build.gradle.kts`) |

`gradle.properties` enables the configuration cache, parallel builds and build caching, with a 3 GB heap. The Gradle daemon JVM is pinned to JDK 25 by `gradle/gradle-daemon-jvm.properties`.

### Variants

| Variant | Application id | Minified | Notes |
| --- | --- | --- | --- |
| `debug` | `kurumi.unshackle.debug` | no | version name suffixed `-debug`, BASIC HTTP logging with redacted headers, cleartext HTTP allowed |
| `release` | `kurumi.unshackle` | R8 + `shrinkResources` | HTTPS-only, signed only when `keystore.properties` exists |

Because the debug build has a different application id, it installs next to a release build and keeps its own settings and tracking database.

---

## Testing

`./gradlew :app:testDebugUnitTest` runs **34 JVM tests** in `app/src/test`, all off-device:

| Suite | Tests | Coverage |
| --- | --- | --- |
| `ApiContractTest` | 5 | response decoding (health, job including prompts/parameters, search, download) with MockWebServer |
| `AppErrorTest` | 4 | HTTP/IO error mapping and `safeApiCall` |
| `DetailsStateTest` | 2 | can-start rules for episodic and movie selections |
| `DiscoverModelsTest` | 3 | JustWatch envelope parsing and `ThemeMode` resolution |
| `MediaTest` | 7 | episode code/part matching, track summaries, availability and selection, job view classification |
| `OptionsTest` | 4 | option coercion and service cli-param mapping |
| `RequestsTest` | 6 | download/list/tracking request builders and option precedence |
| `TrackingDiffTest` | 3 | episode diffing |

`app/src/androidTest` contains one Compose UI test (`EmptyStateUiTest`). It compiles with `:app:assembleDebugAndroidTest`; run it with `:app:connectedDebugAndroidTest` on a connected emulator/device.

The repository has no formatter, ktlint or detekt configuration. Match the surrounding style: Kotlin official code style, 4-space indents, trailing commas in multi-line argument lists, user-visible text in `strings.xml` and never in Kotlin.

---

## Building

```bash
./gradlew :app:assembleDebug      # debug build
./gradlew :app:testDebugUnitTest  # 34 JVM tests
./gradlew :app:assembleRelease    # minified, shrunk, signed release
```

R8 and resource shrinking are enabled for release; keep rules for kotlinx.serialization, Retrofit, Room and OkHttp live in `app/proguard-rules.pro`. Android Lint is configured with `abortOnError = true` and `checkReleaseBuilds = true`; the only ignore is the debug cleartext network config, in `app/lint.xml`.

Release outputs: `app/build/outputs/apk/release/` and `app/build/outputs/bundle/release/`.

---

## Deployment

Both workflows live in `.github/workflows` and run on GitHub-hosted Ubuntu runners with Temurin JDK 25, plus `platforms;android-37.2` and `build-tools;37.0.0` installed through `sdkmanager`.

| Workflow | Trigger | What it does |
| --- | --- | --- |
| [`build.yml`](.github/workflows/build.yml) | push to `main`/`master`, pull requests, manual | runs `:app:testDebugUnitTest` and `:app:assembleDebug`, uploads the debug APK as an artifact (14-day retention) |
| [`release.yml`](.github/workflows/release.yml) | push of a `v*` tag | restores the keystore from secrets, runs the unit tests, builds and verifies the signed release APK with `apksigner`, publishes `unshackle-<tag>.apk` and its `.sha256` to a GitHub Release |

### Release secrets

`release.yml` signs with the same keystore Android requires for updates. Add these **repository secrets** (Settings → Secrets and variables → Actions):

| Secret | Value |
| --- | --- |
| `KEYSTORE_BASE64` | `base64 -w0 release.jks` |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | key alias |
| `KEY_PASSWORD` | key password |

The workflow fails fast if any is missing, and writes a throwaway `keystore.properties` that points at the decoded keystore, so the key never lands in the repository.

### Publishing a release

1. Bump `versionCode` / `versionName` in [`app/build.gradle.kts`](app/build.gradle.kts).
2. Commit, then tag and push:

   ```bash
   git tag -a v1.0.0 -m "Unshackle 1.0.0"
   git push origin v1.0.0
   ```

3. `release.yml` publishes `unshackle-v1.0.0.apk` and `unshackle-v1.0.0.apk.sha256` on the tag.

---

## Troubleshooting

| Symptom | Cause and fix |
| --- | --- |
| `SDK location not found` | `local.properties` is missing or has no `sdk.dir`; see [Installation](#from-source) |
| `Unsupported class file major version` | Gradle is not running on JDK 25; set **Gradle JDK** to 25. Check with `./gradlew --version` |
| `Failed to find target with hash string 'android-37.2'` | install it: `sdkmanager "platforms;android-37.2" "build-tools;37.0.0"` |
| "App not installed as package appears to be invalid" | you installed an unsigned release APK; install the debug APK or configure signing (see [Release signing](#release-signing)) |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | an installed copy was signed with a different key; uninstall it first. This clears local tracking data |
| Connection test fails with `http://localhost:8786` | on a phone `localhost` is the phone itself; use the computer's LAN IP or `10.0.2.2` on the emulator |
| Connection test fails from a release build over `http://` | release builds enforce HTTPS; use a TLS reverse proxy or VPN, or test with a debug build |
| Connection test times out but the server is up | the server is bound to `127.0.0.1` or the host firewall blocks the port; bind it to `0.0.0.0` and allow the port |
| `reference/unshackle-ui/` is missing | it is an optional, untracked checkout; clone it with `git clone https://github.com/unshackle-dl/unshackle-ui reference/unshackle-ui` if you want it |
| `ClassNotFoundException`/`NoSuchFieldException` in release only | a missing R8 keep rule; add it to `app/proguard-rules.pro` rather than disabling minification |
| Tracking never updates | WorkManager is blocked by battery optimisation, there is no network, or the server is unreachable; use **Check all** to force a sweep |
| No new-episode notifications | `POST_NOTIFICATIONS` is not granted; grant it in system settings |
| Home rows are empty | the JustWatch endpoint is unreachable, or the device region has no offers; retry later |

---

## Security notes

- The API secret is encrypted with AES/GCM using a 256-bit key generated in the Android Keystore and stored in DataStore; only ciphertext is persisted. `allowBackup=false` and data-extraction rules exclude app data from cloud backup and device transfer.
- The secret is sent as `X-Secret-Key`; the SSE endpoint requires the API's documented `secret_key` query parameter.
- HTTP logging is `BASIC` in debug builds and `NONE` in release; `X-Secret-Key` and `Authorization` are redacted. Request bodies and secrets are never logged.
- Cleartext traffic is permitted only in the debug manifest; release enforces HTTPS.
- Download, DRM, decryption and muxing remain server responsibilities.

---

## Known limitations

- **Discover data is JustWatch's.** The app queries `apis.justwatch.com/graphql` directly, not the web UI's Node proxy. Region is derived from the device locale (falling back to `US`), so offers and availability follow the device region; there is no in-app region picker. Adult/unrated titles are filtered out of the home rows.
- **Trending rows fall back to popular.** JustWatch is queried with `TRENDING_NOW`; if that ranking is rejected the row falls back to the same real `POPULAR` list rather than failing.
- **The discover title page is informational.** Its offers open the provider's web page; downloading still starts from Unshackle search, which the **Search on Unshackle** button opens with the title prefilled.
- **Remote-service interactive logins are not surfaced.** `GET/POST /api/remote/logins` prompts (OTP, device codes) are not implemented; a remote source that requires interactive login may fail. Local services are unaffected.
- **Tracking is device-local**, with the differences listed above. The Node tracker's webhook and shared database are not reproduced.
- **Profiles are read-only.** The API exposes no profile mutation; credentials stay on the server.
- **Media files stay on the server.** Output paths shown in job/history details are server paths.
- **Release requires HTTPS.** LAN HTTP is a debug-only convenience.
- **Music/other non-episodic content** follows the web UI's whole-title flow; episode tracking applies to series only.
- All user-facing strings live in `res/values/strings.xml` and ship in English; dates, times and sizes are formatted with `Locale.ENGLISH`. Add `res/values-<locale>/strings.xml` to translate without touching Kotlin.
- Baseline Profiles are not generated. `profileinstaller` is present so a profile can be added on top of the current entry points without app changes.

---

## Contributing

- Keep `reference/unshackle-ui/` pristine so upstream diffs stay readable:

  ```sh
  git -C reference/unshackle-ui status        # must stay clean; don't edit it
  ```

- Port upstream features by comparing against the checkout, then implementing the behaviour in the Android code (see the [API contract](#api-contract)). Never call web-only endpoints that the unshackle REST API does not expose.

  ```sh
  git -C reference/unshackle-ui pull             # fetch the latest upstream commits
  git -C reference/unshackle-ui diff --stat      # see what changed
  ```

- Run `./gradlew :app:testDebugUnitTest` and `./gradlew :app:assembleDebug` before opening a pull request; CI runs both on every push and PR.
- Match the surrounding style and the existing package layout. Put user-visible text in `strings.xml`, never in Kotlin.
- Add or update tests when a change touches parsing, request builders, option handling or tracking logic.
- Do not commit `local.properties`, `keystore.properties`, `*.jks` or any secret.

---

## License

Released under the [GNU General Public License v3.0](LICENSE.md). Copyright © 2026 Kurumi.

You may run, study, share and modify the software. If you distribute the program or a modified version, you must make the complete corresponding source available under the same license and keep the copyright and license notices intact. There is no warranty for this free software.

The UI and request shapes are derived from [unshackle-ui](https://github.com/unshackle-dl/unshackle-ui) (GPL-3.0); the backend is [unshackle](https://github.com/unshackle-dl/unshackle). Do not use unshackle for content you do not have the rights to.

The license covers this source code only. It does not grant any rights to third-party content, trademarks or services.
