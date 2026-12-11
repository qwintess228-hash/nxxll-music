# Nxxll Music (Android, Kotlin, Jetpack Compose, Material 3)

- Local music via MediaStore (MP3, FLAC, WAV, AAC, M4A, OGG) with artwork.
- Full-length online streaming via the open Audius API (no 30s previews).
- Lyrics via LRCLIB (synced when available).
- Media3 ExoPlayer + MediaSessionService (notification, lock screen, Bluetooth).
- Room: playlists, history, favorites. Equalizer via android.media.audiofx.
- Dynamic color, light/dark/AMOLED, Palette colors on the player screen.

Build: push to GitHub; the workflow `.github/workflows/android.yml` runs `./gradlew assembleDebug`
and uploads the APK as an artifact. Locally: `gradle assembleDebug` (Gradle 8.9, JDK 17).
