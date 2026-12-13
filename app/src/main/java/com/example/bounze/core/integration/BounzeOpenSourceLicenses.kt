package com.example.bounze.core.integration

data class OpenSourceLicenseEntry(
    val name: String,
    val authorOrOrg: String,
    val licenseName: String,
    val url: String,
    val role: String
)

object BounzeOpenSourceLicenses {

    const val KOFI_SUPPORT_URL = "https://ko-fi.com/minjeuuu"

    val entries: List<OpenSourceLicenseEntry> = listOf(
        OpenSourceLicenseEntry("ReChord", "dabestakoh", "Open-Source Project License", "https://github.com/dabestakoh/ReChord", "Architecture reference for streaming, auto-sync lyrics, audio pipeline, and layouts"),
        OpenSourceLicenseEntry("AndroidX Media3", "Google", "Apache License 2.0", "https://github.com/androidx/media", "Core audio, video, cast, and playback pipeline"),
        OpenSourceLicenseEntry("OkHttp", "Square", "Apache License 2.0", "https://github.com/square/okhttp", "Shared HTTP/2 connection pool and network cache"),
        OpenSourceLicenseEntry("Retrofit", "Square", "Apache License 2.0", "https://github.com/square/retrofit", "Type-safe REST API client"),
        OpenSourceLicenseEntry("Coil", "Coil Contributors", "Apache License 2.0", "https://github.com/coil-kt/coil", "Compose image loading and memory-safe caching"),
        OpenSourceLicenseEntry("Google Oboe", "Google", "Apache License 2.0", "https://github.com/google/oboe", "Low-latency C++ AAudio and OpenSL ES audio engine"),
        OpenSourceLicenseEntry("Librespot", "librespot-org", "MIT License", "https://github.com/librespot-org/librespot", "Spotify Connect and direct audio playback client"),
        OpenSourceLicenseEntry("Bungee", "kupix", "MPL-2.0", "https://github.com/kupix/bungee", "Artifact-free real-time tempo and pitch shifting"),
        OpenSourceLicenseEntry("Spicy Lyrics", "Spikerko", "Open-Source License", "https://github.com/Spikerko/spicy-lyrics", "Syllable-level TTML karaoke and romanization provider"),
        OpenSourceLicenseEntry("Better Lyrics & Portato", "better-lyrics", "GPL-3.0", "https://github.com/better-lyrics/api", "Synced TTML lyrics and animated artwork backend"),
        OpenSourceLicenseEntry("NewPipeExtractor", "TeamNewPipe", "GPL-3.0", "https://github.com/TeamNewPipe/NewPipeExtractor", "Multi-platform audio and video stream extractor"),
        OpenSourceLicenseEntry("yt-dlp-ejs", "yt-dlp", "Unlicense / Public Domain", "https://github.com/yt-dlp/ejs", "JavaScript challenge solver for streaming extraction"),
        OpenSourceLicenseEntry("Meriyah", "Meriyah Contributors", "ISC License", "https://github.com/meriyah/meriyah", "ECMAScript AST parser"),
        OpenSourceLicenseEntry("Astring", "David Bonnet", "MIT License", "https://github.com/davidbonnet/astring", "ESTree JavaScript code generator"),
        OpenSourceLicenseEntry("FFmpeg", "FFmpeg Project", "LGPL-2.1 / GPL-2.0", "https://ffmpeg.org", "Audio format decoding and transcoding"),
        OpenSourceLicenseEntry("vgmstream-android", "AyraHikari / vgmstream", "ISC / MIT", "https://github.com/AyraHikari/vgmstream-android", "Streamed video game audio format decoder"),
        OpenSourceLicenseEntry("libopenmpt & libxmp", "OpenMPT / libxmp", "BSD-3-Clause / MIT", "https://lib.openmpt.org", "Tracker and module audio decoders"),
        OpenSourceLicenseEntry("ONNX Runtime Mobile", "Microsoft", "MIT License", "https://github.com/microsoft/onnxruntime", "On-device hardware-accelerated neural inference"),
        OpenSourceLicenseEntry("Sherpa-ONNX", "k2-fsa", "Apache License 2.0", "https://github.com/k2-fsa/sherpa-onnx", "Offline Silero VAD, speech recognition, and auto-lyrics"),
        OpenSourceLicenseEntry("whisper.cpp", "ggml-org", "MIT License", "https://github.com/ggml-org/whisper.cpp", "Quantized offline speech transcription"),
        OpenSourceLicenseEntry("BS-RoFormer & MSST", "lucidrains / ZFTurbo", "MIT License", "https://github.com/lucidrains/BS-RoFormer", "Studio-grade 4-stem vocal and instrumental separation"),
        OpenSourceLicenseEntry("Spotify Basic Pitch", "Spotify", "Apache License 2.0", "https://github.com/spotify/basic-pitch", "Polyphonic audio-to-MIDI theory analysis"),
        OpenSourceLicenseEntry("AutoEq", "Jaakko Pasanen", "MIT License", "https://github.com/jaakkopasanen/AutoEq", "Headphone and IEM parametric EQ measurements"),
        OpenSourceLicenseEntry("Iroh & sendme", "n0-computer", "Apache 2.0 / MIT", "https://github.com/n0-computer/iroh", "End-to-end encrypted non-Wi-Fi QUIC P2P transfer"),
        OpenSourceLicenseEntry("Snapcast", "badaix", "GPL-3.0", "https://github.com/badaix/snapcast", "Multi-device clock-synchronized speaker array"),
        OpenSourceLicenseEntry("Phosphor Icons", "Phosphor Icons", "MIT License", "https://phosphoricons.com", "Bold and duotone vector UI icons"),
        OpenSourceLicenseEntry("Lucide & Tabler Icons", "Lucide / Tabler", "ISC / MIT", "https://lucide.dev", "Geometric SVG vector UI icons"),
        OpenSourceLicenseEntry("Flag Icons", "Panayiotis Lipiridis", "MIT License", "https://github.com/lipis/flag-icons", "278 ISO country vector flags"),
        OpenSourceLicenseEntry("Natural Earth GeoJSON", "Natural Earth / martynafford", "CC0 Public Domain", "https://github.com/martynafford/natural-earth-geojson", "3D Neobrutalist Globe world polygons"),
        OpenSourceLicenseEntry("AMLL TTML DB", "amll-dev", "CC0 Public Domain", "https://github.com/amll-dev/amll-ttml-db", "Community syllable-timed TTML lyrics database"),
        OpenSourceLicenseEntry("LRCLIB & LRCMux", "tranxuanthang / f1nniboy", "MIT License", "https://lrclib.net", "Open line-synced lyrics database and aggregator"),
        OpenSourceLicenseEntry("Unison", "Better Lyrics", "ODbL", "https://unison.betterlyrics.org", "Community open lyrics database"),
        OpenSourceLicenseEntry("LDDC", "chenmozhijin", "GPL-3.0", "https://github.com/chenmozhijin/LDDC", "QRC/KRC/YRC/LRCX/MRC decryption reference"),
        OpenSourceLicenseEntry("ACRA", "ACRA Contributors", "Apache License 2.0", "https://github.com/ACRA/acra", "Offline privacy-respecting crash reporting"),
        OpenSourceLicenseEntry("GNU C Library & Android Bionic", "GNU / AOSP", "LGPL-2.1-or-later / BSD-3-Clause", "https://www.gnu.org/software/libc", "Standard C runtime library"),
        OpenSourceLicenseEntry("libgcc_s", "GCC Project", "GPL-3.0-or-later with GCC Runtime Library Exception 3.1", "https://gcc.gnu.org", "Low-level GCC runtime support library"),
        OpenSourceLicenseEntry("libatomic", "GCC Project", "GPL-3.0-or-later with GCC Runtime Library Exception 3.1", "https://gcc.gnu.org", "Lock-free atomic operations runtime library")
    )
}
