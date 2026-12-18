<div align="center">

<img src="docs/media/logo-512.png" width="112" alt="GrammarFix logo" />

# GrammarFix

**Check and rewrite your writing in any Android app using a local language model that runs offline on your phone.**

[![Platform](https://img.shields.io/badge/Platform-Android%208%2B-1b6b46?style=flat-square)](#install-and-setup)
[![Model](https://img.shields.io/badge/Offline%20Model-Qwen3%20(1.2%20GB)-3b4cca?style=flat-square)](#what-it-does)
[![License: MIT](https://img.shields.io/badge/License-MIT-d97706?style=flat-square)](LICENSE)

[Download](../../releases) · [Architecture &amp; Development](docs/development.md)

</div>

<p align="center">
  <img src="docs/media/keep-demo.gif" width="290" alt="GrammarFix checking and fixing a note inside Google Keep" />
</p>

<p align="center">
  <img src="docs/screenshots/playground.png" width="23%" alt="Fix Grammar home tab with tone chips and offline model prompt" />
  <img src="docs/screenshots/tones.png" width="23%" alt="Tones tab with tone detection and built-in rewrite prompts" />
  <img src="docs/screenshots/insights.png" width="23%" alt="Insights tab with 30-day writing activity and clean-on-arrival score" />
  <img src="docs/screenshots/setup.png" width="23%" alt="Setup tab with 3-step assistant checklist" />
</p>

---

## What It Does

- **Floating assistant in any app:** A small bubble appears while you type in WhatsApp, Gmail, Keep, or Chrome. Review changes one by one, accept all fixes at once, or undo the last edit.
- **Focused Fix Grammar home and setup guide:** The first-run guide shows what the app does, then downloads the offline model, asks for the two permissions the floating assistant needs, and lets you try a sentence and pick your default tone. It can be re-run anytime from Setup. The main **Fix** tab lets you check or rewrite pasted sentences directly without leaving the app.
- **One-tap rewrites, custom tones, and tone detection:** Switch between Polish, Rephrase, Shorten, Friendly, Formal, and Elaborate, or save your own rewrite prompts. Optionally detect the tone of your draft on demand or after pauses while typing.
- **Runs offline on your phone:** Download the Qwen3 1.7B model once (about 1.2 GB). Fast mode skips the reasoning step and answers in about 2-5 seconds; switch to Deep mode when you want reasoning enabled.
- **Local activity counts:** The Insights tab counts words checked, fixes applied, and clean-on-arrival rate over the last 30 days without saving any sentence you type.
- **Light/Dark expressive theme:** A sun/moon button on the main screen switches between Light and Dark with a circular reveal and keeps the Android splash screen in sync.

---

## Install and Setup

1. Download and install the APK from **[Releases](../../releases)**.
2. Open **GrammarFix**, and follow the setup guide. It downloads the 1.2 GB Qwen3 offline model over Wi-Fi.
3. Open the **Setup** tab, grant *Display over other apps* and *Accessibility* permissions, and start the floating assistant.
4. Type in any app and tap the floating bubble to apply grammar fixes or rewrite your text.

---

## Privacy and Permissions

GrammarFix makes zero network calls after downloading the model file and collects no analytics or telemetry. Everything you type stays on your device.

- **Internet:** Used once to download the offline model file in the Model tab, and (in GitHub Release APKs only) to check GitHub Releases when you check for updates.
- **Display over other apps:** Draws the small suggestion bubble on top of the app you are typing in.
- **Accessibility service:** Reads the text box you tap and inserts the corrections you accept.
- **Install unknown apps (GitHub APK only):** Used only when you choose to install a GitHub Release update in-app. Play Store builds exclude both the self-updater and this permission.
- **Local crash and diagnostic logs (optional, off by default):** If enabled in Setup, redacted crash traces are saved strictly on-device and are only shared when you preview and open a GitHub issue.

---

## For Developers

<details>
<summary>Build from source &amp; developer notes</summary>

See the **[Architecture &amp; Development Guide](docs/development.md)** for building from source (`llama.cpp` submodule), module layout, formatting, and screenshot tests.

Debug builds also include an in-app **Playground** tab (shared with iOS) for testing sentences and checking token speed without the overlay.

Every app setting lives in a single JSON file that an automated script or AI agent can read or push over `adb`. See **[Settings for AI agents](docs/agent-settings.md)** and the [settings schema](docs/settings.schema.json).

</details>

---

## Support

My apps and tools are free and open source. If one saves you time, you can support the work:

| India (UPI) | International (GitHub Sponsors) |
| :---: | :---: |
| <a href="https://raghavsatyadev.github.io/donate/"><img src="https://raghavsatyadev.github.io/donate/upi-qr.png" width="136" alt="UPI QR code for satyadev@goaxb" /></a><br />`satyadev@goaxb` · [Open donate page](https://raghavsatyadev.github.io/donate/) | [![Sponsor on GitHub](https://img.shields.io/badge/Sponsor_on_GitHub-raghavsatyadev-1b6b46?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/raghavsatyadev)<br />One-time or monthly via GitHub Sponsors |

## License

Licensed under the [MIT License](LICENSE).
