# Pomodoro

A Pomodoro timer app for Android with Wear OS companion support.

## Features

- **Focus timer** — 25 min focus, 5 min short break, 15 min long break (all configurable)
- **Auto-progression** — automatically advances to the next session; long break every 4 pomodoros
- **Task tracking** — create tasks, assign sessions, track estimated vs. completed pomodoros
- **Session history** — logs every session (completed, interrupted, or skipped) with timestamps
- **Interruption tracking** — record and count interruptions during focus sessions
- **Background timer** — foreground service keeps the timer running with persistent notification actions (pause, skip)
- **Home screen widget** — Glance-based widget showing current timer state
- **Wear OS** — companion app syncs timer state in real time; control play/pause/skip/stop from your wrist

## Modules

| Module | Description |
|--------|-------------|
| `:app` | Phone app — UI, timer service, widget, phone↔watch sync |
| `:shared` | Room database, repositories, and data models shared across modules |
| `:wear` | Wear OS companion app |

## Tech Stack

- **UI** — Jetpack Compose, Material3, Navigation Compose
- **Architecture** — MVVM, Repository pattern, StateFlow
- **DI** — Hilt 2.51.1
- **Database** — Room 2.6.1
- **Preferences** — DataStore
- **Widget** — Glance 1.0.0
- **Wear sync** — Wearable Data Layer API (DataClient + MessageClient)
- **Async** — Kotlin Coroutines 1.8.1
- **Min SDK** — 26 | **Target SDK** — 34

## Getting Started

1. Clone the repo
2. Open in Android Studio Hedgehog or later
3. Sync Gradle
4. Run the `:app` configuration on a phone (API 26+)
5. Optionally run the `:wear` configuration on a paired Wear OS device or emulator
