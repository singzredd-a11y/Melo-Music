# Melo – native offline music player (Kotlin + Jetpack Compose)

iOS-inspired music player for Android: liquid-glass floating bars, spring physics everywhere,
Material You colors extracted from the artwork, HD equalizer, tag editor and gesture-first UI.
Plays the music already stored on the device – no internet needed.

**Stack:** Kotlin 2.1 · Jetpack Compose (BOM 2025.06.01) · Material 3 · Media3 ExoPlayer + MediaSession ·
Material Color Utilities (HCT) · AGP 8.13 / Gradle 8.14 · minSdk 26 · compileSdk/targetSdk 36 · JDK 17+.
No third-party UI libraries and no API keys.

## Build
* **Android Studio / Google AI Studio import:** open the project folder (or import the GitHub repo) → let Gradle sync → Run ▶.
* **Command line:** `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`
* **No local setup:** push to GitHub → Actions → *Build Melo APK* → download artifact `melo-debug-apk`.

On first launch grant "Music and audio" (and notifications on Android 13+).

## Features → code map
| Feature | Where |
|---|---|
| Offline/local device music (MediaStore scan) | `data/MusicRepository.kt`, permission flow in `ui/MeloApp.kt` |
| Accurate Material You colors from artwork (Celebi quantizer → Score → HCT → TonalSpot) | `ui/theme/PaletteEngine.kt`, animated in `ui/theme/Theme.kt`, seed set in `PlayerViewModel.updateSeed` |
| Dark / light / system theme | `ThemeMode` in `PlayerViewModel.kt`, Settings screen |
| Plus Jakarta Sans | `res/font/*.ttf`, `ui/theme/Theme.kt` |
| Floating liquid-glass bottom nav + separate search orb (morph) | `ui/components/Dock.kt`, `ui/components/Glass.kt` |
| Elastic nav lens, icon fill/pop switching | `Dock.kt` (`NavPill`, `TabItem`) |
| Spring-morph context menus | `SpringMenu` in `ui/components/Common.kt` |
| Mini player + full Now Playing sheet (drag, swipe, spring) | `MiniPlayer.kt`, `NowPlaying.kt`, sheet state in `MeloApp.kt` |
| Apple-style playback buttons & icons | `res/drawable/ic_*.xml` (vector), `NowPlaying.kt` |
| Home: Recently Added carousel · Jump Back In · Made for You | `ui/screens/Screens.kt` (`HomeScreen`), mixes in `PlayerViewModel.mixes` |
| Library: Songs / Albums / album detail | `LibraryScreen` |
| Rounded artwork cards | `ui/components/Cards.kt` |
| HD equalizer (10-point presets mapped to device bands, bass boost, loudness) | `playback/AudioFx.kt`, `ui/screens/EqScreen.kt` |
| Tag editor + custom cover | `ui/components/TagEditor.kt`, `data/Stores.kt` |
| Gestures | art swipe/tap, drag-to-dismiss sheet, mini-player swipes, long-press menus, drag across nav bar, band sliders |
| Background playback, lock-screen & notification controls | `playback/PlaybackService.kt` (Media3) |

## Notes
* Liquid glass uses a Compose `GraphicsLayer` backdrop + `RenderEffect` blur (real blur on Android 12+/API 31+;
  older devices get a more opaque tint). Blur is intentionally light so the bars stay clear, not milky.
* Tag edits and custom covers are stored inside the app (original audio files are never modified).
* The equalizer uses Android's system `Equalizer` (band count depends on the device, usually 5) – presets are
  resampled onto the available bands.
* If Gradle reports a restricted-API lint warning for `com.google.android.material.color.utilities` it is harmless
  (lint is configured not to abort).
