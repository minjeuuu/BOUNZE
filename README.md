# BOUNZE!

<p align="left">
  <img src="docs/assets/bounze-icon.svg" width="88" height="88" alt="BOUNZE! 3D Cube Icon" />
</p>

**BOUNZE!** is a Neo-Editorial Brutalist Hi-Res music player, multi-source audio engine, live broadcast globe, and personal listening studio built for Android phones, tablets, Samsung DeX, digital audio players (DAPs), USB DACs, Android TV, and Wear OS.

## Highlights

### Unified Multi-Source Hi-Res Audio Core
- **Pre-Wired Lossless & Hi-Res Addon Sources:** Ready out of the box with Serein Ephemera, jepa Addons (Qobuz 24-bit/192kHz, Tidal, Monochrome, NetEase, Deezer, Internet Archive), Muzo Data Hi-Res, and Confih Hi-Res, alongside native **JioSaavn**, native **NhacCuaTui**, and **YouTube Music** streaming.
- **Bit-Perfect USB DAC & Native FFmpeg/DSD Decoding:** Direct USB DAC routing, dynamic sample-rate switching, AC-4 / E-AC-3 (Dolby Atmos), ALAC, FLAC, TrueHD, DTS, and native DSD playback.
- **Audio Pipeline Signal Path & Equalizer:** Live decoder-to-output fidelity view, parametric and dynamic tone-pad EQ, Automix beat-matched transitions (on-device ONNX Beat This!), ReplayGain / loudness normalization, and karaoke vocal suppression.
- **Local Library, SMB & WebDAV:** Ultra-fast MediaStore and SAF local scanner with full FLAC, ID3, MP4, Ogg, Matroska, APEv2, RIFF/AIFF, and DSD tag codecs plus SMB2/3 and WebDAV streaming.

### Neo-Editorial Brutalism UI, Stages & Adaptive Layouts
- **9 Curated BOUNZE! Palettes with Automatic WCAG Contrast Guard:** Acid Lime Brutal, Pastel Pop Paper, High-Contrast Ink, Cyber Volt, Cherry Press, Matcha Zine, Studio Cobalt, True Dark Brutal, and AMOLED Pitch Black.
- **Realistic Now Playing Stages & Live Visualizers:** Classic Vinyl, Oversized Circular Picture-Disc LP, Cassette Tape Deck, Editorial Poster, CD Jewel Discman, Clear Walkman, Neo-Brutal Art, and real-time audio spectrum visualizers.
- **Full Responsive Landscape & Multi-Device Support:** Adaptive layouts for portrait and landscape phones (with display-cutout safe padding and scrollable compact controls), tablets, Android TV (`:tv`), and Wear OS (`:wearos`).
- **23 Unified 3D Neobrutalist Cube App Icons:** Every selectable home-screen launcher icon shares the unified isometric 3D Neobrutalist Cube geometry with curated color themes and B-note or Bounzy face editions.
- **Home-Screen Widgets & Widget Studio:** Crisp Neo-Brutalist Square and Wide home-screen widgets with in-app live preview and 1-tap pinning.

### Smart Sync Lyrics, Complete Discographies & Artist Identity
- **Smart Sync Lyrics Engine:** Multi-provider syllable and word-synced lyrics (lrc.red, LyricsPlus, BetterLyrics, BiniLyrics, KuGou, LRCLIB, Genius) with live translation, romanization, background vocals, duet alignment, and lyric share cards/videos.
- **Official Artist Logos, Auto Background Remover & Native Handwritten Signatures:** Fetches Apple Music transparent artist logos and animated canvases first, falls back to TheAudioDB, Wikidata/Wikimedia, Fandom, and Kprofiles with automatic corner-floodfill background removal when opaque, and displays live artist signatures natively via `artistsignature.velixir.run`.
- **Complete Discographies & Physical CD-Only Bonus Tracks:** Preserves strict entity-locked artwork, surfaces full regional and archival singles (including R1SE, UNINE, NINE PERCENT, JESC, and Eurovision catalogs), and merges physical CD-only bonus tracks (such as ENHYPEN *Highway 1009 (CD Only)*, SEVENTEEN *Meaning of Meeting*, and TREASURE *MMM (Rock Ver.)*) via MusicBrainz CD media metadata.

### Broadcast Globe, Physical Shelves, Social & Updates
- **Live TV, World Radio & Edge-to-Edge 3D Globe:** All 205 clickable countries on an interactive orthographic 3D globe with IPTV-org, Free-TV, FAST, Philippine iWant / ABS-CBN channels (Kapamilya Channel, Kapamilya Online Live, ANC, TeleRadyo, MYX, CineMo, PTV 4), and live Radio-Browser stations.
- **Physical 3D Record Shelves:** Tactile vinyl spine and pull-out sleeve crate view for your library.
- **Open Aux & Ricochet P2P:** Synchronized remote listening rooms (Open Aux) and zero-internet local P2P track beaming (Ricochet).
- **In-App Accounts, Discord Rich Presence & Automatic Startup Updates:** Direct in-app sign-in for YouTube Music, Spotify, and Discord Rich Presence (`BOUNZE!`), plus automatic startup GitHub Releases update popup with SHA-256 verification and in-app APK installation.

## Downloads & Website

- **Latest Release APK:** [GitHub Releases](https://github.com/minjeuuu/BOUNZE/releases/latest)
- **Project Website:** [minjeuuu.github.io/BOUNZE](https://minjeuuu.github.io/BOUNZE/)

## Building From Source

```bash
./gradlew assembleDebug assembleRelease --no-daemon
```

Requirements:
- JDK 17 or JDK 21
- Android SDK (compileSdk 37, targetSdk 36, minSdk 26) with NDK and CMake 3.22.1

## Open-Source Licenses & Acknowledgements

BOUNZE! is built upon and integrates open-source work from:
- **ReChord** (`dabestakoh/ReChord`) - core multi-module playback, Media3/FFmpeg/DSD native pipeline, Smart Sync lyrics, addon architecture, and Discord/Auth flows
- **AndroidX Media3 / ExoPlayer, Jetpack Compose, Wear Compose, ProfileInstaller, WorkManager** (Apache-2.0)
- **FFmpeg / librempeg** (LGPL-2.1 / GPL)
- **InnerTubeX** (`MetrolistGroup/innertubex`) & **NewPipeExtractor** (`TeamNewPipe/NewPipeExtractor`, GPL-3.0)
- **Ktor, Kotlinx Serialization, Coroutines** (Apache-2.0)
- **Coil 3** (Apache-2.0), **Haze** (`chrisbanes/haze`, Apache-2.0), **ZXing Core** (Apache-2.0)
- **ONNX Runtime** (MIT) & **Beat This!** (MIT)
- **QuickJS-kt** (Apache-2.0), **SMBJ** (Apache-2.0), **libadb-android** (GPL-3.0 / Apache-2.0)
- **Artist Signature API** (`artistsignature.velixir.run` / `itsmeadarsh2008/artist-signature`)
- **IPTV-org**, **Radio-Browser**, **MusicBrainz**, **Cover Art Archive**, **LRCLIB**, **lrc.red**, **TheAudioDB**, **Wikidata / Wikimedia Commons**
