# Android sandbox validation

## Build and regression

Local Linux host with JDK 21, Java 17 compilation target, Gradle 8.13,
Android SDK Platform 35 and Build Tools 35.0.0. Commands:

```sh
./gradlew -Pandroid=true clean :core:test :game:compileJava :lwjgl3:installDist :android:assembleDebug
./gradlew -Pandroid=false :lwjgl3:installDist
```

Both Android and desktop builds completed locally; the final clean build ran all 50 tasks successfully. 53 JUnit tests, 0 failures,
0 errors, 0 skipped (8 new AI and session tests). The SDK is required only for
Android. The debug APK has ARM64, ARMv7 and x86_64 libraries; package and debug
signature inspection completed (APK Signature Scheme v2, zipalign -c -P 16 4).
APK size: 3,678,458 bytes. SHA-256:
`3ee276ef711ae0c05e7bf25e996c67c7991d58e43cfc46167191d8c288c5ce17`. No release signing or store submission.
Known build warnings: native configuration resolution during configuration,
and native library stripping skipped because an NDK was not installed.

## Visual interaction smoke

The actual LWJGL3 application was launched under Xvfb with software GL at
1100x700 and 1440x648 (20:9), then inspected visually. [Battle](mobile-preview.png)
and [Pause](mobile-pause.png) are genuine desktop screenshots, not Android
screenshots or mockups. Verified readable counts, non-overlapping HUD and
board; select base; drag cancellation; 25% selection and dispatch; AI dispatch;
pause and resume; restart (initial bases, counts, timer and default 50% restored).
Two screenshots taken while paused were pixel-identical. Desktop mouse events
exercise the same input controller but cannot certify real touchscreen behavior.

## Host CPU probe

Informational JVM test, 6,000 fixed ticks per case after warmup, running
`tools/CorePerfProbe.java` against compiled headless core. Times in ms:

| Groups | p50 | p95 | p99 | max |
|---:|---:|---:|---:|---:|
| 20 | 0.0019 | 0.0035 | 0.0053 | 1.3001 |
| 300 | 0.0035 | 0.0080 | 0.0814 | 1.1349 |

These host measurements are neither Android frame times nor a device benchmark.
Actual phone performance, thermal behavior, memory, accessibility/touch sizing,
Android lifecycle and cutout behavior, native 16 KiB runtime compatibility, and
balance require the device and playtest matrix in the product plan. An Android
emulator or phone was not available. The project is a debug sandbox, not a
production-ready mobile release. No sound or finished sprite art in this stage.
