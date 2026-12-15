# Courier Android

Native Android app for **Courier Super Apps** — Kotlin, Jetpack Compose, offline-first Room storage, and a sync client for the existing `courier-app` backend.

## Stack

- Kotlin + Jetpack Compose + Material 3
- Hilt dependency injection
- Room (local source of truth), Ktor client, kotlinx.serialization, WorkManager
- DataStore + Android Keystore-backed session storage
- MapLibre Native planned for maps/route views
- Min SDK 26, target/compile SDK 36

## Modules

- `:app` — application shell, navigation, DI wiring
- `:core:designsystem` — theme, typography, shared UI components
- `:core:database` — Room entities, DAOs, database
- `:core:network` — Ktor HTTP client, API DTOs
- `:core:data` — session/auth repositories and sync layer
- `:feature:*` — feature vertical slices (auth, home, customers, clusters, sessions, earnings, search, settings, gallery, admin)

## Building

The project is built in GitHub Actions (Android SDK is not available inside Termux).

- Pull requests and pushes to `main` run tests, Android lint, and build a debug APK artifact.
- Tags `v*.*.*` build signed release APK + AAB and attach them to a GitHub Release.

### Local configuration

`API_BASE_URL` can be supplied as a GitHub Actions repository variable, a Gradle property (`-Pcourier.apiBaseUrl=...`), or an environment variable. Debug builds default to `http://10.0.2.2:3000/`; release builds require an `https://` URL.

### Release secrets

Configure these in the repository settings before creating a `v*.*.*` tag:

| Secret | Purpose |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded release keystore |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | Key alias |
| `ANDROID_KEY_PASSWORD` | Key password |

And the repository variable `API_BASE_URL` with the production HTTPS URL.

## Status

Phase 0 foundation: app shell, login via `/api/mobile/login`, local Room schema, theme, and CI/release workflows.
