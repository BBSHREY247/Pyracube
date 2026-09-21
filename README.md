# Pyracube

<p align="center">
  <b>Your music. Your storage. Your way.</b>
</p>

<p align="center">
  A modern, offline-first Android music player built for people who want full control over their music library.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-green?style=for-the-badge&logo=android" />
  <img src="https://img.shields.io/badge/Kotlin-2.2.10-purple?style=for-the-badge&logo=kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-blue?style=for-the-badge&logo=jetpackcompose" />
  <img src="https://img.shields.io/badge/Status-Active%20Development-orange?style=for-the-badge" />
</p>

---

## About Pyracube

**Pyracube** is an offline-first Android music player designed around your local music collection.

No cloud subscriptions. No streaming required. Pyracube lets you manage and play music stored on your device or SD card while keeping all playback and library data completely local.

> **Give users control over their music, their storage, and how they listen.**

---

## Features

### Music Library

| Feature | Status |
|---|---|
| Scan music from Android MediaStore | Done |
| Scan music from a user-selected folder (SAF) | Done |
| Support for external SD card storage | Done |
| Read embedded song metadata (title, artist, album, duration) | Done |
| Extract and cache album artwork | Done |
| Sort by title, artist, or date added | Done |
| Ascending / descending sort with persisted preferences | Done |
| Refresh library when files change externally | Done |
| Preserve metadata across library refreshes | Done |

### Playback

| Feature | Status |
|---|---|
| Local music playback via Media3 (ExoPlayer) | Done |
| Background playback with foreground service | Done |
| Lock screen and notification media controls | Done |
| Play / Pause / Next / Previous | Done |
| Smooth seeking with drag and tap | Done |
| Album artwork display during playback | Done |
| Mini player with playback controls | Done |

### Smart Shuffle

Pyracube implements a **cycle-aware shuffle** system instead of simple randomization.

Every time shuffle is enabled, a unique ordering of all queued songs is generated. Songs play through that cycle in order without repeating. When the cycle completes, a fresh cycle is generated automatically.

| Feature | Status |
|---|---|
| Cycle-aware shuffle (no repeats within a cycle) | Done |
| Persistent shuffle order across app restarts | Done |
| Completed song tracking per cycle | Done |
| New cycle auto-generation after completing one | Done |
| Shuffle state restoration on restart | Done |

### Repeat

| Feature | Status |
|---|---|
| Repeat Off | Done |
| Repeat All | Done |
| Repeat One | Done |
| Cycle through modes with a single button | Done |
| Repeat mode persisted across restarts | Done |

### Queue

| Feature | Status |
|---|---|
| Queue-based playback | Done |
| Persistent queue via Room database | Done |
| Queue restoration after app restart | Done |
| Position tracking and restoration | Done |
| Current index tracking | Done |

### Search

| Feature | Status |
|---|---|
| Real-time local library search | Done |
| Search by song title | Done |
| Search by artist name | Done |
| Case-insensitive matching | Done |
| Result count display | Done |
| Empty state handling | Done |

### Download Manager

A controlled download queue for fetching music from supported media sources.

| Feature | Status |
|---|---|
| Direct audio URL downloads (MP3, M4A, FLAC, WAV, OGG, AAC, OPUS) | Done |
| YouTube single-video downloads via yt-dlp | Done |
| YouTube playlist support with automatic entry extraction | Done |
| Playlist deduplication | Done |
| Individual queue entries per playlist song | Done |
| Download progress tracking | Done |
| Cancel active downloads | Done |
| Cancel pending downloads | Done |
| Retry failed downloads | Done |
| Delete completed / failed / cancelled entries | Done |
| Controlled concurrency (max 1 active download) | Done |
| Automatic metadata extraction from downloaded files | Done |
| Task-isolated temporary files | Done |
| Duplicate download protection | Done |
| Downloads saved to selected music storage folder | Done |

Large playlists are queued sequentially instead of downloading everything simultaneously.

### Storage

| Feature | Status |
|---|---|
| Choose music folder via Android Storage Access Framework | Done |
| Internal storage support | Done |
| External SD card support | Done |
| Persistent folder permissions | Done |
| Library synchronization with selected storage | Done |
| Rescan library without restarting the app | Done |

### UI

| Feature | Status |
|---|---|
| Dark theme with Material 3 design | Done |
| 5-tab navigation (Home, Search, Library, Downloads, Settings) | Done |
| Full-screen player with album artwork | Done |
| Mini player with progress indicator | Done |
| Time-of-day greeting on home screen | Done |
| Sortable library with song count | Done |
| Download queue with status badges | Done |
| Responsive empty states | Done |

---

## Architecture

```text
com.pyracube.music/
  MainActivity.kt              Single-activity Compose entry point

  data/
    AppDatabase.kt             Room database (songs, downloads, queue)
    MusicRepository.kt         Library scanning and sync orchestration
    MusicScanner.kt            MediaStore and SAF folder scanning
    DownloadRepository.kt      Download task management
    DownloadWorker.kt          WorkManager background download execution
    DownloadQueueController.kt Concurrency control for active downloads
    PlaybackQueueRepository.kt Queue, shuffle, and repeat persistence

  player/
    PlayerManager.kt           Core playback logic and state management
    MusicPlaybackService.kt    MediaSession foreground service

  ui/
    theme/                     Color, typography, and Material 3 theme
    screens/                   All composable screens
    components/                Reusable UI components (MiniPlayer, BottomNav)
```

### Key Technologies

| Library | Purpose |
|---|---|
| Jetpack Compose + Material 3 | UI layer |
| Media3 (ExoPlayer) | Audio playback engine |
| Media3 Session | Background service and media controls |
| Room | Local database (songs, downloads, queue) |
| WorkManager | Background download scheduling |
| Coil 3 | Async image loading for album artwork |
| yt-dlp (via local AAR) | YouTube audio extraction |
| DocumentFile | Storage Access Framework helpers |

---

## Tech Stack

| Component | Version |
|---|---|
| Kotlin | 2.2.10 |
| Compose BOM | 2026.02.01 |
| Media3 | 1.8.0 |
| Room | 2.8.0 |
| WorkManager | 2.10.0 |
| Coil | 3.3.0 |
| Min SDK | 26 |
| Target SDK | 37 |

---

## Coming Soon

- Custom drag-and-drop song ordering
- Advanced playlist creation and management
- Improved queue management UI
- Player customization (themes, accent colors)
- Additional metadata support
- Light theme
- Audio equalizer
- Home screen widgets

---

## License

This project is private and not currently open source.
