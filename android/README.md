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

## Important scope

The current AI mode setting and local command engine are foundations, not a completed LLM integration. A cloud model adapter, local LLM runtime, model download/management, richer screen understanding, and device-level testing remain follow-up milestones. Speech recognition availability and whether it is genuinely offline depend on the Android device and installed recognition provider.

## Build

Open this directory in Android Studio, or use Gradle 8.9 with JDK 17:

```sh
gradle -p android assembleDebug
```

The GitHub Actions workflow builds a debug APK and publishes it as an artifact. Accessibility control requires the user to enable TEaG3sky explicitly in Android Settings. Microphone permission is requested only when starting voice input.
