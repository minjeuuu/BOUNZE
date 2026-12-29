import SwiftUI
import AVFoundation
import UniformTypeIdentifiers

@main
struct BounzeApp: App {
    init() {
        try? AVAudioSession.sharedInstance().setCategory(.playback, mode: .default, options: [.allowAirPlay, .allowBluetoothA2DP])
        try? AVAudioSession.sharedInstance().setActive(true)
    }

    var body: some Scene {
        WindowGroup {
            BounzeRootView()
                .preferredColorScheme(.dark)
        }
    }
}

final class BounzeAudioPlayerModel: ObservableObject {
    @Published var tracks: [URL] = []
    @Published var currentIndex: Int? = nil
    @Published var isPlaying: Bool = false
    @Published var currentTime: TimeInterval = 0
    @Published var duration: TimeInterval = 1
    @Published var eqBassBoost: Double = 0.0
    @Published var eqTrebleBoost: Double = 0.0

    private var player: AVAudioPlayer?
    private var timer: Timer?

    var currentTitle: String {
        guard let idx = currentIndex, tracks.indices.contains(idx) else { return "BOUNZE! Hi-Res Studio" }
        return tracks[idx].deletingPathExtension().lastPathComponent
    }

    func importFiles(_ urls: [URL]) {
        for url in urls {
            if !tracks.contains(url) {
                tracks.append(url)
            }
        }
        if currentIndex == nil, !tracks.isEmpty {
            play(index: 0)
        }
    }

    func play(index: Int) {
        guard tracks.indices.contains(index) else { return }
        let url = tracks[index]
        let accessed = url.startAccessingSecurityScopedResource()
        defer { if accessed { url.stopAccessingSecurityScopedResource() } }
        do {
            player = try AVAudioPlayer(contentsOf: url)
            player?.prepareToPlay()
            player?.play()
            currentIndex = index
            duration = max(player?.duration ?? 1, 1)
            isPlaying = true
            startTimer()
        } catch {
            isPlaying = false
        }
    }

    func togglePlay() {
        guard let p = player else {
            if !tracks.isEmpty { play(index: 0) }
            return
        }
        if p.isPlaying {
            p.pause()
            isPlaying = false
        } else {
            p.play()
            isPlaying = true
        }
    }

    func next() {
        guard !tracks.isEmpty else { return }
        let nextIdx = ((currentIndex ?? -1) + 1) % tracks.count
        play(index: nextIdx)
    }

    func prev() {
        guard !tracks.isEmpty else { return }
        let prevIdx = ((currentIndex ?? 0) - 1 + tracks.count) % tracks.count
        play(index: prevIdx)
    }

    func seek(to fraction: Double) {
        guard let p = player else { return }
        p.currentTime = fraction * p.duration
        currentTime = p.currentTime
    }

    private func startTimer() {
        timer?.invalidate()
        timer = Timer.scheduledTimer(withTimeInterval: 0.25, repeats: true) { [weak self] _ in
            guard let self, let p = self.player else { return }
            self.currentTime = p.currentTime
            self.duration = max(p.duration, 1)
            self.isPlaying = p.isPlaying
        }
    }
}

struct BounzeRootView: View {
    @StateObject private var audio = BounzeAudioPlayerModel()
    @State private var showImporter = false
    @State private var selectedTab = 0

    var body: some View {
        TabView(selection: $selectedTab) {
            libraryView
                .tabItem { Label("Library", systemImage: "music.note.list") }
                .tag(0)
            nowPlayingView
                .tabItem { Label("Now Playing", systemImage: "opticaldisc") }
                .tag(1)
            audioRackView
                .tabItem { Label("EQ", systemImage: "slider.vertical.3") }
                .tag(2)
        }
        .tint(Color(red: 0.22, green: 0.74, blue: 0.97))
        .fileImporter(
            isPresented: $showImporter,
            allowedContentTypes: [.audio],
            allowsMultipleSelection: true
        ) { result in
            if case .success(let urls) = result {
                audio.importFiles(urls)
            }
        }
    }

    private var libraryView: some View {
        NavigationStack {
            List {
                if audio.tracks.isEmpty {
                    VStack(spacing: 12) {
                        Image(systemName: "waveform.circle.fill")
                            .font(.system(size: 52))
                            .foregroundStyle(Color(red: 0.22, green: 0.74, blue: 0.97))
                        Text("Import Audio Files")
                            .font(.headline)
                        Text("Tap + to load FLAC, ALAC, WAV, M4A, or MP3 files from Files or iCloud Drive.")
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                            .multilineTextAlignment(.center)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 48)
                } else {
                    ForEach(Array(audio.tracks.enumerated()), id: \.offset) { idx, url in
                        Button {
                            audio.play(index: idx)
                            selectedTab = 1
                        } label: {
                            HStack {
                                Image(systemName: audio.currentIndex == idx ? "speaker.wave.2.fill" : "music.note")
                                    .foregroundStyle(Color(red: 0.22, green: 0.74, blue: 0.97))
                                Text(url.deletingPathExtension().lastPathComponent)
                                    .lineLimit(1)
                                Spacer()
                                Text(url.pathExtension.uppercased())
                                    .font(.caption.monospaced())
                                    .foregroundStyle(.secondary)
                            }
                        }
                    }
                }
            }
            .navigationTitle("BOUNZE!")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button { showImporter = true } label: {
                        Image(systemName: "plus.circle.fill")
                    }
                }
            }
        }
    }

    private var nowPlayingView: some View {
        VStack(spacing: 24) {
            Spacer()
            ZStack {
                Circle()
                    .fill(LinearGradient(colors: [Color(red: 0.08, green: 0.11, blue: 0.18), Color.black], startPoint: .topLeading, endPoint: .bottomTrailing))
                    .frame(width: 240, height: 240)
                    .overlay(Circle().stroke(Color.white.opacity(0.16), lineWidth: 2))
                Circle()
                    .fill(Color(red: 0.22, green: 0.74, blue: 0.97))
                    .frame(width: 68, height: 68)
                Circle()
                    .fill(Color.black)
                    .frame(width: 14, height: 14)
            }
            VStack(spacing: 6) {
                Text(audio.currentTitle)
                    .font(.title2.bold())
                    .multilineTextAlignment(.center)
                    .lineLimit(2)
                Text("Made by Matthew Corpuz · BOUNZE! v1.3.0")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            .padding(.horizontal)

            Slider(
                value: Binding(
                    get: { audio.duration > 0 ? audio.currentTime / audio.duration : 0 },
                    set: { audio.seek(to: $0) }
                )
            )
            .padding(.horizontal, 28)

            HStack(spacing: 38) {
                Button { audio.prev() } label: {
                    Image(systemName: "backward.fill").font(.title)
                }
                Button { audio.togglePlay() } label: {
                    Image(systemName: audio.isPlaying ? "pause.circle.fill" : "play.circle.fill")
                        .font(.system(size: 64))
                }
                Button { audio.next() } label: {
                    Image(systemName: "forward.fill").font(.title)
                }
            }
            Spacer()
        }
        .padding()
    }

    private var audioRackView: some View {
        NavigationStack {
            Form {
                Section("Audio Output") {
                    LabeledContent("Engine", value: "AVAudioSession Lossless")
                    LabeledContent("AirPlay / Bluetooth", value: "Enabled")
                }
                Section("Tone Contour") {
                    VStack(alignment: .leading) {
                        Text("Bass Contour: \(Int(audio.eqBassBoost)) dB")
                        Slider(value: $audio.eqBassBoost, in: -6...6, step: 1)
                    }
                    VStack(alignment: .leading) {
                        Text("Treble Air: \(Int(audio.eqTrebleBoost)) dB")
                        Slider(value: $audio.eqTrebleBoost, in: -6...6, step: 1)
                    }
                }
            }
            .navigationTitle("Audio & EQ")
        }
    }
}
