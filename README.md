# GOAT Studio V4.2

**Powered by GOAT Audio Engine V4.2**

> *Your beat. Your voice. Your control. No mandatory subscriptions. Just music.* 🐐🍷

Repository: https://github.com/calvinclaria-app/GoatXr-Studio  
License: **Apache License 2.0** (see [`LICENSE`](LICENSE))

## Overview

GOAT Studio is a native Android (**Kotlin + Jetpack Compose + Material 3 + Room + Firebase AI Logic**) mobile music production and vocal alignment workstation combining modular AI workflows, a responsive FL Studio Mobile-inspired multitrack DAW, synthesized instruments, automatic FX presets, capability-aware stem separation, and full portable ZIP project backup — without mandatory subscriptions or artificial paywalls.

## Main Functionality (V4.2)

- **Responsive Multitrack DAW**:
  - **Landscape**: 3-column workstation — Left **Track Mixer**, Center **Playlist** timeline (waveform clips, MIDI pattern indicators, section markers, snap-to-grid, zoom, split/duplicate/nudge), Right **Instrument & FX Rack**.
  - **Portrait**: Switchable Playlist / Mixer / Rack / Piano Roll / Keys & Pads tabs for comfortable phone editing.
  - **Lower Editors**: Interactive **Piano Roll** (16-step MIDI grid), **Automation Editor** (`VOLUME`, `PAN`, `REVERB`, `BASS` curves), **Wave Editor** (waveform preview, gain, fade-in/out), and **Mixer**.
  - **Touch Keyboard & 8 Drum Pads**: Velocity, octave switch, synthesized audio preview, and live MIDI recording.
  - **Transport**: Play/Pause, Stop, Rewind, Loop, **Audible Metronome**, BPM control, position readout, and stereo VU meter.
- **Pop & EDM Style & Tempo Templates**:
  - Configurable **BPM ranges** (never rigid hardcoded values), groove/swing, drum/bass/synth guidance, vocal range, harmony arrangement, EQ, and FX chain presets.
  - Pop: *Malbora Kazım (Retro Sinematik)*, *Ariana Grande*, *Taylor Swift*, *Charli XCX*, *Fifth Harmony*.
  - EDM: *Pitbull*, *Justin Bieber*, *Sean Paul*.
  - Purely musical arrangement reference labels — no voice cloning or copyrighted samples.
- **Automatic FX Preset Library**:
  - 11 built-in real DSP packs (`Pop Vocal Clean`, `Female Vocal Air`, `Male Vocal Warmth`, `R&B Vocal Space`, `EDM Vocal Wide`, `Club Bass Punch`, `Deep Sub Bass`, `Hyperpop Saturation`, `Retro Tape`, `Cinematic Reverb`, `Mastering Starter`).
  - Smart non-destructive recommendation on import, custom preset saving/duplication (Room persisted), and reset-to-flat.
- **Capability-Aware 40-Stem Separation Hub**:
  - Full 40-stem taxonomy matrix displaying *actual* capabilities per engine.
  - Built-in **GOAT Local DSP** honestly generates **4 real stems** (`Vocals`, `Instrumental`, `Bass`, `Drums`) offline with preview, add-to-DAW, and share.
  - Adapter slots for `Demucs HT-6`, `MDX-Net HQ`, `BS-Roformer`, and external 40-stem APIs (no fake outputs!).
- **AI Model Hub & Provider Manager**:
  - 7-provider orchestration (`Local DSP`, `Google Gemini`, `ChatGPT/OpenAI`, `Suno MCP`, `ACE Music`, `Model A Local Slot`, `Model B External API`).
  - Honest `supportsAudioGeneration` capability labels (text LLMs never simulate vocal audio renders).
  - Auth Options A/B/C, **SHA-256** model weight integrity verification, hardware/storage check, and **zero-secret** copyable config snippets.
- **External Song References (YouTube & Spotify)**:
  - Stores metadata and official links strictly separate from local DAW audio files. Zero stream ripping, downloading, or DRM circumvention.
- **Region & Legal Availability**:
  - Turkish default (`tr`) + English (`en`) switch. User-selectable region with zero location permissions and no blocking based on nationality, language, or German locale.
- **Export & Full Project ZIP Backup**:
  - Lossless WAV (16/24-bit), RFC 9639 FLAC, and hardware AAC/M4A export.
  - Portable `GOAT_PROJECT_BACKUP.zip` preserving tracks, clips, MIDI notes, automation curves, custom FX presets, and external references — **zero API keys or secrets**.

## Architecture

- `com.example.core` — Localization (`TR`/`EN`), Malbora Kazım boot quotes, Firebase App Check init
- `com.example.domain` — Models, Style Templates, FX Preset Library, `AiProviderType` capabilities
- `com.example.data.local` — Room database (`version = 3` with non-destructive `MIGRATION_1_2` and `MIGRATION_2_3`)
- `com.example.audio` — DSP effects, WAV/FLAC/AAC codec, vocal alignment, `DrumAndKeyboardSynth`, `MultitrackEngine` (MIDI + automation + metronome)
- `com.example.ai` — 7-provider adapters, `StemSeparationCatalogue`, `ModelHubManager` (SHA-256 & region compliance)
- `com.example.ui` — Jetpack Compose Material 3 screens & modular `daw/` workstation panels

## Installation & Build

```bash
# Run unit & Robolectric acceptance tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`

GitHub Actions workflow (`.github/workflows/android-apk.yml`) runs tests and uploads the debug APK artifact automatically on pushes to `main` / `feature/goat-studio-v4.2` and pull requests. Release signing is strictly opt-in via protected GitHub Actions secrets.

## Model Provider Configuration

- **Google Gemini (Firebase AI Logic)**: No API key bundled; uses Firebase App Check. Text/blueprint/analysis only.
- **ChatGPT / OpenAI**: Configure your own official API key locally in *AI Models → Provider Manager*. (ChatGPT Plus ≠ API billing.)
- **Suno MCP / ACE Music**: Requires user-authorized credentials; paid requests require explicit in-app confirmation.
- **Security**: API keys are stored only in local app storage and are never exported to ZIP backups, snippets, or GitHub.

## Audio-Processing Limitations

- Android lacks a built-in native MP3 encoder; GOAT Studio exports genuine WAV (16/24-bit), RFC 9639 FLAC, and hardware M4A/AAC.
- Local stem separation produces 4 real DSP stems offline; neural/40-stem separation requires external compatible weights or authorized APIs.
- Third-party AI models and cloud APIs are governed by their own licenses and pricing — they are **not** Apache-2.0.

## License & Third-Party Attributions

- Application source code: **Apache License 2.0** (`LICENSE`).
- Jetpack Compose, AndroidX, Room, Material 3, Kotlin, OkHttp, Retrofit, Moshi, Firebase SDK: Apache License 2.0.
- Typography (Space Grotesk, Plus Jakarta Sans, JetBrains Mono): SIL Open Font License 1.1.
