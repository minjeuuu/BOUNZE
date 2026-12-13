# BOUNZE MASTER IMPLEMENTATION PLAN

## 0. Locked Brand Identity, Architecture Contracts & Execution Protocol

### 0.1 Locked Feature Naming & Positioning
Use these exact names consistently across every Kotlin file, XML string resource, widget, share link, website page, README, and Wiki entry. Never revert to legacy names or mix names across screens.
- **App Name:** BOUNZE!
- **Release Target Version:** `v1.1.0` (reset from v3 back to clean semantic versioning)
- **Package / Application ID:** `dev.minjeuuu.bounze` (unique reverse-domain application ID clearly differentiated from unrelated apps such as `com.bounc.music`, with clean legacy deep-link migration compatibility for `com.anmnso.bounze` and `bounze://`).
- **Animated Periodic Recap (replaces Wrapped / Replay / Recap / BOUNZE! PULSE):** **Bounceback** (Weekly, Monthly, Quarterly, and Yearly animated story editions triggered automatically via an in-app popup on scheduled dates; never show a fixed yearly button inside everyday analytics).
- **Everyday Analytics Screen (replaces "Stats & Replay" / "INSIGHTS"):** **Listening Stats** (always-available static dashboard for Weekly, Monthly, Quarterly, Yearly, and All-Time Top Songs, Top Artists, Top Albums, and Listening Patterns).
- **Remote Listening Rooms & Speaker Array (replaces "BOUNZE Party" / "BOUNZE! JAM"):** **Open Aux** (works across any Wi-Fi or mobile network worldwide, supports both streamed and local tracks, and includes Multi-Device Synchronized Speaker Array mode).
- **Non-Wi-Fi P2P File & Album Sharing (replaces "BOUNZE It!" / "BOUNZE! BEAM" and removes Quick Share):** **Ricochet** (encrypted cross-network peer-to-peer sharing of full albums, multi-track bundles, playlists, and synced lyrics packages via short tickets and QR codes, never raw IP addresses).
- **Support Link:** `https://ko-fi.com/minjeuuu` (integrated cleanly inside Settings -> About, the website, and README).

### 0.2 Global Engineering & Hygiene Rules
1. Complete production code only: zero truncations, zero placeholders, zero mock UI screens, zero dummy settings toggles, zero `// TODO` stubs, zero skipped features.
2. Zero em dashes (`—`) or en dashes (`–`) anywhere in UI strings, descriptions, comments, modals, release notes, website copy, README, or Wiki pages.
3. Zero emojis and zero raw Unicode text symbols anywhere (`▪•●■☆°♡◇¤★♪♫✦♥◆▲✂→×*…·≈“”`). Use real vector icons only.
4. Zero AI traces, robotic marketing phrasing, or template notes.
5. Native compilation & full multi-ABI APK verification run inside GitHub Actions (`ubuntu-latest`), never heavy C++/Rust cross-compilation inside Termux.

---

## Phase 1: Git Baseline Recovery, Core Stability & P0 Bug Eradication

### 1.1 Git History Recovery & Version/Package Reset
- Inspect `git log`, verify clean baseline without broken external Gemini commits, and track milestones in `.bounze_progress.md`.
- Reset app release versioning cleanly to `1.1.0` (`versionName = "1.1.0"`, incremented `versionCode = 401`).
- Upgrade `applicationId` cleanly to `dev.minjeuuu.bounze` (updating `app/build.gradle.kts`, `AndroidManifest.xml`, `shortcuts.xml`, `BounzeDeviceControls.kt`, and preserving `com.anmnso.bounze` + `bounze://` deep-link compatibility).
- Enforce locked Brand Identity across app UI, deep links, strings, and share routes: **Bounze**, **Bounceback**, **Listening Stats**, **Open Aux**, **Ricochet** (zero Quick Share).

### 1.2 Playback, Notification, Video & PiP P0 Fixes
- Remove all Fit3 notification hacks; render crisp native Media3 `MediaStyle` notification with full-bleed artwork and clean dynamic color blending.
- Zero-restart continuous video & PiP: single active Media3 playback controller instance across PiP entry, minimizing video into in-app mini-window, switching tabs, opening synced lyrics over video, or rotating portrait/landscape (never restart from `0:00`).
- Enable full Picture-in-Picture (PiP) for Live TV channels alongside Music Videos.
- Fix Official Audio vs. Music Video / Wrong Track Mismatches:
  - Strictly separate Official Studio Audio (`ATV`) from Official Music Videos (`OMV`), Performance Videos, Visualizers, and UGC.
  - Enforce strict duration tolerance (`+- 3s`) + normalized Levenshtein title/artist scoring so `Star` by `CRAVITY` never plays `Wish Upon a Star` by `CRAVITY`.
  - Preserve exact album metadata and cover of the chosen release version (e.g. `Liekinheitin` single keeps its own cover instead of a compilation cover).
- Keep persistent floating neobrutalist Mini-Player docked and interactive on Artist Profiles, Album Views, Hub sub-screens, Search results, Library folders, and Queue screens without forcing Back navigation.

### 1.3 Immediate UI & Interaction P0 Fixes
- Global Top Like/Unlike Toast across every screen (Library Album View, Artist Catalog, Search, Hub, Now Playing, Mini-Player).
- Eliminate horizontal left-right scrolling button rows inside Karaoke mode, Studio Karaoke Effects presets, and YouTube Music Hub action bars (replace with wrapped neobrutalist button grids / segmented selectors).
- Fix VU Meter needle anchor so the red analog needle rotates directly from its center pivot dot with zero detached tail behind it.
- Fix Creative Export Lab multi-sticker lock bug with independent pointer-input hit testing, active z-index promotion, two-finger pinch-to-scale/rotate, and drag handles.
- Fix Dark-Mode Mascot visibility (remove solid white background rectangles; transparent mascot with crisp thick white sticker cutout outline on dark surfaces) and redraw In-Love mascot floating hearts as unmistakable crisp geometric hearts.
- Fix Settings & Modal clutter: remove redundant "All" button in Settings sub-screens, fix truncated/two-liner settings headers (`810 l...`), rename "Pronunciation & Baybayin" to "Pronunciation", remove redundant `EQ`, `Effects`, and `Focus` text labels inside compact Now Playing icon buttons, remove stray `>` next to artist names in Album View, remove raw `*` separators in marquees, remove station count numbers from "Load more stations" in Radio.
- Crash-proof atomic playback persistence: persist active queue, secondary queues, shuffle seed, millisecond playback position, playback speed, and active DSP profile atomically in DataStore so playback resumes cleanly after OS process death or device reboot.

---

## Phases 2 to 7 (Master Roadmap Reference)
- **Phase 2:** Unified Multi-Provider Lyrics (Tier 1-8, 3-Phase Quality-Tiered Race), Word-Preserving Kinetic Vocal Sync, CJK Kuromoji/OpenCC/KoreanRomanizer Disambiguation, On-Device AI Packs (`karaoke-fast`, `karaoke-studio`, `auto-lyrics-base`), 4-Stem Mixer.
- **Phase 3:** High-Res/Animated Covers, Unreleased & Regional Archives (Wayback CDX, TME/QQ/KuGou/NetEase, JESC/Eurovision, Fandom Wiki), Editorial Artist/Album/Credits Redesign, Batch Auto-Tagger.
- **Phase 4:** Bit-Perfect Audiophile Media3 Engine, USB DAC & Signal Path Modal, 64-bit DSP & AutoEQ, Universal Format Decoders, Audio-to-Haptics, Theory Lab & Fake-FLAC Verifier.
- **Phase 5:** Streaming Hub, Native In-App Google/Discord Auth, Live TV/FAST/EPG (remove HTTPS/HD filters), Dynamic Internet Radio + DVR Splitter, 3D Neobrutalist Globe & 278 Custom Vector Flags, Chromecast/UPnP/Sonos/Auracast.
- **Phase 6:** Complete Neobrutalist Design System, Kinetic Splash, Full-Scale Stage Styles, Physics Shelves, Bounceback Recaps, Open Aux, Ricochet P2P, Social/Chat, Shazam, Focus Soundscapes, Arcade, Zero-Drain Glance Widgets & Wear OS.
- **Phase 7:** Native Localization (`en`, `es`, `fr`, `pt`, `tl`, `ko`, `ja`, `zh-rCN`, `zh-rTW`), Android 15/16/17 Compliance, Website/Wiki/README Polish & Verified `v1.1.0` Release.
