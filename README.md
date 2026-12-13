<div align="center">

<img src="docs/social-preview.png" alt="BOUNZE! Android Music Workstation" width="100%" />

# BOUNZE!

**A Neo-Brutalist Android music, video, 4-stem karaoke, synced lyrics, live radio, and live TV player with real-time DSP, an edge-to-edge 3D world broadcast globe, Open Aux listening rooms, Ricochet P2P transfers, Bounceback stories, 36 live home widgets, and 16 custom app icons.**

Created by **Matthew Corpuz**

[![Latest Release](https://img.shields.io/github/v/release/minjeuuu/BOUNZE?style=for-the-badge&color=CCFF00&labelColor=0B0B0F&logo=android&logoColor=CCFF00)](https://github.com/minjeuuu/BOUNZE/releases/latest)
[![Android](https://img.shields.io/badge/ANDROID-8.0%2B-FF5C93?style=for-the-badge&labelColor=0B0B0F&logo=android&logoColor=FF5C93)](https://github.com/minjeuuu/BOUNZE/releases/latest)
[![Ko-fi](https://img.shields.io/badge/SUPPORT%20ON-KO--FI-FFD447?style=for-the-badge&labelColor=0B0B0F&logo=kofi&logoColor=FFD447)](https://ko-fi.com/minjeuuu)
[![Downloads](https://img.shields.io/github/downloads/minjeuuu/BOUNZE/total?style=for-the-badge&color=7CD4FF&labelColor=0B0B0F)](https://github.com/minjeuuu/BOUNZE/releases)

[Website](https://minjeuuu.github.io/BOUNZE/) | [Latest Release](https://github.com/minjeuuu/BOUNZE/releases/latest) | [Wiki](https://github.com/minjeuuu/BOUNZE/wiki) | [Ko-fi](https://ko-fi.com/minjeuuu) | [Issues](https://github.com/minjeuuu/BOUNZE/issues)

</div>

---

## Install & Updates

| Method | Package / Link | Notes |
| --- | --- | --- |
| **Signed Universal APK** | [`BOUNZE-release.apk`](https://github.com/minjeuuu/BOUNZE/releases/latest) | Includes `arm64-v8a`, `armeabi-v7a`, and `x86_64` with 16 KB ELF alignment. Verify with attached `SHA256SUMS.txt`. |
| **Obtainium** | `https://github.com/minjeuuu/BOUNZE` | Automatic release checks and background installs directly from GitHub Releases. |
| **In-App Updater** | **Vault & About -> Check for Updates** | Downloads and verifies new signed releases from GitHub. |

### Verify APK Checksum
```bash
sha256sum -c SHA256SUMS.txt
```

---

## What is Inside BOUNZE!

### Audiophile Playback, Signal Path & Pro DSP Lab
- **Live Audio Signal Path:** Inspect source codec, bit depth, sample rate, ReplayGain, DSP stage, and output hardware path (USB DAC, Bluetooth LDAC/aptX, wired jack, or speaker).
- **True Lossless & Fake-FLAC Verifier:** Runs FFT frequency-cutoff inspection and dynamic range scoring on local audio files.
- **ABX Blind Test & Per-Ear Hearing Calibration:** Run randomized 10, 16, or 20-trial ABX comparisons with binomial p-value readout and left/right ear tone sweeps (125 Hz to 12 kHz) to build a custom EQ curve.
- **AutoEQ & Squiglink PEQ:** Search headphone/IEM profiles or paste Parametric EQ text profiles directly into the 10-band equalizer.
- **4-Stem Mixer, Studio Karaoke & On-Demand AI Packs:** Phase-coherent 2048-point STFT karaoke DSP (off by default) with independent Vocals, Drums, Bass, and Other controls, plus optional downloadable model packs managed inside Audiophile Lab.
- **A-B Loop Repeater & Audio-to-Haptics:** Precision loop markers with `-100ms / +100ms` nudging, live FFT/oscilloscope visualizers, Camelot harmonic keys, Tap-Tempo BPM, and beat-synced haptics.

### Synced Lyrics, Dictionary & Story Studio
- **38+ Synced Lyrics Sources:** Quality-tiered parallel lookup across syllable-level TTML, enhanced LRC, East Asian sources (NetEase YRC, KuGou KRC, KuWo, PetitLyrics, ALSong, AMLL, lrc.red, Spicy Lyrics, SimpMusic), LRCLIB, and archival databases.
- **Word-Preserving Highlighting & Curved-Arc Stage:** Keeps full words intact while sweeping active syllables smoothly, with full-screen Distraction-Free Reader Mode and toggleable Pronunciation and Translation lines.
- **Tap-to-Define Dictionary & Flashcards:** Look up lyric words across Jisho.org (Japanese Kanji + Furigana), MOEDict (Traditional Taiwanese Mandarin), FreeDictionaryAPI, Wiktionary, and Tatoeba, then save vocabulary to your flashcard deck.
- **Timing Calibrator & Tap-to-Sync:** Save per-track millisecond offsets (`-500ms` to `+500ms`), stamp custom synced `.lrc` files line by line, and publish timing to LRCLIB.
- **Lyric Story Studio:** Pick lines from any track and export crisp 1080x1920 PNG poster cards.

### Edge-to-Edge 3D World Globe, Live TV & Radio
- **3D Broadcast Globe & 2D Atlas:** Pinch-to-zoom, spin with inertia, jump by continent, and tap any of 247 country beacons with pure-vector flags.
- **Multi-Source Live TV & Global Radio:** Combines IPTV-org, Free-TV, Pluto TV, Samsung TV Plus, Plex FAST, Radio Browser, Radio Garden, Icecast YP, and SomaFM with XMLTV EPG guides and full HTTP/HTTPS stream support.
- **Live Radio ICY Lyrics & Auto-Splitting DVR:** Syncs live lyrics to radio metadata transitions and records streams with automatic track splitting.
- **Zero-Restart PiP & Cast:** Keeps video and Live TV playback seamless across fullscreen, Picture-in-Picture, and Chromecast/DLNA TV projection.

### Streaming Hub, Official Audio/Video Hot-Swap & Deep Metadata
- **Time-Synced Audio <-> Video Switch:** Flip between Official Studio Audio and the Official Music Video mid-song while preserving your live playback position with SponsorBlock intro alignment.
- **Global Charts & Open Archive Recovery:** Browse live Apple Music RSS and Deezer global charts, MusicBrainz Song DNA relations, Cover Art Archive scans, regional iTunes storefront switching, and OpenSubsonic / Navidrome / Jellyfin cloud servers.

### Open Aux, Ricochet P2P, Social & Bounceback
- **Open Aux:** Host synchronized listening rooms with invite codes, clean web links, shared queues, and Multi-Device Speaker Array routing (Stereo, Left, Right, Mono).
- **Ricochet:** Transfer full-quality tracks, album bundles, tags, HD cover art, and synced `.lrc` files cleanly with short tickets and QR codes.
- **Scrobbling & Discord Gateway RPC:** Connect ListenBrainz, Last.fm, Maloja, and Discord Rich Presence with direct sign-in and Taste Chemistry friend blends.
- **Bounceback & Listening Stats:** Automated periodic Bounceback story drops with 1080p MP4 export alongside a dedicated Listening Stats dashboard for Weekly, Monthly, Quarterly, Yearly, and All-Time totals.
- **Collector Vault, Music Arcade, 36 Widgets & 16 Icons:** Track physical CD/Vinyl/Cassette/Photocard collections with `bounze://` NFC tags, play 13 music arcade cartridges including live OpenTDB Music Trivia, place 36 audio-reactive home widgets, and choose from 16 redesigned adaptive launcher icons.

<div align="center">
  <img src="docs/assets/icons/acid_wink.svg" width="44" alt="Acid B-Note" />
  <img src="docs/assets/icons/pink_pop.svg" width="44" alt="Star Pop" />
  <img src="docs/assets/icons/cyan_wave.svg" width="44" alt="Cyan Wave" />
  <img src="docs/assets/icons/obsidian.svg" width="44" alt="Obsidian B" />
  <img src="docs/assets/icons/poster_gold.svg" width="44" alt="Gold B" />
  <img src="docs/assets/icons/matcha.svg" width="44" alt="Matcha Synth" />
  <img src="docs/assets/icons/lavender.svg" width="44" alt="Lavender Disc" />
  <img src="docs/assets/icons/coral.svg" width="44" alt="Coral Bars" />
  <img src="docs/assets/icons/vinyl.svg" width="44" alt="Vinyl Press" />
  <img src="docs/assets/icons/cyber.svg" width="44" alt="Cyber Tape" />
  <img src="docs/assets/icons/chrome.svg" width="44" alt="Chrome B" />
  <img src="docs/assets/icons/cherry.svg" width="44" alt="Sonic Heart" />
  <img src="docs/assets/icons/studio.svg" width="44" alt="Studio Cans" />
  <img src="docs/assets/icons/radio.svg" width="44" alt="Retro FM" />
  <img src="docs/assets/icons/volt.svg" width="44" alt="Volt Surge" />
  <img src="docs/assets/icons/note.svg" width="44" alt="Beamed Note" />
</div>

---

## Links & Support

- **Website:** [minjeuuu.github.io/BOUNZE](https://minjeuuu.github.io/BOUNZE/)
- **Support on Ko-fi:** [ko-fi.com/minjeuuu](https://ko-fi.com/minjeuuu)
- **Creator:** Matthew Corpuz | [GitHub](https://github.com/minjeuuu) | [Facebook](https://www.facebook.com/anmnso) | [Instagram](https://www.instagram.com/an_mnso)
- **Documentation:** [BOUNZE! Wiki](https://github.com/minjeuuu/BOUNZE/wiki) | [In-Repo Guides](docs/wiki/Home.md)
