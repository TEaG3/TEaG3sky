# TEaG3sky Android

This is a native Android companion kept in the `android/` directory. The desktop Electron application remains in its existing paths and is not modified by this Android work.

## Current foundation

- Kotlin Android app, Arabic RTL interface.
- Voice recognition using Android's on-device recognizer when available, with system recognition fallback; selectable Iraqi Arabic (`ar-IQ`), Arabic (`ar`) and Saudi Arabic (`ar-SA`) locale preferences.
- Arabic command phrase support follows the upstream Opensky Arabic phrasebook, with additional Iraqi colloquial variants in the Android parser.
- Local deterministic Arabic command parser with common Iraqi variants.
- Accessibility actions: launch known apps, type into an editable non-password field, uniquely match and click a visible label, scroll, Back, Home, Notifications and Recents.
- Sensitive payment, purchase, deletion and sending actions are not automated.
- No screenshots or screen content are uploaded. No API key is bundled.

## Adaptive device support

At startup, Android measures total/free RAM, app memory class, CPU core count, low-RAM status, power-save mode and thermal pressure. It classifies the device into low, medium or high tiers.

- **Low tier:** keep the app lightweight; use deterministic local Arabic commands and avoid loading a large language model.
- **Medium tier:** keep core interaction local and lightweight; use a cloud model only after the user configures and enables a provider.
- **High tier:** an optional local model may be offered only when at least 2.5 GB of RAM is currently available and the device is not under power or thermal pressure.
- Model files must remain optional downloads/imports outside the APK. Device classification is a conservative gate, not a guarantee that a model will run smoothly.

The current profile detector and its unit tests are implemented. The LLM inference runtime, cloud provider adapter, model manager/download flow and physical-device performance tests are not yet complete. The local LLM choice is deliberately gated: the current Android project uses Kotlin 2.0.21, while the current LiteRT-LM Android integration guidance requires newer Kotlin metadata/compiler support. The runtime dependency should only be added together with a compatible Kotlin/Gradle upgrade and a verified CI build.

Speech recognition availability and whether it is genuinely offline depend on the Android device and installed recognition provider.

## Build

Open this directory in Android Studio, or use Gradle 8.9 with JDK 17:

```sh
gradle -p android testDebugUnitTest
gradle -p android assembleDebug
```

The GitHub Actions workflow builds a debug APK and publishes it as an artifact. Accessibility control requires the user to enable TEaG3sky explicitly in Android Settings. Microphone permission is requested only when starting voice input.
