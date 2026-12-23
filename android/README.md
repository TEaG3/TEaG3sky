# TEaG3sky Android

Native Android companion in `android/`. Desktop Electron sources and workflows are kept unchanged.

## Features

- Arabic RTL interface; Iraqi Arabic (`ar-IQ`), standard Arabic (`ar`) and Saudi Arabic (`ar-SA`) speech locale options.
- Android speech recognition with on-device recognition preferred when available. Actual offline availability depends on the device's installed recognition service.
- Deterministic Arabic/Iraqi command parser and accessibility controls for opening apps, typing into editable non-password fields, clicking a uniquely matched visible label, scrolling, Back, Home, Notifications and Recents.
- Sensitive purchase, payment, deletion and sending actions are not automated. Ambiguous/multiple UI matches are not clicked.
- No screenshots or screen contents are uploaded.

## Adaptive device profiles

The profile checks total/free RAM, app memory class, CPU cores, low-RAM flag, power-save mode and thermal pressure.

- **Low tier:** deterministic local Arabic commands; no large model initialization.
- **Medium tier:** core commands stay local; cloud model use is optional and user-configured.
- **High tier:** optional local LLM only when at least 2.5 GB RAM is currently available and power/thermal pressure is absent.
- The profile is a conservative gate, not a guarantee of model performance.

## Local AI

The Android companion includes the LiteRT-LM Android runtime and an optional local chat activity.

1. Obtain a compatible `.litertlm` model separately; the Qwen3-0.6B LiteRT community model is a small-model starting point (roughly 0.6 GB): https://huggingface.co/litert-community/Qwen3-0.6B
2. Use **استيراد ملف نموذج .litertlm** to select the file with Android's document picker.
3. The app copies it to private app storage. It is not bundled into the APK and is not silently downloaded.
4. On a device that passes the adaptive RAM/thermal gate, use **فتح المساعد المحلي**. Inference runs locally on CPU.

The local model chat is a conversational interface. It does not independently execute accessibility actions. Device suitability and model compatibility still require testing on a physical phone with the actual selected model.

## Cloud AI

The cloud screen supports OpenAI-compatible Chat Completions endpoints:

- Configure HTTPS endpoint, model name and API key in the app.
- The API key is encrypted with AES-GCM using an Android Keystore key; it is not embedded in the APK.
- Chat sends only the message the user enters. Screenshots and app-window contents are not sent.
- The voice command parser handles known Arabic commands locally. If it cannot understand a command and a cloud key is configured, the cloud model may map the spoken phrase to a strict allowlisted action.
- Every cloud-interpreted action is shown on a confirmation screen and requires an explicit user tap before execution.
- The allowlist excludes payment, purchase, deletion and message-sending actions. Existing click safeguards remain active.
- The provider must be trusted and configured by the user. Cloud service charges, quotas and provider data policies are controlled by that provider.

The default AI mode is **local first + cloud fallback**. Cloud fallback requires valid user-supplied provider settings. If no cloud provider is configured, local commands continue to work and unknown commands are rejected safely.

## Toolchain

- Android Gradle Plugin 8.7.3
- Kotlin Gradle Plugin 2.4.21
- Gradle 8.9
- JDK 17
- LiteRT-LM Android 0.20.0

## Build and verification

```sh
gradle -p android testDebugUnitTest
gradle -p android assembleDebug
```

GitHub Actions runs Android unit tests and builds/uploads a debug APK. CI proves compilation and automated tests only; it does not replace real-device tests for speech recognition, accessibility, model import or local inference.

## Remaining release gate

- Green Android and desktop CI on the final commit.
- Physical Android test of microphone, accessibility controls, model import and LiteRT-LM inference with a real compatible model.
- Verify cloud provider compatibility with the user's selected endpoint and model.
