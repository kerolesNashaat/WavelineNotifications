# Waveline Notifications

A small Android app that schedules **local push notifications**. Notifications are
loaded from a remote XML feed, listed in a `RecyclerView`, and each one can be
scheduled to fire after a given delay — individually or cancelled in bulk.

Built for the Waveline Media Android task.

## Features

### Activity A — list (`MainActivity`)
- Parses notifications from the XML feed while showing a **progress bar**.
  Feed: `http://lynxapp.com/localalerts.php`
- Displays the notifications in a **RecyclerView** (Material cards).
- Tapping an item opens **Activity B**.
- Action-bar **"Cancel All"** cancels every scheduled notification.
- **Reloads** the data when the app returns from the background.
- Pull-to-refresh, plus empty/error states with retry.

### Activity B — detail (`DetailActivity`)
- Shows the notification title and a **"Schedule this notification"** button.
- Scheduling fires the notification after the required time and shows a
  **confirmation dialog**.
- Action-bar **"Cancel"** cancels only this notification (when it is scheduled).

### General
- Tapping a fired notification just **opens the app** (without recreating it if
  it is already open — `singleTask` + launcher intent).
- **Material 3** design.
- **Portrait and landscape** supported for all screens (state survives rotation
  via the MVI `ViewModel`s).

## Architecture

Clean architecture (domain / data / presentation) with **MVI** on the
presentation layer, kept deliberately lean for a two-screen app:

- **domain** — framework-free: the `NotificationItem` model plus the
  `NotificationRepository` and `NotificationScheduler` **interfaces**. This is the
  dependency-inversion boundary; `data` depends on `domain`, never the reverse.
- **data** — a Retrofit API, a DOM-based XML parser, the repository that fetches
  and parses, and local persistence (`ScheduledStore`).
- **core** — the Android system integrations (the outermost "frameworks" ring):
  the `AlarmManager` scheduler (which implements the domain
  `NotificationScheduler`), the `BroadcastReceiver`, and the
  `NotificationManager` helper. Keeps `android.*` system services out of `data`.
- **presentation (ui)** — one self-contained MVI `ViewModel` per screen: an
  immutable **State** (`StateFlow`), **Intents** via `onIntent`, and one-off
  **Effects** (navigation, dialogs) over a `Channel`. ViewModels depend only on
  the domain interfaces.
- **Hilt** wires the layers together.

> No use-case layer: the fetch/schedule/cancel operations carry no business
> logic beyond delegating to a repository/scheduler, so use cases would just be
> pass-throughs. They can be added later if real logic appears.

```
com.waveline.localnotifications
├── WavelineApp                      # @HiltAndroidApp
├── domain
│   ├── model/NotificationItem
│   ├── repository/NotificationRepository   # interface
│   └── scheduler/NotificationScheduler     # interface
├── data
│   ├── remote/NotificationApi               # Retrofit (Scalars)
│   ├── remote/NotificationXmlParser         # DOM parser (unit-testable)
│   ├── repository/NotificationRepositoryImpl
│   └── local/ScheduledStore                 # scheduled ids (Preferences DataStore, Flow)
├── core                                     # Android integrations (frameworks ring)
│   ├── AlarmSchedulerImpl                   # implements NotificationScheduler (AlarmManager)
│   ├── NotificationReceiver                 # BroadcastReceiver -> shows notification
│   ├── NotificationHelper                   # NotificationManager channel + builder
│   └── NotificationConstants
├── di                                       # Hilt modules
└── ui
    ├── list/   (Activity A)
    └── detail/ (Activity B)
```

### How scheduling works
`AlarmManager` fires a `PendingIntent` (keyed by the notification id) to
`NotificationReceiver`, which posts the notification. Using the id as the request
code makes individual **Cancel** and **Cancel All** straightforward. Scheduled ids
are persisted in `ScheduledStore` so cancellation survives process death. Exact
alarms are used when permitted (API 31+), with an inexact fallback otherwise.

## Tech stack
- Kotlin, Coroutines + Flow
- Clean architecture + MVI, AndroidX `ViewModel` / Lifecycle
- Hilt (DI)
- Retrofit + Scalars converter (networking) + JDK DOM (XML parsing)
- Preferences DataStore (reactive persistence)
- Material 3, ViewBinding, RecyclerView, SwipeRefreshLayout
- JUnit + Mockito (unit tests)

## Requirements
- Android Studio (bundled JDK 17/21)
- `minSdk` 24 · `targetSdk`/`compileSdk` 35
- AGP 8.7.3 · Gradle 8.11.1 · Kotlin 2.1.0

## Build & run
```bash
./gradlew assembleDebug        # build the debug APK
./gradlew testDebugUnitTest    # run unit tests
./gradlew installDebug         # install on a connected device/emulator
```
The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

> The feed is served over plain HTTP, so cleartext is allowed for `lynxapp.com`
> only (see `res/xml/network_security_config.xml`); all other traffic stays HTTPS.

## Tests
- `NotificationXmlParserTest` — feed parsing (happy path, missing fields, empty).
- `ListViewModelTest` — load success/error states and Cancel-All delegation.
