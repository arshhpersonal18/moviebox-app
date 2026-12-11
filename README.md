# Moviebox (Android)

An open-source, ad-free Android streaming client built natively with **Kotlin** and **Jetpack Compose**. Browse the full TMDB catalogue, search films and series, save favourites locally, and stream through switchable embed engines — with no accounts and no subscriptions.

## Features

- **Native Kotlin & Jetpack Compose UI** — Edge-to-edge dark cinema theme (`#07080A` ink, `#00D2FF` cyan) with hidden status/action bars and tablet-friendly responsive grids.
- **Multi-Source Player** — In-app `WebView` with ad-popup blocking, third-party cookie support, mixed-content compatibility, landscape fullscreen lock, error recovery, and instant switching between 6 streaming engines (`VidLink HD`, `VidSrc.to`, `VidRift`, `EmbedWave`, `VidPrime`, `VidSrc.xyz`).
- **TMDB Catalogue & Caching** — Trending, Popular, Top-Rated, Genre discovery, full cast & similar titles, TV season/episode picker, and a 30-minute in-memory response cache + Coil image caching.
- **Local-Only Privacy** — Favourites, watch history, recent searches, and default server preference are stored locally in `SharedPreferences` with one-tap clearing in Settings.

## Requirements

- **Android**: 8.0 Oreo (API 26) or higher (phones & tablets)
- **JDK**: 17
- **Permissions**: `android.permission.INTERNET` only

## Build from Source

```bash
git clone https://github.com/arshhpersonal18/moviebox-app.git
cd moviebox-app
./gradlew assembleDebug assembleRelease
```

The built APKs will be output to:
- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`

## Tech Stack

- Kotlin 2.0.21 · Jetpack Compose BOM 2024.10.01 · Material 3
- Coil Compose 2.7.0
- Android WebView + `WindowInsetsControllerCompat`
- TMDB REST API v3

## Disclaimer

This product uses the TMDB API but is not endorsed or certified by TMDB. Playback is provided via third-party embed providers; Moviebox does not host any video files.

## Author

Built by **Arshit Gautam** ([@arshhispro](https://www.instagram.com/arshhispro/) · [arshit-gautam.de5.net](https://arshit-gautam.de5.net)).
