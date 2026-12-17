# MoosicH - Kotlin Multiplatform Music Player

## Version 1 - Architecture

MoosicH is a Kotlin Multiplatform music player with native user interfaces:
- **Android**: Kotlin + Jetpack Compose + Material 3
- **iOS**: SwiftUI + AVFoundation (separate Xcode project)

## Development Environment

### Prerequisites (Linux)

- **Android SDK**: `/home/hashhpixel/Android/Sdk` (platform 35, build-tools 35.0.0)
- **JDK**: OpenJDK 21
- **Gradle**: Wrapper included (`gradlew`)
- **cmake, ninja**: Required for Kotlin/Native

### Build Commands

```bash
# From the repository root
cd /home/hashhpixel/Desktop/MoosicH

# Create Gradle wrapper (if not present)
./gradlew wrapper --gradle-version 8.2

# Build Android debug APK
./gradlew assembleDebug

# Install on device (if connected)
./gradlew installDebug

# Run unit tests
./gradlew testDebugUnitTest

# Run specific test suite
./gradlew :app:testDebugUnitTest --tests "com.moosich.player.data.mapper.TrackMapperTest"

# List available tasks
./gradlew :app:tasks
```

### Project Structure

```
MoosicH/
├── gradle/                    # Gradle wrapper and configuration
│   ├── libs.versions.toml     # Version catalog
│   └── wrapper/
│       └─ gradle-wrapper.properties
├── app/                       # Android application module
│   ├── src/
│   │   ├── main/
│   │   │   ├── AndroidManifest.xml
│   │   │   ├── java/com/moosich/player/  # Java/Kotlin source (empty for now)
│   │   │   └── res/                # Android resources
│   │   │   │   └── values/
│   │   │   │       └── strings.xml
│   │   │   └── mipmap-mdpi/        # Launcher icons
│   │   └── kotlin/                 # Kotlin source sets
│   │       ├── commonMain/         # Shared Kotlin code
│   │       ├── commonTest/         # Shared tests
│   │       └── androidMain/        # Android-specific code
│   ├── build.gradle.kts           # Android + KMP dependencies
│   └── src/main/AndroidManifest.xml
├── settings.gradle.kts          # Project includes
├── build.gradle.kts             # Root KMP configuration
├── gradle.properties            # Project properties
└── gradle/libs.versions.toml    # Dependency versions
```

### iOS Development

iOS builds require macOS with Xcode:
- Open `iosApp/MoosicH.xcodeproj` or `iosApp/MoosicH.xcworkspace`
- The Kotlin/Native framework is generated via `./gradlew iosXcFrameworkMetadata`
- SwiftUI screens bridge to shared Kotlin models via `expect/actual` interop

### Phase 1 Status

Foundation established:
- ✅ Gradle wrapper (8.2) configured
- ✅ Kotlin Multiplatform plugin configured
- ✅ Android application shell (assembleDebug succeeds)
- ✅ Shared domain models (Track, SkinConfig, PlaybackState, etc.)
- ✅ Repository interfaces (LibraryRepository, PlaybackRepository, etc.)
- ✅ PlaybackController contract
- ✅ App resources and Manifest
- ⏳ iOS Xcode project boundary setup
- ⏳ Kotlin/Native framework generation
- ⏳ Comprehensive test suite
- ⏳ README documentation

## Version 1 Scope

Shared business logic across platforms:
- Track, album, artist, genre models
- Playback state, queue, shuffle/repeat rules
- Skin configuration model
- Repository contracts
- Playback controller API

Platform-specific implementations:
- Android: MediaStore scanning, ExoPlayer, Compose UI
- iOS: AVFoundation, native library access, SwiftUI