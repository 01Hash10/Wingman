# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Wingman (internally "TinderMirror v2") is a native Android app that communicates directly with the Tinder API (`api.gotinder.com`). It mirrors Tinder data locally, runs automations, and provides a dashboard — all on-device with no proxy, VPN, or root required. The auth token is obtained once via Tinder Web DevTools and pasted into the app.

The complete specification lives in `project.md` (written in Portuguese). Security lessons and anti-detection strategy are in `ocorrencia.md`. **Always consult both as source of truth.**

## Build & Run

Android project using Gradle with Kotlin DSL.

- **Build**: Open in Android Studio, standard Gradle build (`./gradlew assembleDebug`)
- **Namespace**: `com.tindermirror`
- **SDK**: compileSdk 35, targetSdk 35, minSdk 26
- **Annotation processing**: KSP (not kapt)

## Architecture

Clean Architecture with MVVM, organized under `com.tindermirror/`:

| Layer | Package | Role |
|-------|---------|------|
| App | `app/` | `TinderMirrorApp` (Hilt setup), `MainActivity` (single Activity, Compose) |
| Data | `data/api/` | `TinderApi` (OkHttp direct calls), interceptors for headers + token expiry |
| Data | `data/db/` | Room database (5 entities: matches, messages, profiles_seen, automation_rules, cron_jobs) |
| Data | `data/repository/` | `MatchRepository`, `MessageRepository`, `SyncRepository` |
| Data | `data/auth/` | `TokenManager` — EncryptedSharedPreferences (AES256-GCM) |
| Data | `data/preferences/` | `UserPreferences` — DataStore |
| Domain | `domain/sync/` | `SyncEngine` — full sync (paginated) + incremental sync (`/updates` polling) |
| Domain | `domain/automation/` | `AutomationEngine` — rule-based triggers (new_match, new_message, keyword, schedule) and actions (send_message, notify, like, log) |
| Domain | `domain/analytics/` | `StatsCalculator` |
| Work | `work/` | WorkManager workers (`SyncWorker`, `BackupWorker`, etc.) + `CronScheduler` |
| UI | `ui/` | Jetpack Compose screens with Hilt ViewModels, Navigation Compose |
| Service | `service/` | `TinderNotificationListener` — intercepts Tinder notifications for real-time events |
| DI | `di/` | Hilt modules: `NetworkModule`, `DatabaseModule`, `WorkModule` |

### Key data flow
```
Tinder Notification → NotificationListener → incremental sync → automation engine
WorkManager (periodic) → SyncEngine → Room DB → Flow → ViewModel → Compose UI
```

## Tech Stack

- **Language**: Kotlin (coroutines + Flow for all async)
- **HTTP**: OkHttp 4 (no Retrofit — direct calls with `Request.Builder`)
- **Serialization**: kotlinx.serialization (no Gson/Moshi)
- **Database**: Room with KSP compiler, DAOs return `Flow<T>`
- **DI**: Hilt with `@HiltViewModel`, `@HiltWorker`
- **UI**: Jetpack Compose + Material 3 + Navigation Compose
- **Background**: WorkManager (periodic) + AlarmManager (exact cron)
- **Charts**: Vico (compose-m3)
- **Security**: `androidx.security:security-crypto` for encrypted token storage

## Anti-Detection Conventions (CRITICAL — read `ocorrencia.md` for full context)

The app presents itself as **Tinder Web (browser)**, NOT as an Android client. The token comes from a web session, so the backend expects web-consistent headers. Mismatching platform caused an account suspension.

### Identity headers (`TinderInterceptor`)
- `platform: "web"` — NEVER `"android"`
- `User-Agent`: Chrome browser string (mobile or desktop, matching token origin)
- `Origin: https://tinder.com` + `Referer: https://tinder.com/`
- `persistent-device-id`: UUID persisted once via `SessionManager`, ideally captured from the browser's IndexedDB alongside the token
- `app-session-id`, `user-session-id`, `*-time-elapsed`: managed by `SessionManager`

### Rate limiting (`HumanRateLimiter`)
- Per-request-type minimum delays (30s for updates, 5s for matches, 2s for messages)
- Gaussian jitter (not uniform random) for human-like timing
- Automatic long pauses every 15-25 requests
- NEVER burst requests

### Boot sequence (`SyncEngine.safeBootSequence()`)
- First run must follow: profile → pause → updates → pause → matches (small batch)
- No recs/swipe on boot — real users check matches/messages first

### Prohibited
- Emulators of any kind (fingerprint detection)
- Mixing web/android platform for the same token
- Fixed-interval polling (use variable intervals)
- Mass swipe (>50 likes/hour) or identical messages to multiple matches

## Language

The project spec (`project.md`) and UI strings are in **Brazilian Portuguese**. Follow the same language for user-facing strings unless told otherwise.
