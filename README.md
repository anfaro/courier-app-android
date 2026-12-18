# Courier Android

[![Android CI](https://github.com/anfaro/courier-app-android/actions/workflows/ci.yml/badge.svg)](https://github.com/anfaro/courier-app-android/actions/workflows/ci.yml)

Native Android app for **Courier Super Apps** — Kotlin + Jetpack Compose, offline-first
(Room is the local source of truth), syncing with the existing
[`courier-app`](https://github.com/anfaro/courier-app) Next.js backend.

Package: `com.anfaro.courier` (debug builds: `com.anfaro.courier.debug`, version suffix `-debug`).
Min SDK 26 · Target SDK 36 · Compile SDK 37.

## Features

- **Today dashboard** — greeting, next incoming, pending deliveries with one-tap complete,
  sync status, quick actions, compact earnings.
- **Deliveries (sessions)** — sessions with cutoff-period filtering (7–20 / 21–6),
  incomings, inline status chips, split-delivery modal for multi-package deliveries,
  delivered/returned are final, finalized sessions are read-only.
- **Placeholder incomings** — create an incoming with a package count (e.g. 60) and assign
  packages to real customers later from an assignment modal (search, package-count stepper,
  quick-add new customer), instead of adding customers one by one up front.
- **Customers & clusters** — offline list/detail/editor, house photos, GPS pin editing
  (use my location / pick on map / manual coordinates), visit history with check-in/out,
  share tokens, call/WhatsApp/navigate shortcuts.
- **House photos (cache-first)** — pick from gallery or camera (EXIF-rotated, downscaled,
  JPEG-compressed), staged locally right away, then uploaded in the background by the sync
  engine to the backend (`/api/upload` → Cloudflare R2) and attached to the customer.
- **Map** — MapLibre Native + OpenStreetMap tiles, OSRM routing, stop selection/filtering,
  start-point link/My Location, ETA, saved routes, route planner panel.
- **Gallery** — offline house-photo browser with customer analytics and per-customer editor.
- **Earnings & global search** — cutoff-period earnings; unified customer/cluster/session/staff search.
- **Admin hub** (superadmin) — health, fleet/performance, logs, maintenance, CSV import/export, backup/restore.
- **Material You** — dynamic wallpaper color on Android 12+ (with a baseline brand scheme
  fallback), Light/Dark/System persisted theme, floating auto-hide bottom bar, adaptive
  rail layout at ≥600dp, two-pane lists at ≥840dp.
- **Auto-geocode** — when enabled in Settings, marking a pin-less customer Delivered
  captures the device GPS fix and stores it as the customer’s pin.

## Architecture

```
Compose UI (feature modules)
        │
        ▼
Repositories (core:data) ──► Room (core:database) = local source of truth
        │                            │
        ▼                            ▼
  Outbox mutations ───────► SyncEngine ──► Next.js sync API ──► PostgreSQL
        ▲                            │
        └────── cursor pull ◄────────┘
```

**Sync protocol**

- Every local save writes Room first and enqueues an outbox mutation; WorkManager/foreground sync pushes outbox batches (idempotent `clientMutationId`, safe retries).
- Pull is cursor-based over an append-only `sync_changes` log; `cursor=0` (or manual full resync) returns a snapshot.
- Push results: `applied` (server data wins locally), `conflict` (server copy applied), `rejected` (marked failed), `blocked` (stays pending, dependency missing).
- A self-healing repair pass runs before each push: known stuck items (blank-address customer upserts, “already exists” incoming conflicts, stale-baseVersion session/delivery upserts) are patched/reset to PENDING. Superseded stale items are dropped instead of resurrected.
- IDs are client-generated 7-character nanoids. Coordinates and package amounts are stored as text.
- The singleton **placeholder customer** (`PLACEH0`, “Placeholder”) holds unassigned packages. It is filtered out of Android lists/pickers and protected from deletion on both app and server.

## Modules

| Module | Purpose |
|---|---|
| `:app` | Application shell, adaptive scaffold, DI wiring |
| `:core:designsystem` | Material You theme/tokens, shared components (`CourierCard`, `HousePhotoField`, steppers), image compression |
| `:core:database` | Room entities, DAOs, database |
| `:core:network` | Ktor client, API DTOs (login/refresh, sync push/pull, upload, admin, routing) |
| `:core:data` | Repositories, `SyncEngine`, outbox writer, auth/session store, location + staged-photo storage |
| `:feature:auth` | Login |
| `:feature:home` | Today, Earnings, global Search |
| `:feature:sessions` | Sessions, incomings, deliveries (incl. placeholder assignment + split modal) |
| `:feature:customers` | Customers list/detail/editor (photos, GPS), visit history |
| `:feature:clusters` | Clusters list/detail |
| `:feature:map` | MapLibre map, route planner, saved routes, pick-on-map mode |
| `:feature:gallery` | House-photo gallery + editor |
| `:feature:admin` | Admin hub |
| `:feature:settings` | Profile, rates/target/geocode settings, appearance (dynamic color, theme mode), sync status/issues |

## Building

Prerequisites: **JDK 21** (Temurin) and the Android SDK. The project is normally built in
GitHub Actions; locally:

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

### Backend configuration

The app talks to the `courier-app` backend (login, sync, upload, admin APIs). Configure
the base URL via (first match wins): environment variable `API_BASE_URL`, Gradle property
`-Pcourier.apiBaseUrl=...`, or the `API_BASE_URL` GitHub Actions repository variable.

- Debug builds default to `http://10.0.2.2:3000/` (Android Emulator → host `localhost:3000`).
- Release builds require an `https://` URL.

Backend setup (in the `courier-app` repo): run the mobile-sync migration
(`npm run migrate:mobile-sync`) — the app needs `/api/mobile/login`,
`/api/mobile/refresh`, and `/api/mobile/sync/*` endpoints.

## CI/CD & releases

- Pushes/PRs to `main` → unit tests, Android lint, signed debug APK artifact
  (`courier-debug-apk`). The debug APK is signed with a persistent keystore, so installs
  **update in place** (no uninstall between CI builds).
- Tags `v*.*.*` → signed release APK + AAB attached to a GitHub Release.
- One-time uninstall is required only when switching signing keys.

Required repository secrets (Settings → Secrets and variables → Actions):

| Secret | Purpose |
|---|---|
| `ANDROID_DEBUG_KEYSTORE_BASE64` | Base64-encoded stable debug keystore (CI builds) |
| `ANDROID_DEBUG_KEYSTORE_PASSWORD` | Debug keystore password |
| `ANDROID_DEBUG_KEY_ALIAS` | Debug key alias |
| `ANDROID_DEBUG_KEY_PASSWORD` | Debug key password |
| `ANDROID_KEYSTORE_BASE64` | Release keystore for tagged builds |
| `ANDROID_KEYSTORE_PASSWORD` | Release keystore password |
| `ANDROID_KEY_ALIAS` | Release key alias |
| `ANDROID_KEY_PASSWORD` | Release key password |

Plus the `API_BASE_URL` repository **variable** with the production HTTPS URL.
With PKCS12 keystores the key password must equal the store password.
