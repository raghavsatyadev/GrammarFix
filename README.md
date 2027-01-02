<div align="center">

<img src="docs/media/logo-512.png" width="112" alt="GrammarFix logo" />

# GrammarFix

**Check and rewrite text in any Android app with an on-device Qwen3 1.7B model via llama.cpp.**

[![Release](https://img.shields.io/github/v/release/raghavsatyadev/GrammarFix?style=flat-square&color=1b6b46)](../../releases/latest)
[![Platform](https://img.shields.io/badge/Platform-Android%208%2B%20(arm64--v8a)-3b4cca?style=flat-square)](#install-and-setup)
[![License: MIT](https://img.shields.io/badge/License-MIT-d97706?style=flat-square)](LICENSE)

[Download](../../releases/latest) · [Architecture &amp; Development](docs/development.md)

</div>

<p align="center">
  <img src="docs/media/app-demo.gif" width="240" alt="GrammarFix tour across the Fix, Tones, Insights, Model, and Setup tabs" />
</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: light)" srcset="docs/screenshots/playground-light.png" />
    <img src="docs/screenshots/playground.png" width="19%" alt="Fix tab with text editor, Fix Grammar button, tone chips, and offline model banner" />
  </picture>
  <picture>
    <source media="(prefers-color-scheme: light)" srcset="docs/screenshots/tones-light.png" />
    <img src="docs/screenshots/tones.png" width="19%" alt="Tones tab with tone detection and built-in rewrite prompts" />
  </picture>
  <picture>
    <source media="(prefers-color-scheme: light)" srcset="docs/screenshots/insights-light.png" />
    <img src="docs/screenshots/insights.png" width="19%" alt="Insights tab with local 30-day activity counts" />
  </picture>
  <picture>
    <source media="(prefers-color-scheme: light)" srcset="docs/screenshots/model-light.png" />
    <img src="docs/screenshots/model.png" width="19%" alt="Model tab with Qwen3 1.7B download and Fast mode switch" />
  </picture>
  <picture>
    <source media="(prefers-color-scheme: light)" srcset="docs/screenshots/setup-light.png" />
    <img src="docs/screenshots/setup.png" width="19%" alt="Setup tab with permission checklist, assistant toggle, theme, and updates" />
  </picture>
</p>

---

## Install and Setup

On-device inference requires a **64-bit ARM (`arm64-v8a`) Android 8+ phone**. 32-bit ARM and x86/x86_64 emulators cannot run the model.

1. Download `GrammarFix-0.0.18-arm64-v8a.apk` (for almost all modern Android phones) from **[Releases](../../releases/latest)**. You can verify the file against `SHA256SUMS.txt` on the same release page.
2. Open **GrammarFix** and follow the 6-step setup guide. It checks free storage, downloads the Qwen3 1.7B model (~1.2 GB) over Wi-Fi, walks through the two required permissions, and lets you pick a default tone. You can replay the guide anytime from **Setup**.
3. Open **Setup**, grant *Display over other apps* and *Accessibility*, and tap **Start assistant**.
4. Type in any app (such as WhatsApp, Gmail, Keep, or Chrome) and tap the floating bubble to check grammar or rewrite text.

Tip: You can keep GrammarFix updated automatically alongside other GitHub-released apps with [ReleaseDeck](https://github.com/raghavsatyadev/ReleaseDeck).

---

## What It Does

- **Fix tab in every build:** Opens directly to an in-app editor with tone chips, a **Fix Grammar** button, inline diff, copy, and undo. Five tabs sit in a floating pill bar on phones (Fix, Tones, Insights, Model, Setup) and move to a side rail on screens `>= 600.dp` wide.
- **Floating assistant in other apps:** Shows a small bubble while you type. Accept changes one by one, accept all fixes at once, dismiss, undo the last edit, or drag the bubble to close.
- **Six built-in tones and custom prompts:** Switch between Polish, Rephrase, Shorten, Friendly, Formal, and Elaborate. Edit built-in prompts, save custom tones, or enter a one-off rewrite instruction.
- **Optional tone detection:** Read tone labels on demand from the overlay sheet or while typing (off by default because pause checks use battery and warm the phone). Prefix KV caching reuses opening prompt state.
- **Offline Qwen3 1.7B inference (`arm64-v8a`):** Downloads `ggml-org/Qwen3-1.7B-GGUF` (Q4_K_M, ~1.2 GB) once with pause/resume support via a foreground service. **Fast mode** skips `<think>` reasoning for tones that allow it (about 2-5 s on modern phones); turn it off when you want reasoning enabled. Generations can be aborted, and the model unloads after 1 minute when the app, assistant, and inference are idle (~1.4 GB freed).
- **Private Insights:** Counts words checked, fixes applied, clean-on-arrival rate, and diff types over the last 30 days. Only counts are saved, never your sentences.
- **Borealis Cobalt Light and Dark themes:** Dark and Light modes only, switched from the top-bar toggle or Setup with a circular reveal.
- **Platform status:** Android is the complete app. The Compose Multiplatform `jvm` target has no desktop executable yet, and `iosApp` has no on-device inference runtime yet.

---

## Privacy and Permissions

GrammarFix makes zero network calls for text checking or rewriting after the model file is downloaded, and collects no analytics or telemetry.

- **Encrypted local storage:** Tones, settings, and Insights counts live in an encrypted Room database (`grammarfix_encrypted.db`) protected by a key in the platform key store (Android Keystore, Windows DPAPI, macOS/iOS Keychain, Linux Secret Service). Older unencrypted databases migrate automatically. `allowBackup` is off and database/model/diagnostics files are excluded from cloud backup and device transfer.
- **Internet:** Used to download the Qwen3 1.7B model file from HuggingFace, and (in GitHub Release APKs only) to check GitHub Releases for app updates.
- **Display over other apps:** Draws the floating suggestion bubble above the app you are typing in.
- **Accessibility service:** Reads the active text box you tap and inserts only the corrections you accept.
- **Install unknown apps (GitHub APK only):** Used only when you install a GitHub Release update from inside the app. Play builds exclude both the self-updater and this permission.
- **Diagnostics and agent settings drop (optional, off by default):** If enabled, redacted crash logs stay strictly on-device until you preview and open a GitHub issue. The app exports `settings.current.json` only when requested via `settings-export.request` over `adb`.

---

## For Developers

<details>
<summary>Build from source &amp; developer notes</summary>

See the **[Architecture &amp; Development Guide](docs/development.md)** for the `llama.cpp` submodule, module layout, formatting, and screenshot tests.

```bash
git clone --recurse-submodules https://github.com/raghavsatyadev/GrammarFix.git
cd GrammarFix
./gradlew :androidCMP:installDevDebug
```

The **Fix** tab is the default home tab in every build. Debug builds (`DevDebug`) only add the expandable **Developer tools (Samples & RAM)** section inside it.

Every setting lives in a single JSON file readable and writable over `adb`. See **[Settings for AI agents](docs/agent-settings.md)** and the [settings schema](docs/settings.schema.json).

</details>

---

## Related Projects

- [JobFinder](https://github.com/raghavsatyadev/JobFinder): Local-AI job watcher where GrammarFix helps polish application answers on Android.
- [ReleaseDeck](https://github.com/raghavsatyadev/ReleaseDeck): Tracks and updates GitHub-released apps on Android and desktop.
- [AppKit](https://github.com/raghavsatyadev/AppKit): Shared Kotlin and Compose Multiplatform modules used by GrammarFix.

## Credits

Inference uses [llama.cpp](https://github.com/ggml-org/llama.cpp) (pinned submodule `b13642`) and [Qwen3 1.7B](https://huggingface.co/ggml-org/Qwen3-1.7B-GGUF). The Android `llama.cpp` CMake and JNI setup follows [kolama](https://github.com/rajumark/kolama) (Apache-2.0).

## Support

My apps and tools are free and open source. If one saves you time, you can support the work:

| India (UPI) | International (GitHub Sponsors) |
| :---: | :---: |
| <a href="https://raghavsatyadev.github.io/donate/"><img src="https://raghavsatyadev.github.io/donate/upi-qr.png" width="136" alt="UPI QR code for satyadev@goaxb" /></a><br />`satyadev@goaxb` · [Open donate page](https://raghavsatyadev.github.io/donate/) | [![Sponsor on GitHub](https://img.shields.io/badge/Sponsor_on_GitHub-raghavsatyadev-1b6b46?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/raghavsatyadev)<br />One-time or monthly via GitHub Sponsors |

## License

Licensed under the [MIT License](LICENSE).
