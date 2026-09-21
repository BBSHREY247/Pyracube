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

## About

Pyracube is an Android music player that runs entirely on your device. No cloud, no subscriptions, no streaming dependencies. It scans your local storage, organizes your music, and plays it back with full queue and playback controls.

The core idea is ownership: you choose where your music lives, how it's organized, and how playback behaves.

---

## Music Library

Pyracube scans music from two sources: the standard Android MediaStore and any folder you select through the system file picker. This means it works with internal storage, external SD cards, and any mounted volume the system can access.

Every song is indexed with its title, artist, album, duration, and embedded artwork. The library stays in sync with your storage — when files are added or removed outside the app, a quick refresh reconciles everything without losing metadata.

Sorting is available by title, artist, or date added, in either direction. Your sort preference persists between sessions.

## Playback

Playback is handled by Media3 (ExoPlayer) through a foreground service, so music continues playing when you switch apps or lock your screen. Media session controls appear in the notification shade and on the lock screen.

The player supports smooth seeking through tap and drag gestures, displays album artwork during playback, and includes a mini player bar that stays visible across all screens.

## Smart Shuffle

Instead of picking songs at random, Pyracube uses a cycle-aware shuffle. When you enable shuffle, it generates a unique ordering of every song in the queue and plays through them in that order. No song repeats until the entire cycle is complete, at which point a new cycle is generated automatically.

Shuffle state — including which songs have already played and which remain — is persisted to the database. If you close the app and come back later, the shuffle continues exactly where you left off.

## Repeat

Three modes are available: Repeat Off, Repeat All, and Repeat One. Tapping the repeat button cycles through them. The selected mode is saved and restored across app restarts.

## Queue

The playback queue is stored in a local Room database. When you select a song, the full sorted list becomes the active queue. The app tracks the current position, saves playback progress every few seconds, and restores everything when you reopen the app — including the exact timestamp where you stopped.

## Search

A real-time search filters your entire library as you type. Results match against both song title and artist name, with case-insensitive matching. The result count updates live, and tapping a result starts playback immediately.

## Downloads

Pyracube includes a built-in download manager for fetching music from direct audio URLs and YouTube.

**Supported sources:**
- Direct audio links (MP3, M4A, FLAC, WAV, OGG, AAC, OPUS)
- Individual YouTube videos
- YouTube playlists (automatically detected and expanded)

Downloads run one at a time through a controlled queue. Each entry shows real-time progress, status, and any error messages. Failed downloads can be retried, pending downloads can be cancelled, and completed entries can be removed.

YouTube playlists are processed by extracting each video's audio stream via yt-dlp. Duplicate URLs are automatically filtered out before queuing. Metadata is extracted from each downloaded file and saved to the library.

## Storage

You choose where Pyracube looks for music. The folder picker uses Android's Storage Access Framework, which supports internal storage, SD cards, and network volumes. Permissions are persisted across reboots.

When the selected folder changes, the library rescan runs automatically.

## Interface

The app uses a five-tab layout: Home, Search, Library, Downloads, and Settings.

- **Home** shows a time-aware greeting and quick access to your library
- **Search** provides real-time filtering across your entire collection
- **Library** displays all songs with sorting and refresh controls
- **Downloads** manages the download queue with status tracking
- **Settings** handles storage configuration and app preferences

The entire interface is built with Jetpack Compose and Material 3, using a dark theme with a deep navy background and warm coral accents.

---

## Architecture

```
com.pyracube.music/
  MainActivity.kt                Single-activity Compose entry point

  data/
    AppDatabase.kt               Room database for songs, downloads, and queue
    MusicRepository.kt           Library scanning and sync orchestration
    MusicScanner.kt              MediaStore and SAF folder scanning
    DownloadRepository.kt        Download task management
    DownloadWorker.kt            WorkManager background download execution
    DownloadQueueController.kt   Concurrency control for active downloads
    PlaybackQueueRepository.kt   Queue, shuffle, and repeat persistence

  player/
    PlayerManager.kt             Core playback logic and state management
    MusicPlaybackService.kt      MediaSession foreground service

  ui/
    theme/                       Color, typography, and Material 3 theme
    screens/                     All composable screens
    components/                  Reusable UI components
```

## Tech Stack

| Library | Purpose |
|---|---|
| Jetpack Compose + Material 3 | UI |
| Media3 (ExoPlayer) | Audio playback |
| Media3 Session | Background service and media controls |
| Room | Local database |
| WorkManager | Background download scheduling |
| Coil 3 | Album artwork image loading |
| yt-dlp | YouTube audio extraction |

| Spec | Value |
|---|---|
| Language | Kotlin 2.2.10 |
| Compose BOM | 2026.02.01 |
| Min SDK | 26 |
| Target SDK | 37 |

---

## License

This project is private and not currently open source.
