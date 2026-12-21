import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Every generated APK/AAB is named BOUNZE!-debug.apk / BOUNZE!-release.apk
base {
    archivesName.set("BOUNZE!")
}

android {
    namespace = "com.example"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.minjeuuu.bounze"
        minSdk = 24
        targetSdk = 35
        versionCode = 409
        versionName = "1.3.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }

        create("release") {
            val envPath = System.getenv("KEYSTORE_FILE")
                ?: System.getenv("KEYSTORE_PATH")
                ?: "${rootDir}/my-upload-key.jks"
            val candidateFile = file(envPath)
            val envStorePass = System.getenv("KEYSTORE_PASSWORD")
                ?: System.getenv("STORE_PASSWORD")
                ?: ""
            val envKeyAlias = System.getenv("KEY_ALIAS") ?: "bounze"
            val envKeyPass = System.getenv("KEY_PASSWORD") ?: envStorePass

            if (candidateFile.exists() && envStorePass.isNotBlank()) {
                storeFile = candidateFile
                storePassword = envStorePass
                keyAlias = envKeyAlias
                keyPassword = envKeyPass
            } else {
                storeFile = file("${rootDir}/debug.keystore")
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        release {
            isCrunchPngs = false
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debugConfig")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/LICENSE*",
                "/META-INF/NOTICE*",
                "/META-INF/DEPENDENCIES"
            )
        }
    }

    androidResources {
        noCompress += listOf("wav", "pcm")
    }

    sourceSets {
        getByName("main") {
            assets.srcDir(layout.buildDirectory.dir("generated/assets/bounzeStudioPacks"))
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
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
                writeLeShort(out, 1) // PCM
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

        // Fast xorshift64 deterministic PRNG for rich acoustic noise shaping
        fun nextRand(seedRef: LongArray): Double {
            var x = seedRef[0]
            x = x xor (x shl 13)
            x = x xor (x ushr 7)
            x = x xor (x shl 17)
            seedRef[0] = x
            return ((x ushr 11).toDouble() / (1L shl 53).toDouble()) * 2.0 - 1.0
        }

        val twoPi = 2.0 * Math.PI

        // 1. 14 Seamless 48 kHz Stereo Focus Soundscapes (85 seconds each = ~228 MB)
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
                        val hum = Math.sin(twoPi * sp.fL * t) * 0.03
                        out[0] = (lpL * 0.24 + hum) * fade
                        out[1] = (lpR * 0.24 + hum) * fade
                    }
                    3 -> {
                        val swellL = 0.35 + 0.65 * (0.5 + 0.5 * Math.sin(twoPi * sp.fL * t))
                        val swellR = 0.35 + 0.65 * (0.5 + 0.5 * Math.sin(twoPi * sp.fR * t + 0.7))
                        out[0] = lpL * 0.55 * swellL * fade
                        out[1] = lpR * 0.55 * swellR * fade
                    }
                    4 -> {
                        val lTone = Math.sin(twoPi * sp.fL * t) * 0.24
                        val rTone = Math.sin(twoPi * sp.fR * t) * 0.24
                        out[0] = (lTone + lpL * 0.14) * fade
                        out[1] = (rTone + lpR * 0.14) * fade
                    }
                    else -> {
                        val drift = 0.7 + 0.3 * Math.sin(twoPi * 0.08 * t)
                        val lPad = (Math.sin(twoPi * sp.fL * t) * 0.18 + Math.sin(twoPi * sp.fL * 1.5 * t) * 0.10) * drift
                        val rPad = (Math.sin(twoPi * sp.fR * t) * 0.18 + Math.sin(twoPi * sp.fR * 1.25 * t) * 0.10) * drift
                        out[0] = (lPad + lpL * 0.12) * fade
                        out[1] = (rPad + lpR * 0.12) * fade
                    }
                }
            }
        }

        // 2. 16 Studio Convolution Reverb Impulse Responses (12 seconds each = ~36.9 MB)
        val irSpecs = listOf(
            "grand_concert_hall.wav" to 2.4, "abbey_studio_room.wav" to 1.2, "tokyo_jazz_club.wav" to 0.9,
            "emt140_plate.wav" to 1.8, "spring_tank.wav" to 1.1, "cathedral_nave.wav" to 4.2,
            "vinyl_listening_room.wav" to 0.55, "warehouse_club.wav" to 2.1, "vocal_booth.wav" to 0.35,
            "stadium_dome.wav" to 3.4, "chamber_chapel.wav" to 1.9, "car_cabin.wav" to 0.28,
            "canyon_echo.wav" to 3.1, "dub_tape_chamber.wav" to 1.5, "mastering_suite.wav" to 0.42,
            "shimmer_cloud.wav" to 3.8,
        )
        irSpecs.forEachIndexed { idx, (name, rt60) ->
            val seed = longArrayOf(0x517CC1B727220A95L xor ((idx + 17).toLong() * 0x24D049BB133111EBL))
            var lpL = 0.0
            var lpR = 0.0
            synthesizeWav(File(irDir, name), 12) { n, _, out ->
                val t = n.toDouble() / sampleRate.toDouble()
                val env = Math.exp(-6.91 * t / rt60)
                val damping = (0.45 * env + 0.04).coerceIn(0.03, 0.5)
                lpL += damping * (nextRand(seed) - lpL)
                lpR += damping * (nextRand(seed) - lpR)
                val early = if (n == 0) 0.92 else if (n == 240 + idx * 37) 0.45 else 0.0
                out[0] = (early + lpL * env * 0.65).coerceIn(-0.98, 0.98)
                out[1] = (early + lpR * env * 0.65).coerceIn(-0.98, 0.98)
            }
        }

        // 3. 10 Audiophile Headphone/IEM/DAC Calibration Reference Sweeps (25 seconds each = ~48 MB)
        val calNames = listOf(
            "log_sweep_20_20k.wav", "stereo_lr_check.wav", "phase_polarity.wav", "sub_bass_steps.wav",
            "ref_1khz_tone.wav", "dynamic_range.wav", "burnin_pink.wav", "burnin_white.wav",
            "crosstalk_test.wav", "transient_snap.wav",
        )
        calNames.forEachIndexed { idx, name ->
            val seed = longArrayOf(0x56E8FEB86659FD93L xor ((idx + 33).toLong() * 0x25A3564E27F8862DL))
            var lpL = 0.0
            var lpR = 0.0
            synthesizeWav(File(calDir, name), 25) { n, total, out ->
                val t = n.toDouble() / sampleRate.toDouble()
                val frac = n.toDouble() / total.toDouble()
                when (idx) {
                    0 -> { // 20 Hz -> 20 kHz logarithmic sweep
                        val k = Math.log(20_000.0 / 20.0)
                        val phase = twoPi * 20.0 * (25.0 / k) * (Math.exp(k * frac) - 1.0)
                        val s = Math.sin(phase) * 0.35
                        out[0] = s; out[1] = s
                    }
                    1 -> { // Left / Center / Right 440Hz check
                        val s = Math.sin(twoPi * 440.0 * t) * 0.35
                        out[0] = if (frac < 0.33 || frac in 0.33..0.66) s else 0.0
                        out[1] = if (frac >= 0.33) s else 0.0
                    }
                    2 -> { // In-phase vs Out-of-phase polarity
                        val s = Math.sin(twoPi * 220.0 * t) * 0.35
                        out[0] = s
                        out[1] = if (frac < 0.5) s else -s
                    }
                    3 -> { // Sub-bass stepped sweep (20, 30, 40, 50, 60, 80, 100, 120 Hz)
                        val freqs = doubleArrayOf(20.0, 30.0, 40.0, 50.0, 60.0, 80.0, 100.0, 120.0)
                        val f = freqs[(frac * freqs.size).toInt().coerceIn(0, freqs.lastIndex)]
                        val s = Math.sin(twoPi * f * t) * 0.42
                        out[0] = s; out[1] = s
                    }
                    4 -> { // 1 kHz -12 dBFS pure sine
                        val s = Math.sin(twoPi * 1000.0 * t) * 0.2512
                        out[0] = s; out[1] = s
                    }
                    5 -> { // Dynamic range staircase (-48 dB to -3 dB)
                        val step = (frac * 8.0).toInt().coerceIn(0, 7)
                        val db = -48.0 + step * 6.4
                        val amp = Math.pow(10.0, db / 20.0)
                        val s = Math.sin(twoPi * 523.25 * t) * amp
                        out[0] = s; out[1] = s
                    }
                    6 -> { // Pink burn-in
                        lpL += 0.16 * (nextRand(seed) - lpL)
                        lpR += 0.16 * (nextRand(seed) - lpR)
                        out[0] = lpL * 0.38; out[1] = lpR * 0.38
                    }
                    7 -> { // White wideband burn-in
                        out[0] = nextRand(seed) * 0.22; out[1] = nextRand(seed) * 0.22
                    }
                    8 -> { // Stereo crosstalk isolation
                        val s = Math.sin(twoPi * 880.0 * t) * 0.35
                        val leftHalf = ((t / 2.0).toInt() % 2) == 0
                        out[0] = if (leftHalf) s else 0.0
                        out[1] = if (!leftHalf) s else 0.0
                    }
                    else -> { // Impulse transient snap every 0.5s
                        val mod = n % (sampleRate / 2)
                        val s = if (mod < 32) Math.sin(twoPi * 2000.0 * (mod / sampleRate.toDouble())) * 0.75 * (1.0 - mod / 32.0) else 0.0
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

dependencies {
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("com.google.android.gms:play-services-auth:21.3.0")

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material3.windowsizeclass)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.hls)
    implementation(libs.androidx.media3.exoplayer.dash)
    implementation(libs.androidx.media3.datasource.okhttp)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.ui)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)

    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)

    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)

    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
}
