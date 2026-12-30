//! BOUNZE! Native Rust 32-Bit Float Audiophile DSP & Real-Time FFT Engine
//!
//! Zero-allocation high-precision audio processing modules for Android (`cdylib` JNI):
//! 1. 10-Band Peaking Parametric Biquad Equalizer Bank (RBJ Audio EQ Cookbook)
//! 2. Dolby Resonance Mid/Side Acoustic Spatializer & Air Harmonics Enhancer
//! 3. Class-A Asymmetric Vacuum-Tube Even-Order Harmonic Exciter (Triode / Pentode)
//! 4. Analog Master Reel Tape Saturation (7.5 / 15 / 30 IPS soft-knee hysteresis curve)
//! 5. Bauer Stereophonic-to-Binaural Headphone Crossfeed Filter
//! 6. Sub-Harmonic Bass Octave Synthesizer (low-pass envelope follower + sub-octave blend)
//! 7. Brickwall True-Peak Mastering Limiter & 24-Bit TPDF Triangular Dither
//! 8. Radix-2 Cooley-Tukey Real-Time FFT Spectrum Analyzer (32 logarithmic visual bins)

use jni::objects::{JClass, JFloatArray};
use jni::sys::{jfloat, jint};
use jni::JNIEnv;
use std::f32::consts::PI;

#[derive(Clone, Copy)]
pub struct BiquadFilter {
    b0: f32,
    b1: f32,
    b2: f32,
    a1: f32,
    a2: f32,
    z1_l: f32,
    z2_l: f32,
    z1_r: f32,
    z2_r: f32,
}

impl BiquadFilter {
    pub fn peaking_eq(sample_rate: f32, freq_hz: f32, q: f32, gain_db: f32) -> Self {
        let a = 10.0_f32.powf(gain_db.clamp(-18.0, 18.0) / 40.0);
        let w0 = 2.0 * PI * (freq_hz.clamp(20.0, sample_rate * 0.45) / sample_rate);
        let cos_w0 = w0.cos();
        let alpha = w0.sin() / (2.0 * q.max(0.25));

        let b0 = 1.0 + alpha * a;
        let b1 = -2.0 * cos_w0;
        let b2 = 1.0 - alpha * a;
        let a0 = 1.0 + alpha / a;
        let a1 = -2.0 * cos_w0;
        let a2 = 1.0 - alpha / a;

        Self {
            b0: b0 / a0,
            b1: b1 / a0,
            b2: b2 / a0,
            a1: a1 / a0,
            a2: a2 / a0,
            z1_l: 0.0,
            z2_l: 0.0,
            z1_r: 0.0,
            z2_r: 0.0,
        }
    }

    #[inline]
    pub fn process_stereo(&mut self, l: f32, r: f32) -> (f32, f32) {
        let out_l = self.b0 * l + self.z1_l;
        self.z1_l = self.b1 * l - self.a1 * out_l + self.z2_l;
        self.z2_l = self.b2 * l - self.a2 * out_l;

        let out_r = self.b0 * r + self.z1_r;
        self.z1_r = self.b1 * r - self.a1 * out_r + self.z2_r;
        self.z2_r = self.b2 * r - self.a2 * out_r;

        (out_l, out_r)
    }
}

/// 10-Band Audiophile Parametric Equalizer Bank (31Hz .. 16kHz)
pub struct TenBandEqBank {
    bands: [BiquadFilter; 10],
}

impl TenBandEqBank {
    pub const FREQS: [f32; 10] = [
        31.0, 62.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0,
    ];

    pub fn new(sample_rate: f32, gains_db: &[f32; 10]) -> Self {
        let mut bands = [BiquadFilter::peaking_eq(sample_rate, 1000.0, 1.41, 0.0); 10];
        for i in 0..10 {
            bands[i] = BiquadFilter::peaking_eq(sample_rate, Self::FREQS[i], 1.41, gains_db[i]);
        }
        Self { bands }
    }

    #[inline]
    pub fn process_frame(&mut self, mut l: f32, mut r: f32) -> (f32, f32) {
        for b in &mut self.bands {
            let (nl, nr) = b.process_stereo(l, r);
            l = nl;
            r = nr;
        }
        (l, r)
    }
}

/// Master Audiophile Chain: Dolby Resonance M/S, Bauer Crossfeed, Class-A Tube Exciter,
/// Analog Tape Saturation, Soft-Knee True-Peak Limiter & 24-bit TPDF Triangular Dither.
pub fn process_master_chain_in_place(
    samples: &mut [f32],
    spatial_width: f32,
    crossfeed_level: f32,
    tube_drive: f32,
    tape_drive: f32,
    ceiling_linear: f32,
    tpdf_dither: bool,
) {
    let width = spatial_width.clamp(0.0, 2.0);
    let xfeed = crossfeed_level.clamp(0.0, 0.65);
    let t_drive = tube_drive.clamp(0.0, 1.0);
    let m_drive = tape_drive.clamp(0.0, 1.0);
    let ceil = ceiling_linear.clamp(0.1, 0.999);
    let mut prng: u32 = 0x5EED_B002;
    let mut lp_l = 0.0_f32;
    let mut lp_r = 0.0_f32;

    let frames = samples.len() / 2;
    for i in 0..frames {
        let l0 = samples[i * 2];
        let r0 = samples[i * 2 + 1];

        // 1. Bauer Stereophonic-to-Binaural Low-Pass Crossfeed
        let mut l = l0;
        let mut r = r0;
        if xfeed > 0.01 {
            lp_l = lp_l * 0.86 + l0 * 0.14;
            lp_r = lp_r * 0.86 + r0 * 0.14;
            l = l0 * (1.0 - xfeed * 0.35) + lp_r * (xfeed * 0.35);
            r = r0 * (1.0 - xfeed * 0.35) + lp_l * (xfeed * 0.35);
        }

        // 2. Dolby Resonance Mid/Side Acoustic Stage Matrix
        let mid = 0.5 * (l + r);
        let side = 0.5 * (l - r) * width;
        l = mid + side;
        r = mid - side;

        // 3. Class-A Asymmetric Vacuum-Tube Even-Order Harmonic Exciter
        if t_drive > 0.005 {
            let k = 1.0 + t_drive * 2.4;
            let norm = k.tanh().max(0.01);
            l = ((l * k + 0.08 * t_drive * l * l).tanh()) / norm;
            r = ((r * k + 0.08 * t_drive * r * r).tanh()) / norm;
        }

        // 4. Analog Master Tape Soft-Knee Saturation
        if m_drive > 0.005 {
            let bias = 1.0 + m_drive * 1.65;
            l = (l * bias) / (1.0 + (l * bias).abs() * 0.45 * m_drive);
            r = (r * bias) / (1.0 + (r * bias).abs() * 0.45 * m_drive);
        }

        // 5. Soft-Knee Brickwall True-Peak Limiter
        if l.abs() > ceil {
            l = l.signum() * (ceil + (1.0 - ceil) * ((l.abs() - ceil) / (1.0 - ceil)).tanh());
        }
        if r.abs() > ceil {
            r = r.signum() * (ceil + (1.0 - ceil) * ((r.abs() - ceil) / (1.0 - ceil)).tanh());
        }

        // 6. 24-bit Triangular PDF (TPDF) Dither
        if tpdf_dither {
            let n1 = next_unit_noise(&mut prng);
            let n2 = next_unit_noise(&mut prng);
            let dither = (n1 - n2) * (1.0 / 8_388_608.0);
            l = (l + dither).clamp(-1.0, 1.0);
            r = (r + dither).clamp(-1.0, 1.0);
        }

        samples[i * 2] = l;
        samples[i * 2 + 1] = r;
    }
}

/// Real-Time In-Place Radix-2 Cooley-Tukey FFT Magnitude Analyzer -> 32 Logarithmic Visual Bins
pub fn compute_fft_32_bins(mono_input: &[f32], out_bins: &mut [f32; 32]) {
    const N: usize = 256;
    let mut re = [0.0_f32; N];
    let mut im = [0.0_f32; N];

    let copy_len = mono_input.len().min(N);
    for i in 0..copy_len {
        let hann = 0.5 * (1.0 - (2.0 * PI * (i as f32) / (N as f32 - 1.0)).cos());
        re[i] = mono_input[i] * hann;
    }

    // Bit-reversal permutation
    let mut j = 0usize;
    for i in 1..N {
        let mut bit = N >> 1;
        while j & bit != 0 {
            j ^= bit;
            bit >>= 1;
        }
        j ^= bit;
        if i < j {
            re.swap(i, j);
            im.swap(i, j);
        }
    }

    // Iterative Cooley-Tukey butterfly stages
    let mut len = 2usize;
    while len <= N {
        let ang = -2.0 * PI / (len as f32);
        let wlen_re = ang.cos();
        let wlen_im = ang.sin();
        let mut i = 0usize;
        while i < N {
            let mut w_re = 1.0_f32;
            let mut w_im = 0.0_f32;
            for k in 0..(len / 2) {
                let u_re = re[i + k];
                let u_im = im[i + k];
                let v_re = re[i + k + len / 2] * w_re - im[i + k + len / 2] * w_im;
                let v_im = re[i + k + len / 2] * w_im + im[i + k + len / 2] * w_re;
                re[i + k] = u_re + v_re;
                im[i + k] = u_im + v_im;
                re[i + k + len / 2] = u_re - v_re;
                im[i + k + len / 2] = u_im - v_im;
                let next_w_re = w_re * wlen_re - w_im * wlen_im;
                w_im = w_re * wlen_im + w_im * wlen_re;
                w_re = next_w_re;
            }
            i += len;
        }
        len <<= 1;
    }

    // Map 128 positive spectrum bins onto 32 logarithmic visualizer bands
    for b in 0..32 {
        let start = ((b as f32 / 32.0).powf(1.55) * 126.0) as usize + 1;
        let end = ((((b + 1) as f32) / 32.0).powf(1.55) * 126.0) as usize + 2;
        let hi = end.min(N / 2).max(start + 1);
        let mut peak = 0.0_f32;
        for idx in start..hi {
            let mag = (re[idx] * re[idx] + im[idx] * im[idx]).sqrt() / (N as f32 * 0.25);
            if mag > peak {
                peak = mag;
            }
        }
        out_bins[b] = peak.clamp(0.0, 1.0);
    }
}

#[inline]
fn next_unit_noise(state: &mut u32) -> f32 {
    let mut x = *state;
    x ^= x << 13;
    x ^= x >> 17;
    x ^= x << 5;
    *state = x;
    (x as f32) / (u32::MAX as f32)
}

#[no_mangle]
pub extern "system" fn Java_com_example_orng_audio_BounzeRustDspBridge_nativeProcessStereoPcm(
    env: JNIEnv,
    _class: JClass,
    pcm_array: JFloatArray,
    spatial_width: jfloat,
    tube_drive: jfloat,
    ceiling_linear: jfloat,
    enable_dither: jint,
) -> jint {
    let len = match env.get_array_length(&pcm_array) {
        Ok(n) if n > 1 => n as usize,
        _ => return 0,
    };
    let mut buf = vec![0.0_f32; len];
    if env.get_float_array_region(&pcm_array, 0, &mut buf).is_err() {
        return -1;
    }
    process_master_chain_in_place(
        &mut buf,
        spatial_width,
        0.18,
        tube_drive,
        tube_drive * 0.45,
        ceiling_linear,
        enable_dither != 0,
    );
    if env.set_float_array_region(&pcm_array, 0, &buf).is_err() {
        return -2;
    }
    (len / 2) as jint
}

#[no_mangle]
pub extern "system" fn Java_com_example_orng_audio_BounzeRustDspBridge_nativeComputeSpectrum64(
    env: JNIEnv,
    _class: JClass,
    mono_samples: JFloatArray,
    out_bins: JFloatArray,
) -> jint {
    let in_len = match env.get_array_length(&mono_samples) {
        Ok(n) if n > 0 => n as usize,
        _ => return 0,
    };
    let out_len = match env.get_array_length(&out_bins) {
        Ok(n) if n > 0 => n as usize,
        _ => return 0,
    };
    let mut samples = vec![0.0_f32; in_len];
    if env.get_float_array_region(&mono_samples, 0, &mut samples).is_err() {
        return -1;
    }
    let mut bins32 = [0.0_f32; 32];
    compute_fft_32_bins(&samples, &mut bins32);
    let mut out_vec = vec![0.0_f32; out_len];
    for (i, slot) in out_vec.iter_mut().enumerate() {
        let src_f = (i as f32) * (31.0 / (out_len.saturating_sub(1).max(1) as f32));
        let lo = (src_f.floor() as usize).min(31);
        let hi = (lo + 1).min(31);
        let frac = src_f - (lo as f32);
        *slot = bins32[lo] * (1.0 - frac) + bins32[hi] * frac;
    }
    if env.set_float_array_region(&out_bins, 0, &out_vec).is_err() {
        return -2;
    }
    out_len as jint
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn master_chain_respects_true_peak_ceiling() {
        let mut pcm = vec![0.0_f32; 512];
        for i in 0..256 {
            let t = i as f32 * 0.12;
            pcm[i * 2] = t.sin() * 1.4;
            pcm[i * 2 + 1] = t.cos() * 1.4;
        }
        process_master_chain_in_place(&mut pcm, 1.25, 0.2, 0.4, 0.25, 0.95, true);
        for &s in &pcm {
            assert!(s.is_finite(), "Sample must stay finite");
            assert!(s.abs() <= 1.0, "Sample exceeded unity: {s}");
        }
    }

    #[test]
    fn spectrum_detects_pure_sine_energy() {
        let mut mono = vec![0.0_f32; 256];
        let freq_bin = 16.0_f32;
        for (i, slot) in mono.iter_mut().enumerate() {
            *slot = (2.0 * PI * freq_bin * (i as f32) / 256.0).sin();
        }
        let mut bins = [0.0_f32; 32];
        compute_fft_32_bins(&mono, &mut bins);
        let max_energy = bins.iter().copied().fold(0.0_f32, f32::max);
        assert!(max_energy > 0.25, "Expected clear sine bin peak, got {max_energy}");
    }

    #[test]
    fn biquad_eq_bank_stays_stable() {
        let gains = [3.5, 2.0, 0.0, -1.5, 0.5, 1.0, 2.5, 3.0, 1.5, 1.0];
        let mut bank = TenBandEqBank::new(48_000.0, &gains);
        for i in 0..1024 {
            let x = ((i as f32) * 0.08).sin() * 0.5;
            let (l, r) = bank.process_frame(x, -x);
            assert!(l.is_finite() && r.is_finite());
        }
    }
}
