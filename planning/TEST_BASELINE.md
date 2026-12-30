# Goal 00B · verified baseline

Recorded 2026-12-28 at `6e1f94a6fab8abcf5b1ecf803d424d4885b645fa`. Historical results only. No app, dependency or tracked configuration changes. Commands below omit log redirection. Recheck device identity and safety before any future run.

## Environment and discovery

```bash
git status -sb
java -version
javac -version
ls /usr/lib/jvm
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
ls "$ANDROID_HOME"/{platforms,build-tools,system-images}
./gradlew --version
./gradlew :app:tasks --all --console=plain
adb devices -l
emulator -list-avds
emulator -accel-check
```

Shell Java was 21.0.13.1. Gradle 8.2 ran with OpenJDK 17.0.21.1. SDK at `~/Android/Sdk` via ANDROID_HOME and ANDROID_SDK_ROOT, no local.properties required. Platforms 33–35, Build Tools 34.0.0 and 35.0.0, API 34 default x86_64 image and usable KVM. Debug and release variants discovered. No configured AVD or connected device initially.

## Build and local verification

```bash
./gradlew :app:assembleDebug --console=plain
./gradlew :app:testDebugUnitTest --console=plain
./gradlew :app:lintDebug --console=plain
./gradlew :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain
./gradlew :app:assembleDebugAndroidTest --max-workers=2 --console=plain
```

| Run | Outcome |
|---|---|
| Initial debug and unit tasks | Both successful in 1 s each, outputs up to date |
| Forced debug assembly and JVM tests | 44 tasks executed in 2 min 55 s combined. Debug APK at `app/build/outputs/apk/debug/app-debug.apk` measured 19,314,244 bytes (18.42 MiB) |
| Debug lint | 1 min 56 s, 0 errors, 16 warnings |
| Instrumentation APK assembly | 3 s, 43 of 44 tasks up to date |

The forced run overlapped lint. Concurrent emulator work caused swapping on the 7.6 GiB host. The AVD was stopped and restarted with 1536 MiB. Prefer sequential checks. Timings are observations, not isolated performance benchmarks.

## Instrumentation on disposable data only

A fresh Pixel 5 profile named MoosicH00B was created with avdmanager under a temporary ANDROID_AVD_HOME. The following records the restart and direct execution on Android 14 (API 34). A physical phone appeared during the session. The device guard prevented `:app:connectedDebugAndroidTest` from running. Only the verified disposable emulator received APKs. Serial numbers can be reused. Never assume a previous serial still identifies a safe target.

```bash
emulator -avd MoosicH00B -port 5580 -memory 1536 -no-window -no-audio -no-snapshot -gpu swiftshader_indirect -no-boot-anim
# In a separate shell, verify the disposable AVD and empty package list before installation.
adb devices -l
adb -s emulator-5580 emu avd name
adb -s emulator-5580 shell 'getprop ro.build.version.sdk; pm list packages com.moosich.player'
adb -s emulator-5580 install -t app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5580 install -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5580 shell am instrument -w com.moosich.player.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5580 emu kill
git status -sb -uall
```

Both installs succeeded. AndroidJUnitRunner reported three passes in 22.634 s. The emulator was shut down. Git remained clean.

## Test inventory

| Source set | Classes | Passed | Failed | Skipped |
|---|---:|---:|---:|---:|
| Plain JVM | 15 | 107 | 0 | 0 |
| Robolectric | 5 | 8 | 0 | 0 |
| Instrumentation | 3 | 3 | 0 | 0 |
| Total | 23 | 118 | 0 | 0 |

- `app/src/test/kotlin/com/moosich/player/` covers library, playback, controls, palette, lyrics, audio, backup, Studio and skin compatibility. Robolectric suites are LaunchTest, CollectionPersistenceTest, AudioDrainTest, MediaSessionMappingTest and SkinRepositoryTest. Counts came from `app/build/test-results/testDebugUnitTest/*.xml`.
- `app/src/androidTest/kotlin/com/moosich/player/` contains NavigationTest, PlaybackSessionTest and StudioPreviewTest. Direct runner output supplied the device count.

## Limits and known issues

No compilation or test failures. `app/build/reports/lint-results-debug.xml` reported 10 GradleDependency, 3 UnusedAttribute (widget), 1 OldTargetApi, 1 DataExtractionRules and 1 ObsoleteLintCustomCheck. Compose Runtime's RuntimeIssueRegistry referenced incompatible lint APIs, so those checks were skipped.

Release builds, signing and release lint were outside scope. No authorized physical device tests or additional emulator API levels were available. Hardware GPU, frame time, bitmap memory, large-library load, battery, thermal behavior and full accessibility were not measured. Passing tests do not establish these properties.
