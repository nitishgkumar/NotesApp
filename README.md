# NotesApp

An offline-first, secure notes app for Android. It is built as an enterprise-style reference project with **Jetpack Compose**, **multi-module clean architecture**, **Kotlin Coroutines & Flow**, **Hilt**, an **encrypted Room database (SQLCipher)** and a **mocked REST backend**. You can run it end to end without a real server.

> Demo login (mock flavour): `demo@notesapp.dev` / `Demo@123`

---

## Screenshots

| Sign in | Notes | Editor |
|:---:|:---:|:---:|
| <img src="docs/screenshots/login.png" width="240" alt="Sign-in screen with demo account card"> | <img src="docs/screenshots/notes.png" width="240" alt="Notes grid with pinned and other sections"> | <img src="docs/screenshots/editor.png" width="240" alt="Editing a note with tags and colour picker"> |

| Dark mode | Settings | Sign out |
|:---:|:---:|:---:|
| <img src="docs/screenshots/notes-dark.png" width="240" alt="Notes grid in dark theme"> | <img src="docs/screenshots/settings.png" width="240" alt="Settings screen"> | <img src="docs/screenshots/sign-out.png" width="240" alt="Sign-out confirmation dialog"> |

---

## Features

| Area | What it does |
|---|---|
| Notes grid | A staggered card grid with pinned and other sections, colour-coded cards, tags and relative timestamps |
| Search and filter | Debounced full-text search, plus filter chips for All, Pinned and each tag |
| Editor | Title, body, up to 5 tags and a colour picker. Saves on back, survives process death through `SavedStateHandle` |
| Delete and undo | Soft delete with an undo snackbar |
| Offline-first sync | Writes go to the local DB first. WorkManager pushes pending changes and pulls the remote delta, with exponential backoff |
| Sync status | Each card shows a synced, pending or failed icon. Pull to refresh starts a sync |
| Auth | Login with access and refresh tokens. Expired tokens refresh themselves |
| Security | Encrypted DB, encrypted tokens, biometric or device-credential app lock, no backups, no cleartext traffic |
| Settings | Theme (system, light or dark), app lock toggle, Sync now, last-synced time, environment and version, sign out |
| Theming | Material 3, light and dark, edge-to-edge, splash screen |

---

## Tech stack

| Concern | Library |
|---|---|
| Language | Kotlin 2.1, Coroutines, Flow, kotlinx.serialization, kotlinx-datetime |
| UI | Jetpack Compose (BOM 2024.12), Material 3, type-safe Navigation Compose 2.8 |
| DI | Hilt 2.54 (with `hilt-work` and `hilt-navigation-compose`) |
| Local storage | Room 2.6 + SQLCipher 4.6, DataStore Preferences |
| Background work | WorkManager with `@HiltWorker` |
| Networking | Retrofit 2.11, OkHttp 4.12, a mock interceptor, an auth interceptor, certificate pinning (prod) |
| Security | Android Keystore AES-256-GCM, AndroidX Biometric |
| Build | Gradle 8.11 (Kotlin DSL), AGP 8.7, KSP, version catalog, `build-logic` convention plugins |
| Testing | JUnit4, MockK, Turbine, kotlinx-coroutines-test |
| Logging | Timber (removed from release builds by R8) |

---

## Architecture

The project follows **clean architecture** with a strict dependency rule: dependencies point inward toward `domain` and `model`, and features never depend on each other.

```
                        ┌──────────────┐
                        │     :app     │  Application, MainActivity, NavHost,
                        └──────┬───────┘  app lock, BuildConfig → NetworkConfig
             ┌─────────────────┼──────────────────┬────────────────┐
     ┌───────▼──────┐  ┌───────▼──────┐  ┌────────▼─────┐  ┌───────▼──────┐
     │ :feature:auth│  │:feature:notes│  │:feature:editor│ │:feature:     │
     │              │  │              │  │               │ │  settings    │
     └───────┬──────┘  └───────┬──────┘  └────────┬─────┘  └───────┬──────┘
             └────────────┬────┴──────────────────┴────────────────┘
                          │  (use cases + models + design system)
              ┌───────────▼───────────┐     ┌──────────────────┐
              │     :core:domain      │     │ :core:designsystem│
              │ (pure Kotlin / JVM)   │     └──────────────────┘
              │ use cases, repository │
              │ interfaces            │
              └───────────▲───────────┘
                          │ implements
              ┌───────────┴───────────┐
              │      :core:data       │  offline-first repositories,
              │                       │  SyncWorker, SyncScheduler
              └──┬────────┬────────┬──┘
       ┌─────────▼┐ ┌─────▼─────┐ ┌▼─────────────┐
       │:core:    │ │:core:     │ │:core:        │
       │ database │ │ network   │ │ datastore    │
       │ Room +   │ │ Retrofit +│ │ session +    │
       │ SQLCipher│ │ mock API  │ │ preferences  │
       └────┬─────┘ └───────────┘ └──────┬───────┘
            └──────────┬─────────────────┘
                 ┌─────▼──────┐
                 │:core:      │  Keystore AES-GCM, biometric
                 │ security   │
                 └────────────┘

  Shared by all: :core:model (entities) · :core:common (AppResult, dispatchers)
  Tests only:    :core:testing (MainDispatcherRule)
```

### Modules

| Module | Responsibility |
|---|---|
| `:app` | Entry point: `NotesApplication` (Hilt, WorkManager factory), `MainActivity` (splash, theme, edge-to-edge, lock overlay), `NotesNavHost`, flavour config |
| `:core:model` | Plain Kotlin data classes: `Note`, `User`, `UserPreferences`, `SyncStatus`, `NoteColor`, `NoteFilter` |
| `:core:common` | `AppResult` / `AppError`, the `@Dispatcher` qualifier, `@ApplicationScope` |
| `:core:domain` | **Pure JVM module.** Repository interfaces and single-purpose use cases (`SaveNoteUseCase`, `ObserveNotesUseCase`, `LoginUseCase`, `SyncNotesUseCase` and others) holding the validation and business rules |
| `:core:data` | `OfflineFirstNotesRepository`, `DefaultAuthRepository`, DTO mappers, `SyncWorker`, `WorkManagerSyncScheduler` |
| `:core:database` | Room entities, DAO and DB, encrypted with SQLCipher. Passphrase handling |
| `:core:network` | Retrofit APIs, DTOs, `AuthInterceptor`, `MockBackend` and `MockInterceptor`, OkHttp setup |
| `:core:datastore` | Encrypted session store (tokens) and user preferences (DataStore) |
| `:core:security` | `KeystoreCryptoManager` (AES-256-GCM), `BiometricAuthenticator` |
| `:core:designsystem` | `NotesTheme`, colour palette, note card colours, shared composables |
| `:core:testing` | Shared test utilities |
| `:feature:*` | One module per screen: UI (Compose), `ViewModel`, UI state and effects, navigation route |

### Build logic: convention plugins

Module build files stay to a few lines because shared config lives in `build-logic/convention`:

| Plugin | Applies |
|---|---|
| `notes.android.application` | AGP app, Kotlin, SDK levels, Java 17 |
| `notes.android.application.compose` / `notes.android.library.compose` | Compose compiler plus the BOM |
| `notes.android.library` | Android library defaults; namespace derived from the module path |
| `notes.android.feature` | Library + Compose + Hilt, plus the standard feature dependencies |
| `notes.android.hilt` | Hilt plugin, KSP and the compiler |
| `notes.android.room` | Room plugin, KSP and the schema export dir |
| `notes.jvm.library` | Pure Kotlin/JVM module (`:core:domain`, `:core:model`, `:core:common`) |

All versions live in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

---

## Presentation layer: MVI / unidirectional data flow

```
   UI (Composable)  ── event ──▶  ViewModel  ── calls ──▶  UseCase ──▶ Repository
         ▲                          │
         │    StateFlow<UiState>    │   Channel<Effect> (one-off: snackbar, navigate)
         └──────────────────────────┘
```

* Each screen has a stateful `XxxScreenRoute` that collects state with `collectAsStateWithLifecycle()`, and a stateless `XxxScreen`, which is easy to preview and test.
* The ViewModel exposes a single `StateFlow<UiState>`, built with `combine(...)` and `stateIn(WhileSubscribed(5_000))`. One-off events go through a `Channel` as `Effect`s.
* Search uses `debounce` plus `flatMapLatest`, so only the newest query runs.
* Type-safe navigation: `@Serializable` routes, for example `EditorRoute(noteId: String?)`, read with `savedStateHandle.toRoute()`.

---

## Data layer: offline-first sync

```
 save/delete ─▶ Room (syncStatus = PENDING) ─▶ UI updates immediately from the Room Flow
                      │
                      └─▶ SyncScheduler.requestSync()  (unique WorkManager job)
                                     │
                              SyncWorker ─▶ SyncNotesUseCase ─▶ repository.sync()
                                     │
              1. PUSH  pending upserts / deletes   →  PUT / DELETE /notes/{id}
              2. PULL  GET /notes?since=lastSyncedAt
              3. MERGE in one @Transaction; notes still PENDING locally are skipped
              4. save lastSyncedAt
```

* **Single source of truth:** the UI only observes Room. The network never feeds the UI directly.
* **Conflict policy:** last write wins on `updatedAt`. Local pending edits are never overwritten by a pull.
* **Soft delete:** `is_deleted` lets an undo work and lets a delete sync before the row is hard-deleted.
* **Reliability:** WorkManager with `APPEND_OR_REPLACE` and exponential backoff (up to 5 attempts), plus a 6-hourly periodic sync. A `Mutex` stops overlapping syncs.
* **Errors:** remote calls go through `safeApiCall` and return `AppResult`. `CancellationException` is always rethrown so structured concurrency keeps working.

---

## Security

| Threat | Mitigation |
|---|---|
| Database file read from a rooted device or a backup | **SQLCipher** encrypts the whole DB. The 256-bit passphrase is random, encrypted with a **Keystore** AES-GCM key, and stored in `noBackupFilesDir`. A raw key skips the slow PBKDF2 step |
| Token theft | Access and refresh tokens are encrypted with the Keystore before they go into DataStore |
| Shoulder surfing or a lost device | Optional **biometric / device-credential app lock**. It re-locks when the app goes to the background |
| Backup extraction | `allowBackup=false`, plus data-extraction rules that exclude everything |
| Network snooping | `cleartextTrafficPermitted=false`, **certificate pinning** in prod, and the `Authorization` header redacted from logs |
| Token expiry | `AuthInterceptor` refreshes the token ahead of expiry (30 s margin) and retries on 401. A `Mutex` makes sure only one refresh runs. A failed refresh signs the user out |
| Reverse engineering | R8 minification in release. Timber logging is stripped |

---

## Mock backend

There is no real server. In the `mock` flavour an OkHttp `MockInterceptor` (added last in the chain, so the auth and logging interceptors still run) serves the REST API from `MockBackend`:

* State is kept in `noBackupFilesDir/mock_server_state.json`, seeded from `assets/mock/seed_notes.json` (8 notes).
* It simulates **real-world conditions**: network latency, about 10% random `503` errors (which exercise retry and backoff), and **2-minute access tokens** (which exercise token refresh).
* Endpoints: `POST auth/login`, `POST auth/refresh`, `GET notes?since=`, `PUT notes/{id}`, `DELETE notes/{id}`.

The `prod` flavour uses the same code path with a real `BASE_URL` and certificate pinning. Only `NetworkConfig` changes.

### Build variants

| Variant | Application ID | Backend |
|---|---|---|
| `mockDebug` | `com.app.notesapp.mock.debug` | In-app mock server **(use this one)** |
| `prodDebug` | `com.app.notesapp.debug` | `BASE_URL` from `BuildConfig` |
| `*Release` | without the `.debug` suffix | R8 minified |

---

## Testing

Domain logic is pure Kotlin, so its tests run on the JVM without an emulator:

| Test | Covers |
|---|---|
| `SaveNoteUseCaseTest` | Validation (blank or too-long title), tag normalisation and limits, timestamps and IDs |
| `ObserveNotesUseCaseTest` | Pinned-first ordering, search, tag filter and pinned filter |
| `LoginUseCaseTest` | Email and password validation, and delegation to the repository (MockK) |

Test doubles (`FakeNotesRepository`, `FixedTimeProvider`, `SequentialIdGenerator`) make the tests deterministic. Time and IDs are injected through `TimeProvider` and `IdGenerator`.

```bash
./gradlew test
```

---

## Getting started

**Requirements:** Android Studio Ladybug or newer, JDK 17, Android SDK 35.

1. Open the project root in Android Studio and let Gradle sync.
2. Select the **`mockDebug`** build variant.
3. Run on an emulator or device (API 26+).
4. Sign in with `demo@notesapp.dev` / `Demo@123`.

From the command line:

```bash
./gradlew assembleMockDebug      # build the APK
./gradlew installMockDebug       # install it on a connected device
./gradlew test                   # unit tests
```

---

## Project structure

```
NotesApp/
├── app/                      # Application module
├── build-logic/convention/   # Gradle convention plugins
├── core/
│   ├── common/  model/  domain/        # pure Kotlin
│   ├── data/  database/  network/  datastore/  security/
│   ├── designsystem/  testing/
├── feature/
│   ├── auth/  notes/  editor/  settings/
├── gradle/libs.versions.toml # version catalog
└── settings.gradle.kts
```

---

## Possible next steps

* ViewModel and repository tests, Compose UI tests and screenshot tests
* Detekt / ktlint plus a GitHub Actions CI pipeline
* Paging 3 for large note sets, and a full-text search index (FTS4)
* Rich text and attachments; home-screen widget
