# Changelog — GOAT Studio

Repository: https://github.com/calvinclaria-app/GoatXr-Studio

## V4.2 — GOAT Audio Engine V4.2

### Added
- **FL Studio Mobile-Inspired Responsive DAW**:
  - Landscape 3-column workstation (**Track Mixer**, **Playlist**, **Instrument & FX Rack**), Portrait switchable tabs (`Playlist`, `Mixer`, `Rack`, `Piano Roll`, `Keys & Pads`).
  - Lower editor modes: **Piano Roll** (16-step MIDI note grid), **Automation Editor** (`VOLUME`, `PAN`, `REVERB`, `BASS` curve canvas), **Wave Editor** (waveform display, gain, fade-in/out), and **Mixer**.
  - **Touch Keyboard & 8-Pad Drum Kit**: velocity, octave switch, real synthesized preview, and live MIDI recording into tracks.
  - **Upgraded Transport**: Play/Pause, Stop, Rewind, Loop, **audible Metronome click**, BPM control, position readout, and stereo VU meter.
- **Pop & EDM Style & Tempo Templates**:
  - Pop: *Malbora Kazım (Retro Sinematik)*, *Ariana Grande*, *Taylor Swift*, *Charli XCX*, *Fifth Harmony*.
  - EDM: *Pitbull*, *Justin Bieber*, *Sean Paul*.
  - Configurable BPM ranges, swing, drum/bass/synth guidance, vocal range, harmonies, EQ, and FX chain (strictly arrangement guidance; no voice cloning).
- **Automatic FX Preset Library**: 11 real DSP preset packs with non-destructive auto-recommendation, custom preset persistence (Room), duplication, and reset-to-flat.
- **Capability-Aware 40-Stem Separation Hub**: Full 40-stem category matrix with honest per-model capability flags (`GOAT Local DSP 4-Stem`, `Demucs HT-6`, `MDX-Net HQ`, `BS-Roformer`, `External 40-Stem API`) and stem preview playback.
- **Model Hub & Zero-Secret Config Snippets**: Open-weight model catalogue, hardware/storage check, real **SHA-256** verification (`MessageDigest`), model removal, and secret-free provider setup snippets.
- **External Song References (YouTube & Spotify)**: Separate metadata & official link manager with strict no-ripping / no-DRM-bypass policy and local SAF audio import.
- **Region & Legal Availability Settings**: User-selectable country/region with zero location permissions and explicit guarantee never to block on nationality, language, or German locale.
- **Non-Destructive Room Migration `2 -> 3`**: Added `midi_notes`, `automation_points`, `custom_fx_presets`, `local_models`, and `external_references` while preserving all existing V1/V2 user data.
- **Extended ZIP Backup v3**: Archives MIDI notes, automation points, custom FX presets, and external references alongside tracks, clips, and audio (zero secrets).
- **CI/CD & Open Source**: Added canonical Apache-2.0 `LICENSE`, comprehensive `README.md`, and `.github/workflows/android-apk.yml`.

### Fixed
- Corrected repository URL from `GoatXr-Studuo` to `https://github.com/calvinclaria-app/GoatXr-Studio` in `AboutOpenSourceScreen` and `CHANGELOG.md`.
- Added explicit `supportsAudioGeneration` honesty indicators to prevent text-only LLM providers from implying vocal audio rendering.

---

## V2.0 — Powered by GOAT Audio Engine V3

### Added
- **GOAT Audio Engine V3 Orchestration**: Modular 7-provider registry with connection badges, cost tiers, docs links, device compatibility check, output validation, and cancellable processing queue.
- **Transparent Paid API Approval Gate**, **Turkish default + English switch**, **Malbora Kazım launch screen**, **Synth/Bass/7-band EQ/FX Rack**, **Local 4-stem separation & batch format converter**, and **Portable ZIP backup/restore**.
