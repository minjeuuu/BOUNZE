import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

/**
 * Signing details, kept out of the repository in `keystore.properties`
 * (see keystore.properties.example). Absent on a fresh checkout, in which case
 * the release build still runs and simply comes out unsigned rather than
 * failing — only whoever holds the key can produce a shippable APK.
 */
val signing = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

/*
 * Where Listen Together's party server lives. Not a credential — it is a public
 * URL, and every device in a party has to be pointed at the same one — but it is
 * deployment-specific rather than a property of the source, which is what puts
 * it here beside the others instead of in a constant.
 *
 * Empty is a supported state, not a broken build: the field below is only the
 * *default* the address box on the Listen Together screen starts with, and
 * anything typed there wins and persists. So a fresh checkout without this line
 * builds and runs, and simply asks for an address the first time somebody opens
 * the screen. See ListenTogether.DEFAULT_SERVER.
 */
val listenTogetherServer: String = (
    localProps.getProperty("LISTEN_TOGETHER_SERVER")?.takeIf { it.isNotBlank() }
        ?: System.getenv("LISTEN_TOGETHER_SERVER")?.takeIf { it.isNotBlank() }
        ?: "https://bitchord-listen-together.onrender.com"
    ).trim().trimEnd('/')

// See the root build.gradle.kts: one version for the phone and its watch app.
val betaSuffix = rootProject.extra["bitchordBetaSuffix"] as String

android {
    namespace = "com.music.bitchord"
    // InnerTubeX's AAR requires compiling against 37; targetSdk (runtime behaviour) stays 36.
    compileSdk = 37

    defaultConfig {
        applicationId = "dev.minjeuuu.bounze"
        // 26 keeps reach wide; real-time blur (RenderEffect) kicks in on API 31+,
        // Haze falls back to a translucent scrim below that.
        minSdk = 26
        targetSdk = 36
        versionCode = rootProject.extra["bitchordVersionCode"] as Int
        versionName = rootProject.extra["bitchordVersionName"] as String

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86_64")
        }

        buildConfigField(
            "String",
            "LISTEN_TOGETHER_SERVER",
            "\"${listenTogetherServer.replace("\\", "\\\\").replace("\"", "\\\"")}\"",
        )
        // Anonymous active-device telemetry endpoint base URL. Empty disables pings. See AppTelemetry.
        val statsApiUrl = (
            localProps.getProperty("STATS_API_URL")?.takeIf { it.isNotBlank() }
                ?: providers.environmentVariable("STATS_API_URL").orNull
            ).orEmpty().trim()
        buildConfigField("String", "STATS_API_URL", "\"${statsApiUrl.replace("\\", "\\\\").replace("\"", "\\\"")}\"")
        // Which release assets are this app's: the phone and TV APKs ship in
        // the same GitHub release, told apart by file name. See
        // AppUpdateChecker.apkAssetUrl.
        buildConfigField("String", "UPDATE_APK_PREFIX", "\"BOUNZE-\"")
        // Set by CI to the run number so a tester can tell builds apart.
        buildConfigField("String", "BUILD_NUMBER", "\"${providers.gradleProperty("bitchord.buildNumber").orNull.orEmpty().filter { it.isDigit() }}\"")
    }

    // The phone <-> watch protocol, one file shared with the watch app so the
    // two cannot drift. See wearos/protocol/.../WearProtocol.kt.
    sourceSets {
        getByName("main") {
            java.srcDir("../wearos/protocol")
            assets.srcDir(layout.buildDirectory.dir("generated/assets/bounzeStudioPacks"))
        }
    }

    androidResources {
        noCompress += listOf("wav", "pcm")
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    signingConfigs {
        val envKeystorePath = System.getenv("KEYSTORE_FILE")?.takeIf { it.isNotBlank() }
            ?: System.getenv("KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
        val envStore = envKeystorePath?.let { file(it) }?.takeIf { it.exists() }
        val propStore = signing.getProperty("storeFile")?.let { rootProject.file(it) }?.takeIf { it.exists() }
        val releaseStore = envStore ?: propStore
        if (releaseStore != null) {
            create("release") {
                storeFile = releaseStore
                storePassword = System.getenv("KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() }
                    ?: System.getenv("STORE_PASSWORD")?.takeIf { it.isNotBlank() }
                    ?: signing.getProperty("storePassword")
                keyAlias = System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() }
                    ?: signing.getProperty("keyAlias")
                keyPassword = System.getenv("KEY_PASSWORD")?.takeIf { it.isNotBlank() }
                    ?: signing.getProperty("keyPassword")
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            resValue("string", "app_name", "BOUNZE! Debug")
            if (betaSuffix.isNotEmpty()) versionNameSuffix = "-$betaSuffix"
        }
        release {
            resValue("string", "app_name", "BOUNZE!")
            if (betaSuffix.isNotEmpty()) versionNameSuffix = "-$betaSuffix"
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.findByName("release")
                ?: signingConfigs.getByName("debug")
        }
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".benchmark"
            matchingFallbacks += listOf("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    packaging {
        jniLibs {
            // CMake and FFmpeg only ship armeabi-v7a, arm64-v8a, and x86_64.
            // Excluding third-party 32-bit x86 libs keeps the universal APK
            // free of incomplete x86 binaries and ~38 MB smaller to install.
            excludes += "lib/x86/**"
        }
        resources {
            // SMBJ's BouncyCastle and jspecify both ship this descriptor.
            excludes += "META-INF/versions/9/OSGI-INF/MANIFEST.MF"
            // The three BouncyCastle jars (bcprov, bcutil, bcpkix) ship one licence between them.
            pickFirsts += setOf("META-INF/LICENSE.md", "META-INF/LICENSE.txt", "META-INF/NOTICE.md")
            // BouncyCastle data nothing here reads (~1.2 MB).
            excludes += setOf(
                "org/bouncycastle/pqc/**",
                "org/bouncycastle/x509/CertPathReviewerMessages*.properties",
                "org/bouncycastle/pkix/CertPathReviewerMessages*.properties",
            )
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests {
            // Unit tests run against a stub android.jar whose methods throw
            // rather than return. That is the right default for anything whose
            // behaviour depends on the framework, and wrong for android.util.Log
            // — which [TrackLog] calls on every decision the source layer makes,
            // so a test of that layer fails on the logging rather than on the
            // logic it was written to check.
            isReturnDefaultValues = true
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

/*
 * NewPipeExtractor ships its own org.schabi.newpipe.extractor.utils.Utils, and
 * app/src/main/java carries a patched copy at the same package path (see that
 * file for why it exists). A debug build keeps project and library dex separate,
 * so the project copy simply wins at class-load time and the two coexist; a
 * release build merges every input into one dex set, where D8 rejects the
 * duplicate type outright ("Utils is defined multiple times"). So the library's
 * copy is stripped from its jar before it reaches dexing, leaving exactly one
 * definition of the class in the build.
 *
 * The artifact is resolved on its own and non-transitive purely to re-jar it;
 * the transitive dependencies it would otherwise have carried are declared by
 * hand in the dependencies block below, since dropping the module drops them too.
 */
val newPipeExtractorRaw: Configuration by configurations.creating {
    isTransitive = false
    isCanBeConsumed = false
}
dependencies {
    newPipeExtractorRaw("com.github.TeamNewPipe:NewPipeExtractor:v0.26.3")
}
val newPipeExtractorStripped = tasks.register<org.gradle.api.tasks.bundling.Jar>(
    "stripNewPipeExtractorUtils"
) {
    archiveFileName.set("NewPipeExtractor-v0.26.3-noutils.jar")
    destinationDirectory.set(layout.buildDirectory.dir("stripped-libs"))
    from(provider { newPipeExtractorRaw.map { zipTree(it) } }) {
        // The class itself, plus any nested or synthetic siblings the upstream
        // compiler emitted alongside it, so nothing from the jar's Utils survives.
        exclude("org/schabi/newpipe/extractor/utils/Utils.class")
        exclude("org/schabi/newpipe/extractor/utils/Utils\$*.class")
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(project(":sharedUi"))

    // ---- Compose (Material 3) ----
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    // Pinned above the BOM's 1.7.6: [IosOverscroll] uses OverscrollFactory,
    // which that version doesn't have. Newer foundation alongside the BOM's
    // older ui/material3 is a combination Compose supports deliberately —
    // foundation depends on ui, not the reverse — and this exact pairing was
    // already in effect (foundation was reaching 1.10.0 transitively through
    // the liquid-glass library before that dependency was removed).
    implementation("androidx.compose.foundation:foundation:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    // ProcessLifecycleOwner: whether the app is on screen, for the open-app count.
    implementation("androidx.lifecycle:lifecycle-process:2.8.7")
    // Installs app/src/main/baseline-prof.txt into ART on sideloaded APKs too.
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    // The scheduled check behind "Keep playlists updated"; see PlaylistSync.
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // ---- Media playback: Media3 / ExoPlayer ----
    implementation("androidx.media3:media3-exoplayer:1.11.0")
    implementation("androidx.media3:media3-ui:1.11.0")
    implementation("androidx.media3:media3-session:1.11.0")
    implementation("androidx.media3:media3-common:1.11.0")
    implementation("androidx.media3:media3-datasource-okhttp:1.11.0")
    // The lyrics share's video: a canvas clip, blurred, with the card laid over it.
    implementation("androidx.media3:media3-transformer:1.11.0")
    implementation("androidx.media3:media3-effect:1.11.0")
    // Audio is progressive, but Apple serves its motion artwork as HLS — this
    // is what lets the animated sleeve play it. See CanvasArtworkPlayer.
    implementation("androidx.media3:media3-exoplayer-hls:1.11.0")
    // Source modules hand back manifests rather than files, and which kind is
    // the backend's choice, not ours: the Tidal one served `.m3u8` until
    // September 2026 and `.mpd` after it, for the same track and the same
    // request. Without this artifact a DASH manifest is not merely unplayed —
    // DefaultMediaSourceFactory cannot build a source for it, falls back to
    // progressive, and the extractors try to sniff XML as audio
    // (ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED). See withResolvedStreamType.
    implementation("androidx.media3:media3-exoplayer-dash:1.11.0")
    // FFmpeg audio decoding for what the phone has no decoder of its own for:
    // ALAC on every phone, and AC-4, E-AC-3 / AC-3 (Dolby Atmos music),
    // TrueHD and DTS on phones without Dolby or DTS licensed in. Added as the
    // *last* audio renderer in silenceSkippingRenderers, so a platform decoder
    // still wins wherever one exists. No artifact: the extension's Java half is
    // vendored under app/src/main/java/androidx/media3/decoder/ffmpeg, and
    // libffmpegJNI.so under src/main/jniLibs is built from librempeg (the only
    // FFmpeg line with an AC-4 decoder) by native/ffmpeg/build.sh. It needs
    // media3-decoder, which media3-exoplayer already brings.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-guava:1.9.0")

    // ---- Images: Coil 3 + Palette (dominant colors for the mesh gradient) ----
    implementation("io.coil-kt.coil3:coil-compose:3.0.4")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.0.4")
    // Title logos are PNG, but artist signatures are usually SVG — without
    // this Coil can't decode them (see ArtistSignatureRepository).
    implementation("io.coil-kt.coil3:coil-svg:3.0.4")
    // SF Symbols as Compose vectors, for the iOS-style settings and menus (as Convx uses).
    // Without its own dependencies: it asks for Compose 1.12, which needs a newer Android
    // Gradle plugin than this build, and the plain ImageVectors used here need nothing
    // the app's own Compose doesn't already have.
    implementation("com.github.cosmictaserdev-creator.Jetpack_SF_Symbols:sfsymbols-android:1.1.1") {
        isTransitive = false
    }
    implementation("androidx.palette:palette-ktx:1.0.0")

    // ---- Frosted glass / progressive blur (Telegram-style bars) ----
    implementation("dev.chrisbanes.haze:haze:1.3.1")
    implementation("dev.chrisbanes.haze:haze-materials:1.3.1")

    // ---- QR encoding, for the party invite ----
    // `core` only: the `android-core`/`zxing-android-embedded` artifacts bring
    // a camera scanner and an Activity with it, and nothing here reads a code —
    // a party is joined by tapping somebody else's link or typing six
    // characters. This produces the bit matrix; the drawing is ours, in
    // [com.music.bitchord.ui.components.QrCode], so the result is styled like
    // the rest of the app rather than a stock black-and-white bitmap.
    implementation("com.google.zxing:core:3.5.3")

    // ---- Markdown rendering (release notes in the update dialog) ----
    // Pure Compose, not an AndroidView wrapper — needed so the text composes
    // correctly under the dialog's Haze blur.
    implementation("com.halilibo.compose-richtext:richtext-ui-material3:0.20.0")
    implementation("com.halilibo.compose-richtext:richtext-commonmark:0.20.0")

    // ---- Innertube (YouTube Music) client: Ktor + kotlinx.serialization ----
    // Ktor and serialization are held at InnerTubeX's versions (below) so the
    // upgrade it forces is explicit rather than resolved behind our backs.
    implementation("io.ktor:ktor-client-core:3.6.0")
    implementation("io.ktor:ktor-client-okhttp:3.6.0")
    implementation("io.ktor:ktor-client-content-negotiation:3.6.0")
    implementation("io.ktor:ktor-serialization-kotlinx-json:3.6.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.12.0")

    // ---- Discord Rich Presence: the gateway is a WebSocket, so Ktor needs the plugin ----
    implementation("io.ktor:ktor-client-websockets:3.6.0")

    // ---- YouTube stream extraction: live-benchmarked client catalog + cipher tiers ----
    implementation("com.github.MetrolistGroup.innertubex:innertubex-android:v0.13.2")

    // ---- Stream resolution: NewPipe solves YouTube's signature + `n` throttling ----
    // Pinned to v0.26.3, not the newer v0.26.4: v0.26.4's player-JS parser fails with
    // "Could not parse deobfuscation function" on the current player build, which blocks
    // WEB_REMIX's ciphered formats entirely. v0.26.3 solves the same signatures cleanly
    // against the same player JS — confirmed side by side against PixelMusic-ref, which
    // pins v0.26.3 and doesn't hit the parse failure.
    //
    // Consumed as a stripped jar rather than as the module, so its own
    // Utils.class does not reach dexing. See newPipeExtractorStripped above; the
    // transitive dependencies the module would have brought are listed here
    // because dropping its artifact drops them too. If the version changes,
    // re-derive this list with
    //   ./gradlew :app:dependencies --configuration prodReleaseRuntimeClasspath
    implementation(files(newPipeExtractorStripped))
    implementation("com.github.TeamNewPipe:nanojson:e9d656ddb49a412a5a0a5d5ef20ca7ef09549996")
    implementation("org.jsoup:jsoup:1.22.2")
    implementation("com.google.code.findbugs:jsr305:3.0.2")
    implementation("com.google.protobuf:protobuf-javalite:4.35.0")
    implementation("org.mozilla:rhino:1.8.1")
    implementation("org.mozilla:rhino-engine:1.8.1")

    // ---- Auth/session storage ----
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // ---- JS module execution: QuickJS VM for style source plugins ----
    // Used only by QuickJsExecutor's module sources: InnerTubeX 0.11+ no longer uses QuickJS.
    implementation("io.github.dokar3:quickjs-kt-android:1.0.14")

    // ---- SMB file shares: pure-Java SMB2/3 client (listing + streaming) ----
    implementation("com.hierynomus:smbj:0.15.0")

    // ---- Automix: on-device beat/downbeat model (Beat This!, MIT-licensed) ----
    // The full android artifact, not onnxruntime-mobile: mobile only loads .ort
    // files, which would put an offline conversion step between the model and
    // the app for a saving that does not matter in a self-distributed APK.
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.28.0")

    // ---- Casting: Google Cast sender + the route discovery it sits on ----
    // The framework and the router only. media3-cast is left out on purpose:
    // its CastPlayer hands the receiver whatever URI a MediaItem carries, and
    // ours are `bitchord://` addresses that only the service's resolver can
    // turn into a real stream — see [com.music.bitchord.playback.cast.CastPlayback].
    implementation("com.google.android.gms:play-services-cast-framework:22.2.0")
    implementation("androidx.mediarouter:mediarouter:1.8.1")

    // ---- The watch app (wearos/): Data Layer state out, commands in ----
    // See com.music.bitchord.wear.WearBridge. Rides on the Play services base
    // the Cast framework already brings, so it adds very little.
    implementation("com.google.android.gms:play-services-wearable:20.0.1")

    // ---- Google Drive backup: the device's own Google sign-in ----
    // See com.music.bitchord.data.backup.DriveAuth. Only the authorization
    // client: Drive itself is plain REST calls over OkHttp.
    implementation("com.google.android.gms:play-services-auth:21.3.0")
    // Opens the watch app after an update, so its install prompt is on screen.
    implementation("androidx.wear:wear-remote-interactions:1.1.0")

    // ---- "BitChord for Wear OS": the first install onto a watch ----
    // Without the Play Store only ADB can install on a watch, so this phone is
    // the ADB client, over the watch's Wireless debugging — see WatchInstaller.
    // GPL-3.0/Apache-2.0 dual-licensed. Its own BouncyCastle (jdk15to18) is the
    // same classes as the jdk18on one SMBJ already brings, so it is excluded;
    // bcpkix supplies the certificate the ADB client identifies itself with.
    implementation("com.github.MuntashirAkon:libadb-android:3.1.1") {
        exclude(group = "org.bouncycastle")
    }
    implementation("org.conscrypt:conscrypt-android:2.5.3")
    implementation("org.bouncycastle:bcpkix-jdk18on:1.85")

    testImplementation("junit:junit:4.13.2")
    // Android's org.json is a stub in JVM unit tests, so stored playlist JSON
    // would read back as empty instead of exercising the real parser.
    testImplementation("org.json:json:20240303")
    // A real HTTP server for the addon tests. The addon protocol is entirely
    // "what does this app send, and what does it do with what comes back", and
    // a hand-rolled fake of the client would be a test of the fake. Pinned to
    // the OkHttp version already on the runtime classpath.
    testImplementation("com.squareup.okhttp3:mockwebserver:5.3.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
}

/*
 * A debug APK lands on the device uncompiled — `dumpsys package dexopt` reports
 * it as run-from-apk — so every launch verifies the whole app's classes at
 * runtime before a line of our code runs. Measured on the BlueStacks box, that
 * was about two seconds of every cold start and most of why the dev build felt
 * so much slower than a release one. `verify` is the cheapest filter that
 * removes it (~15s once per install), and unlike `speed` it leaves the debug
 * build debuggable exactly as before.
 *
 * Runs after `installDevDebug` from the command line. Android Studio's Run
 * button deploys on its own and never reaches this task, so from there run
 * `./gradlew verifyDevInstall` after installing.
 */
val verifyDevInstall = tasks.register("verifyDevInstall") {
    group = "install"
    description = "Pre-verifies the installed dev build on every connected device."
    val adb = androidComponents.sdkComponents.adb
    doLast {
        val adbPath = adb.get().asFile.absolutePath
        val serials = ProcessBuilder(adbPath, "devices").start()
            .inputStream.bufferedReader().readLines()
            .drop(1)
            .mapNotNull { line -> line.split('\t').takeIf { it.size == 2 && it[1] == "device" }?.get(0) }
        serials.forEach { serial ->
            logger.lifecycle("verifyDevInstall: compiling dev.minjeuuu.bounze.preview on $serial")
            ProcessBuilder(
                adbPath, "-s", serial, "shell", "cmd", "package", "compile",
                "-m", "verify", "-f", "dev.minjeuuu.bounze.preview",
            ).inheritIO().start().waitFor()
        }
    }
}
tasks.matching { it.name == "installDevDebug" }.configureEach { finalizedBy(verifyDevInstall) }

/*
 * The watch app rides inside the phone app, so "BitChord for Wear OS" in
 * Settings can put it on a watch — or update it — with no computer involved.
 *
 * Each phone variant carries the watch build of the same flavor *and* build
 * type: the same package (dev with dev, prod with prod) and the same signing
 * key, which is what the Wearable Data Layer needs before the two will talk at
 * all. A SHA-256 travels with it, so the phone can tell the watch's build from
 * the one it carries even when the version numbers match.
 *
 * Costs a watch build per phone build; -Pbitchord.bundleWear=false skips it
 * for a quick local iteration (Settings then offers no install).
 */
abstract class BundleWearApk : DefaultTask() {
    @get:InputFiles
    abstract val apks: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun bundle() {
        val out = outputDir.get().asFile.resolve("wear")
        out.deleteRecursively()
        out.mkdirs()
        val apk = apks.asFileTree.matching { include("*.apk") }.files.singleOrNull()
            ?: throw GradleException("Expected exactly one watch APK in ${apks.files}")
        val target = out.resolve("BitChordWear.apk")
        apk.copyTo(target, overwrite = true)
        val digest = MessageDigest.getInstance("SHA-256")
        target.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        out.resolve("BitChordWear.sha256").writeText(digest.digest().joinToString("") { "%02x".format(it) })
    }
}

if (providers.gradleProperty("bitchord.bundleWear").orNull != "false" && findProject(":wearos") != null) {
    androidComponents.onVariants { variant ->
        val type = variant.buildType ?: return@onVariants
        if (type != "debug" && type != "release") return@onVariants
        val cap = variant.name.replaceFirstChar { it.uppercase() }
        val bundle = tasks.register<BundleWearApk>("bundleWearApk$cap") {
            dependsOn(":wearos:assemble$cap")
            apks.from(rootProject.layout.projectDirectory.dir("wearos/build/outputs/apk/$type"))
        }
        variant.sources.assets?.addGeneratedSourceDirectory(bundle, BundleWearApk::outputDir)
    }
}

val generateBounzeOfflineStudioPacks by tasks.registering {
    val outRoot = layout.buildDirectory.dir("generated/assets/bounzeStudioPacks/studio_packs")
    outputs.dir(outRoot)
    doLast {
        val baseDir = outRoot.get().asFile
        val ambDir = File(baseDir, "ambient").apply { mkdirs() }
        val irDir = File(baseDir, "ir").apply { mkdirs() }
        val calDir = File(baseDir, "calibration").apply { mkdirs() }

        val sampleRate = 48_000
        val channels = 2
        val bitsPerSample = 16
        val bytesPerFrame = channels * (bitsPerSample / 8)
        val chunkFrames = 8192
        val chunkBuf = ByteArray(chunkFrames * bytesPerFrame)

        fun writeLeInt(out: OutputStream, v: Int) {
            out.write(v and 0xFF)
            out.write((v ushr 8) and 0xFF)
            out.write((v ushr 16) and 0xFF)
            out.write((v ushr 24) and 0xFF)
        }

        fun writeLeShort(out: OutputStream, v: Int) {
            out.write(v and 0xFF)
            out.write((v ushr 8) and 0xFF)
        }

        fun synthesizeWav(target: File, durationSec: Int, generator: (Int, Int, DoubleArray) -> Unit) {
            val totalFrames = durationSec * sampleRate
            val dataBytes = totalFrames * bytesPerFrame
            if (target.exists() && target.length() == (dataBytes + 44).toLong()) return
            BufferedOutputStream(FileOutputStream(target), 65536).use { out ->
                out.write("RIFF".toByteArray(Charsets.US_ASCII))
                writeLeInt(out, 36 + dataBytes)
                out.write("WAVE".toByteArray(Charsets.US_ASCII))
                out.write("fmt ".toByteArray(Charsets.US_ASCII))
                writeLeInt(out, 16)
                writeLeShort(out, 1)
                writeLeShort(out, channels)
                writeLeInt(out, sampleRate)
                writeLeInt(out, sampleRate * bytesPerFrame)
                writeLeShort(out, bytesPerFrame)
                writeLeShort(out, bitsPerSample)
                out.write("data".toByteArray(Charsets.US_ASCII))
                writeLeInt(out, dataBytes)

                val pair = DoubleArray(2)
                var frame = 0
                while (frame < totalFrames) {
                    val count = minOf(chunkFrames, totalFrames - frame)
                    var off = 0
                    for (i in 0 until count) {
                        val idx = frame + i
                        generator(idx, totalFrames, pair)
                        val l = (pair[0].coerceIn(-1.0, 1.0) * 32767.0).toInt()
                        val r = (pair[1].coerceIn(-1.0, 1.0) * 32767.0).toInt()
                        chunkBuf[off++] = (l and 0xFF).toByte()
                        chunkBuf[off++] = ((l ushr 8) and 0xFF).toByte()
                        chunkBuf[off++] = (r and 0xFF).toByte()
                        chunkBuf[off++] = ((r ushr 8) and 0xFF).toByte()
                    }
                    out.write(chunkBuf, 0, off)
                    frame += count
                }
            }
        }

        fun nextRand(seedRef: LongArray): Double {
            var x = seedRef[0]
            x = x xor (x shl 13)
            x = x xor (x ushr 7)
            x = x xor (x shl 17)
            seedRef[0] = x
            return ((x ushr 11).toDouble() / (1L shl 53).toDouble()) * 2.0 - 1.0
        }

        val twoPi = 2.0 * Math.PI

        data class AmbSpec(val name: String, val mode: Int, val fL: Double, val fR: Double, val lp: Double)
        val ambSpecs = listOf(
            AmbSpec("monsoon_rain.wav", 0, 0.14, 0.17, 0.22),
            AmbSpec("vinyl_crackle.wav", 1, 0.08, 0.09, 0.16),
            AmbSpec("tape_hiss.wav", 2, 60.0, 60.2, 0.35),
            AmbSpec("ocean_surf.wav", 3, 0.11, 0.09, 0.08),
            AmbSpec("forest_wind.wav", 3, 0.18, 0.23, 0.12),
            AmbSpec("cafe_ambience.wav", 0, 0.25, 0.31, 0.14),
            AmbSpec("distant_thunder.wav", 3, 0.07, 0.05, 0.04),
            AmbSpec("binaural_40hz_focus.wav", 4, 200.0, 240.0, 0.10),
            AmbSpec("alpha_10hz_calm.wav", 4, 174.0, 184.0, 0.10),
            AmbSpec("theta_6hz_sleep.wav", 4, 136.1, 142.1, 0.08),
            AmbSpec("warm_analog_pad.wav", 5, 110.0, 164.81, 0.10),
            AmbSpec("pink_noise.wav", 0, 0.0, 0.0, 0.18),
            AmbSpec("brown_noise.wav", 0, 0.0, 0.0, 0.035),
            AmbSpec("orbital_cabin.wav", 5, 55.0, 82.41, 0.06),
        )
        ambSpecs.forEachIndexed { idx, sp ->
            val seed = longArrayOf(0x4E3779B97F4A7C15L xor ((idx + 1).toLong() * 0x3F58476D1CE4E5B9L))
            var lpL = 0.0
            var lpR = 0.0
            synthesizeWav(File(ambDir, sp.name), 85) { n, total, out ->
                val t = n.toDouble() / sampleRate.toDouble()
                val wL = nextRand(seed)
                val wR = nextRand(seed)
                lpL += sp.lp * (wL - lpL)
                lpR += sp.lp * (wR - lpR)
                val fade = when {
                    n < 4800 -> n / 4800.0
                    n > total - 4800 -> (total - n) / 4800.0
                    else -> 1.0
                }
                when (sp.mode) {
                    0 -> { out[0] = lpL * 0.42 * fade; out[1] = lpR * 0.42 * fade }
                    1 -> {
                        val pop = if (nextRand(seed) > 0.9985) nextRand(seed) * 0.55 else 0.0
                        out[0] = (lpL * 0.18 + pop) * fade
                        out[1] = (lpR * 0.18 + pop * 0.7) * fade
                    }
                    2 -> {
                        val hum = Math.sin(twoPi * sp.fL * t) * 0.025
                        out[0] = (lpL * 0.24 + hum) * fade
                        out[1] = (lpR * 0.24 + hum) * fade
                    }
                    3 -> {
                        val envL = 0.45 + 0.55 * (0.5 + 0.5 * Math.sin(twoPi * sp.fL * t))
                        val envR = 0.45 + 0.55 * (0.5 + 0.5 * Math.sin(twoPi * sp.fR * t + 0.9))
                        out[0] = lpL * 0.55 * envL * fade
                        out[1] = lpR * 0.55 * envR * fade
                    }
                    4 -> {
                        out[0] = (Math.sin(twoPi * sp.fL * t) * 0.28 + lpL * 0.05) * fade
                        out[1] = (Math.sin(twoPi * sp.fR * t) * 0.28 + lpR * 0.05) * fade
                    }
                    else -> {
                        val h1 = Math.sin(twoPi * sp.fL * t) * 0.20
                        val h2 = Math.sin(twoPi * sp.fR * t) * 0.14
                        val h3 = Math.sin(twoPi * (sp.fL * 2.0) * t) * 0.07
                        out[0] = (h1 + h2 + h3 + lpL * 0.06) * fade
                        out[1] = (h1 + h2 * 0.92 + h3 + lpR * 0.06) * fade
                    }
                }
            }
        }

        val irNames = listOf(
            "tokyo_jazz_club.wav" to 1.8,
            "vienna_concert_hall.wav" to 3.4,
            "abbey_plate_studio.wav" to 2.1,
            "berlin_concrete_warehouse.wav" to 2.9,
            "kyoto_wood_pavilion.wav" to 1.5,
            "cathedral_nave.wav" to 4.2,
            "spring_tank_63.wav" to 1.6,
            "car_cabin_reference.wav" to 0.7,
            "mastering_control_room.wav" to 0.9,
            "seoul_arena_live.wav" to 3.6,
            "bedroom_lofi_booth.wav" to 0.8,
            "subterranean_chamber.wav" to 3.1,
            "broadcast_vocal_booth.wav" to 0.6,
            "vinyl_listening_lounge.wav" to 1.3,
            "dolby_stage_wide.wav" to 2.4,
            "neon_club_mainroom.wav" to 2.6,
        )
        irNames.forEachIndexed { idx, (name, rt60) ->
            val seed = longArrayOf(0x632BE59BD9B4E019L xor ((idx + 11).toLong() * 0x243F6A8885A308D3L))
            var lpL = 0.0
            var lpR = 0.0
            synthesizeWav(File(irDir, name), 20) { n, _, out ->
                val t = n.toDouble() / sampleRate.toDouble()
                val decay = Math.exp(-6.907755 * t / rt60)
                val wL = nextRand(seed)
                val wR = nextRand(seed)
                lpL += 0.25 * (wL - lpL)
                lpR += 0.25 * (wR - lpR)
                val direct = if (n == 0) 0.9 else 0.0
                out[0] = direct + lpL * decay * 0.45
                out[1] = direct + lpR * decay * 0.45
            }
        }

        val calSpecs = listOf(
            "log_sweep_20hz_20khz.wav" to 0,
            "sub_bass_20hz_120hz.wav" to 1,
            "channel_left_right_id.wav" to 2,
            "phase_polarity_check.wav" to 3,
            "reference_1khz_0dbfs.wav" to 4,
            "reference_440hz_concert.wav" to 5,
            "pink_noise_burnin.wav" to 6,
            "white_noise_transient.wav" to 7,
            "stereo_imaging_pan.wav" to 8,
            "dynamic_range_steps.wav" to 9,
        )
        calSpecs.forEachIndexed { idx, (name, kind) ->
            val seed = longArrayOf(0x14057B7EF767814FL xor ((idx + 31).toLong() * 0x517CC1B727220A95L))
            var lp = 0.0
            synthesizeWav(File(calDir, name), 20) { n, total, out ->
                val t = n.toDouble() / sampleRate.toDouble()
                val dur = total.toDouble() / sampleRate.toDouble()
                when (kind) {
                    0 -> {
                        val k = Math.log(20000.0 / 20.0) / dur
                        val ph = twoPi * 20.0 * (Math.exp(k * t) - 1.0) / k
                        val s = Math.sin(ph) * 0.55
                        out[0] = s; out[1] = s
                    }
                    1 -> {
                        val f = 20.0 + (100.0 * (t / dur))
                        val s = Math.sin(twoPi * f * t) * 0.65
                        out[0] = s; out[1] = s
                    }
                    2 -> {
                        val s = Math.sin(twoPi * 660.0 * t) * 0.5
                        if ((t.toInt() % 2) == 0) { out[0] = s; out[1] = 0.0 } else { out[0] = 0.0; out[1] = s }
                    }
                    3 -> {
                        val s = Math.sin(twoPi * 250.0 * t) * 0.55
                        val inv = if (t > dur * 0.5) -1.0 else 1.0
                        out[0] = s; out[1] = s * inv
                    }
                    4 -> { val s = Math.sin(twoPi * 1000.0 * t) * 0.5; out[0] = s; out[1] = s }
                    5 -> { val s = Math.sin(twoPi * 440.0 * t) * 0.5; out[0] = s; out[1] = s }
                    6 -> { lp += 0.16 * (nextRand(seed) - lp); out[0] = lp * 0.5; out[1] = lp * 0.5 }
                    7 -> { val s = nextRand(seed) * 0.35; out[0] = s; out[1] = s }
                    8 -> {
                        val pan = 0.5 + 0.5 * Math.sin(twoPi * 0.35 * t)
                        val s = Math.sin(twoPi * 523.25 * t) * 0.5
                        out[0] = s * (1.0 - pan); out[1] = s * pan
                    }
                    else -> {
                        val step = ((t / dur) * 5.0).toInt().coerceIn(0, 4)
                        val gain = Math.pow(10.0, (-step * 6.0) / 20.0) * 0.6
                        val s = Math.sin(twoPi * 880.0 * t) * gain
                        out[0] = s; out[1] = s
                    }
                }
            }
        }
    }
}

tasks.named("preBuild") {
    dependsOn(generateBounzeOfflineStudioPacks)
}
