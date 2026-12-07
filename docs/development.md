# GrammarFix — Architecture & Development Guide

Technical details for building, testing, and contributing to GrammarFix.

---

## Building from Source

Requirements: Android Studio (latest stable), JDK 21, Android NDK (installed automatically by Gradle), and an Android 8.0+ device with ~2 GB free (a physical device is strongly recommended; local LLM inference is slow on emulators).

```bash
git clone --recurse-submodules https://github.com/raghavsatyadev/GrammarFix.git
cd GrammarFix
./gradlew :androidCMP:installDebug      # Windows: .\gradlew.bat :androidCMP:installDebug
```

The first build compiles `llama.cpp` for Android (`arm64-v8a`) and takes several minutes.

---

## Architecture

```text
+--------------------------------------------------------------------------+
|                         composeApp (commonMain)                          |
|  GrammarEngine      on-device LLM corrections (Qwen3 GGUF via llama.cpp)  |
|  SuggestionOverlay  floating pill, suggestion cards, rewrite panel        |
|  GrammarFixApp      Model / Insights / Playground / Tones / Setup tabs    |
|  Room database      tones and privacy-safe correction counts             |
+--------------------------------------------------------------------------+
                 |                                     |
                 v                                     v
+------------------------------------+   +------------------------------+
| androidCMP + llamaAndroid          |   | iosApp                       |
|  GrammarAccessibilityService       |   |  Native host, in-app Compose |
|  FloatingWidgetService (overlay)   |   |  UI and engine               |
|  ACTION_SET_TEXT to apply fixes    |   |                              |
|  llama.cpp JNI (submodule, pinned) |   |                              |
+------------------------------------+   +------------------------------+
```

- **Reading text:** `GrammarAccessibilityService` listens for focus and text-changed events in other apps and sends the active field's text to the local engine.
- **Showing fixes:** `FloatingWidgetService` runs as a foreground service drawing the floating pill via `TYPE_APPLICATION_OVERLAY`.
- **Applying fixes:** Accepted edits are written back via `AccessibilityNodeInfo.ACTION_SET_TEXT`.
- **iOS note:** iOS restricts system-wide overlays and reading other apps' text fields, so the floating bubble is Android-only. On iOS the shared Compose UI and Playground run inside the app; a custom keyboard extension (`UIInputViewController`) is the path to system-wide suggestions later.

---

## Development Workflow

- **Format Kotlin:** `bash scripts/ci-local.sh --fix` (uses the exact pinned `ktfmt` version CI expects).
- **Local CI check:** `bash scripts/ci-local.sh` (ktfmt check + compile).
- **Screenshot tests:** `./gradlew :androidCMP:validateDevDebugScreenshotTest`.
- **Git hooks:** `git config core.hooksPath .githooks` blocks commits with unformatted Kotlin.
- **IDE imports:** Enable *EditorConfig support* (Settings → Editor → Code Style) so *Optimize Imports* matches `ktfmt`.
- **Coding agents:** Read [AGENTS.md](../AGENTS.md) before making changes.
