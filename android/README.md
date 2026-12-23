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
- **Medium tier:** keep core interaction local and lightweight; use a cloud model only after a provider adapter is implemented and the user configures it.
- **High tier:** an optional local model may be offered only when at least 2.5 GB of RAM is currently available and the device is not under power or thermal pressure.
- Device classification is a conservative gate, not a guarantee that a model will run smoothly.

## Optional local language model

The Android app now includes the LiteRT-LM Android runtime and a local chat screen.

1. Download a compatible `.litertlm` model separately. The current small-model starting point in Google's Android guidance is `litert-community/Qwen3-0.6B` (approximately 0.6 GB); check the model card, license and device requirements before downloading: https://huggingface.co/litert-community/Qwen3-0.6B
2. In TEaG3sky, choose **استيراد ملف نموذج .litertlm** and select the downloaded file using Android's document picker.
3. The app copies the model into its private app storage. The model is not bundled in the APK.
4. On devices that pass the conservative high-tier and free-memory gate, choose **فتح المساعد المحلي**. Model initialization and inference run on a background worker using the CPU backend.

The import flow accepts a model file selected by the user; it does not download hundreds of megabytes silently. The local chat sends prompts to the on-device runtime and does not send them to a server. The current local model screen is a chat proof of integration, not yet an AI-controlled accessibility executor. The cloud model adapter and voice-command routing through LLMs remain follow-up work.

## Toolchain

- Android Gradle Plugin: 8.7.3
- Kotlin Gradle Plugin: 2.4.21
- Gradle: 8.9
- LiteRT-LM Android: 0.20.0
- JDK: 17

The Kotlin upgrade is required by the Kotlin metadata carried by current LiteRT-LM Android artifacts. LiteRT-LM engine initialization and conversation work are kept on a single background executor; model files remain outside the APK.

## Build

Open this directory in Android Studio, or use Gradle 8.9 with JDK 17:

```sh
gradle -p android testDebugUnitTest
gradle -p android assembleDebug
```

The GitHub Actions workflow builds a debug APK and publishes it as an artifact. Accessibility control requires the user to enable TEaG3sky explicitly in Android Settings. Microphone permission is requested only when starting voice input. Speech recognition availability and whether it is genuinely offline depend on the Android device and installed recognition provider.

## Remaining verification

- CI compilation and unit tests for the LiteRT-LM integration.
- Import and inference test with a real `.litertlm` model on a compatible physical Android device.
- Cloud provider adapter with user-controlled endpoint/model/key and secure local secret storage.
- Safe LLM-to-command routing with strict allowlists and confirmation rules.
