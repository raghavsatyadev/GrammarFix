<div align="center">

<img src="docs/media/logo-512.png" width="112" alt="GrammarFix logo" />

# GrammarFix

**A private, offline writing assistant that checks and rewrites your text in any Android app — with on-device AI.**

No cloud server, no account, no subscription. Every fix is generated on your phone, so your messages, emails, and notes never leave your device.

[![Platform](https://img.shields.io/badge/Platform-Android%208%2B-0f766e?style=flat-square)](#get-started)
[![AI](https://img.shields.io/badge/AI-100%25%20Offline%20(Qwen3)-7c3aed?style=flat-square)](#what-it-does)
[![Privacy](https://img.shields.io/badge/Privacy-Zero%20Data%20Collected-16a34a?style=flat-square)](#what-it-does)
[![License: MIT](https://img.shields.io/badge/License-MIT-f59e0b?style=flat-square)](LICENSE)

[Download](../../releases) · [Architecture &amp; Development](docs/development.md)

</div>

<p align="center">
  <img src="docs/media/keep-demo.gif" width="290" alt="GrammarFix checking and fixing a note inside Google Keep">
</p>

---

## What It Does

<table>
  <tr>
    <td width="50%">
      <strong>✨ Works in Every App</strong><br>
      A small floating bubble appears while you type in WhatsApp, Gmail, Keep, or Chrome. Accept fixes one by one, tap <strong>Accept all</strong>, or undo anytime.
    </td>
    <td width="50%">
      <strong>🎨 One-Tap Rewrites &amp; Custom Tones</strong><br>
      Polish, shorten, expand, or shift tone (Friendly, Formal, Rephrase) — or write your own custom rewrite instructions.
    </td>
  </tr>
  <tr>
    <td>
      <strong>🧠 100% Offline AI Model</strong><br>
      Download the compact Qwen3 model once (~1.2 GB). Fast mode responds in ~2–5 seconds with zero network calls or analytics.
    </td>
    <td>
      <strong>📊 Private Writing Insights</strong><br>
      Tracks only counts and trends (words polished, fixes applied, 30-day progress). No sentence or word you type is ever saved.
    </td>
  </tr>
</table>

<p align="center">
  <img src="docs/screenshots/playground.png" width="23%" alt="Playground tab">
  <img src="docs/screenshots/tones.png" width="23%" alt="Tones tab">
  <img src="docs/screenshots/insights.png" width="23%" alt="Insights tab">
  <img src="docs/screenshots/setup.png" width="23%" alt="Guided setup tab">
</p>

---

## Get Started

1. Install the APK from **[Releases](../../releases)** (or [build from source](docs/development.md)).
2. Open **GrammarFix** and download the AI model in the **Model** tab.
3. Follow the guided **Setup** tab to grant *Display over other apps* and *Accessibility* permissions, then tap **Start assistant**.
4. Type in any app and tap the floating bubble to see suggestions or rewrite your text.

Want to test inside the app without the overlay? Use the built-in **Playground** tab (also available on iOS).

**Set up by an AI agent:** every setting lives in one JSON file that an agent can read or push over adb. See **[Settings for AI agents](docs/agent-settings.md)** and the published [settings schema](docs/settings.schema.json).

---

## For Developers

See **[Architecture &amp; Development Guide](docs/development.md)** for building from source (`llama.cpp` submodule), module structure, formatting, and screenshot tests.

---

## Support

<div align="center">

<a href="https://raghavsatyadev.github.io/donate/">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raghavsatyadev.github.io/donate/card-dark.png">
    <img src="https://raghavsatyadev.github.io/donate/card-light.png" width="720" alt="Support my work: scan the QR or copy the UPI ID satyadev@goaxb">
  </picture>
</a>

</div>

```text
satyadev@goaxb
```

<div align="center">

Outside India:

[![Sponsor on GitHub](https://img.shields.io/badge/Sponsor_on-GitHub-ea4aaa?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/raghavsatyadev)

</div>

## License

Licensed under the [MIT License](LICENSE).
