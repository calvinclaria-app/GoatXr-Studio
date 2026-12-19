# Changelog — GOAT Studio

## V2.0 — Powered by GOAT Audio Engine V3

### Added
- **GOAT Audio Engine V3 Orchestration**: Modular registry supporting 7 providers (`Local AI / DSP`, `Google Gemini (Firebase AI Logic)`, `ChatGPT / OpenAI`, `Suno Official MCP`, `ACE Music`, `Model A Local Slot`, and `Model B Custom External API`) with live connection status indicators, cost tier badges, official documentation links, device compatibility check, output validation, and cancellable processing queue.
- **Transparent Paid API Approval Gate**: External billed API requests require explicit user approval before network execution.
- **Turkish Default Localization + English Switch**: Full Turkish (`tr`) default UI localization with instant English (`en`) switching in Settings → Interface Language.
- **Malbora Kazım Launch Screen**: Dark obsidian & gold cinematic boot screen with animated waveform visualizer, responsive portrait/landscape layout, tap-to-skip, and session-stable rotating original humorous sayings (explicitly disclaimed as original inspired lines, not film dialogue).
- **Instruments, Bass Enhancer, 7-Band Graphic EQ & Extended FX Rack**:
  - Real-time synthesized polyphonic/monophonic instrument (`Sine`, `Sawtooth`, `Square`, `Triangle`, ADSR, low-pass filter, LFO vibrato, sub-octave layer, presets, preview playback, and direct render to DAW track).
  - Bass Enhancer + Sub-Bass harmonic generator + Analog Saturation drive.
  - 7-Band Graphic EQ (`60 Hz` – `12 kHz`) with real-time bar curve visualization and presets (`Flat`, `Vocal Presence`, `Warm Bass`, `Club Punch`, `Airy Master`).
  - Extended DSP effects: Noise Gate / Reduction, Stereo Chorus, Ping-Pong Delay, Schroeder Reverb, Dynamics Compressor, and Mid/Side Stereo Width.
- **Audio Tools**:
  - Local DSP Stem Separation (`Vocals`, `Instrumental`, `Bass`, `Drums`) with one-tap Add to DAW & Share.
  - Batch Audio Format Converter (SAF multi-file picker, WAV 16/24-bit, RFC 9639 FLAC, Mono/Stereo, Sample Rate conversion) with honest lossy MP3→WAV quality disclosure.
- **Export & Full Project ZIP Backup**:
  - Added Stereo/Mono downmix, Peak/LUFS Loudness Normalization, and single-track stem export.
  - Unified Full Project ZIP Backup & Restore (`GOAT_PROJECT_BACKUP.zip` containing `project.json`, `audio/`, `vocals/`, `beats/`, `stems/`, `effects/`, `assets/`, `metadata/`) with Zip Slip path traversal protection, missing-file reporting, and strict exclusion of API keys/tokens/secrets.
- **DAW & Project Upgrades**:
  - Non-destructive Room DB migration `1 -> 2` preserving all V1.0 user data.
  - Project Rename dialog, Project Duplicate, Timeline Markers strip, Snap-to-Grid toggle, and Track grouping/routing readouts.
  - Expanded track types (`AI Vocal`, `Recorded Vocal`, `Bass`, `Synth`, `Drums`, `FX / Send`, `Imported Audio`).
- **About & Open Source Declaration**: Dedicated screen linking `https://github.com/calvinclaria-app/GoatXr-Studuo` with Apache License 2.0 app declaration, third-party dependency licenses, and separate model/API licensing notice.

### Known Honest Limitations
- Android does not ship a built-in native MP3 encoder. GOAT Studio exports true lossless WAV (16/24-bit), RFC 9639 FLAC, and hardware AAC/M4A without faking extensions.
- Local Stem Separation uses on-device DSP Mid/Side + multiband transient separation rather than bundled neural Demucs weights.
- Suno MCP (`https://api.suno.com/mcp`) and ACE Music (`https://acemusic.ai/api-docs/`) require user-provided authorized credentials; prompt export remains free.
