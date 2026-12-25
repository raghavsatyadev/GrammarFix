# GrammarFix: Architecture and Development Guide

Technical details for building, testing, and contributing to GrammarFix.

---

## Building from Source

Requirements: Android Studio (latest stable), JDK 21 (Eclipse Temurin 21 pinned via `gradle/gradle-daemon-jvm.properties`), Android NDK `31.0.16996043` and CMake `4.4.5` (installed automatically by Gradle), and an Android 8.0+ `arm64-v8a` device with at least 2 GB free for the model download and runtime.

```bash
git clone --recurse-submodules https://github.com/raghavsatyadev/GrammarFix.git
cd GrammarFix
./gradlew :androidCMP:installDevDebug      # Windows: .\gradlew.bat :androidCMP:installDevDebug
```

The first build compiles `llama.cpp` (submodule pinned to `b13642`) for Android (`arm64-v8a`) and takes several minutes. `llamaAndroid` builds `arm64-v8a` only, so x86/x86_64 emulators can inspect the UI in `DevDebug` or `GitNonMinifiedRelease` but cannot run on-device inference (`LlamaNative.init()` throws an error on non-arm64 ABIs).

Build flavors in `:androidCMP`:
- `DevDebug` (`io.github.raghavsatyadev.grammarfix.debug`): development build with the expandable **Developer tools (Samples & RAM)** section on the Fix tab and self-update enabled.
- `GitRelease` (`io.github.raghavsatyadev.grammarfix`): GitHub Releases APK with the self-updater enabled (`arm64-v8a` split).
- `ProdRelease` (`io.github.raghavsatyadev.grammarfix`): Play build with the self-updater and install-packages permission excluded.

---

## Architecture

```text
+--------------------------------------------------------------------------+
|                         composeApp (commonMain)                          |
|  GrammarEngine      on-device LLM corrections (Qwen3 GGUF via llama.cpp)  |
|  SuggestionOverlay  floating pill, suggestion cards, rewrite panel        |
|  GrammarFixApp      Fix / Tones / Insights / Model / Setup tabs           |
|  Room 3 database    encrypted tones and privacy-safe correction counts    |
+--------------------------------------------------------------------------+
                 |                                     |
                 v                                     v
+------------------------------------+   +------------------------------+
| androidCMP + llamaAndroid          |   | iosApp                       |
|  GrammarAccessibilityService       |   |  Native host, in-app Compose |
|  FloatingWidgetService (overlay)   |   |  UI only (no LLM runtime)    |
|  ACTION_SET_TEXT to apply fixes    |   |                              |
|  llama.cpp JNI (arm64-v8a, b13642) |   |                              |
+------------------------------------+   +------------------------------+
```

- **Reading text:** `GrammarAccessibilityService` listens for focus and text-changed events in other apps and sends the active field's text to the local engine.
- **Showing fixes:** `FloatingWidgetService` runs as a foreground service drawing the floating pill via `TYPE_APPLICATION_OVERLAY`.
- **Applying fixes:** Accepted edits are written back via `AccessibilityNodeInfo.ACTION_SET_TEXT`.
- **Storage:** `EncryptedDatabaseDriver` stores tones and Insights counts in `grammarfix_encrypted.db` with an Android Keystore key, migrating legacy `grammarfix.db` automatically.
- **Idle unload:** `IdleModelUnloader` releases the loaded model (~1.4 GB native memory) after 1 minute when the app, assistant, and inference are idle.
- **Non-Android targets:** `jvmMain` has no runnable desktop entry point (`fun main()`) yet, and both `LlmDriver.jvm.kt` and `LlmDriver.ios.kt` throw `UnsupportedOperationException`. On iOS, system-wide overlays and reading other apps' fields are restricted, so a keyboard extension (`UIInputViewController`) would be the path to system-wide suggestions.

---

## Development Workflow

- **Format Kotlin:** `bash scripts/ci-local.sh --fix` (uses the exact pinned `ktfmt` version CI expects).
- **Local CI check:** `bash scripts/ci-local.sh` (ktfmt check + compile).
- **Screenshot tests:** `./gradlew :androidCMP:validateScreenshotTest` (Compose preview tests on `DevDebug`).
- **Git hooks:** `git config core.hooksPath .githooks` blocks commits with unformatted Kotlin.
- **IDE imports:** Enable *EditorConfig support* (Settings > Editor > Code Style) so *Optimize Imports* matches `ktfmt`.
- **Coding agents:** Read [AGENTS.md](../AGENTS.md) before making changes.
