//! Bounded PCM analysis. No filesystem, player handles or persistent JNI references.
pub mod dsp;
mod eq_jni;
pub mod equalizer;
mod pcm_jni;
use jni_sys::{jclass, jfloatArray, jint, jshortArray, JNIEnv};
use rustfft::{num_complex::Complex32, Fft, FftPlanner};
use std::sync::{Arc, OnceLock};

pub const WINDOW: usize = 2048;
const LIMIT: usize = WINDOW * 16;
const SIZE: usize = 35;
struct Plan {
    fft: Arc<dyn Fft<f32>>,
    hann: Vec<f32>,
}
static PLAN: OnceLock<Plan> = OnceLock::new();

/// Results are normalized peak, RMS, strongest non-DC bin in Hz and 32 logarithmic band magnitudes.
pub fn inspect(pcm: &[i16], hz: i32) -> Option<[f32; SIZE]> {
    if !(8000..=384000).contains(&hz)
        || !(WINDOW..=LIMIT).contains(&pcm.len())
        || !pcm.len().is_multiple_of(WINDOW)
    {
        return None;
    }
    let plan = PLAN.get_or_init(|| Plan {
        fft: FftPlanner::new().plan_fft_forward(WINDOW),
        hann: (0..WINDOW)
            .map(|i| 0.5 - 0.5 * (std::f32::consts::TAU * i as f32 / WINDOW as f32).cos())
            .collect(),
    });
    let mut buf = vec![Complex32::default(); WINDOW];
    let mut work = vec![Complex32::default(); plan.fft.get_inplace_scratch_len()];
    let mut power = [0.0f32; WINDOW / 2 + 1];
    let mut out = [0.0f32; SIZE];
    let mut energy = 0.0f64;
    for frame in pcm.as_chunks::<WINDOW>().0 {
        for (i, &sample) in frame.iter().enumerate() {
            let x = f32::from(sample) / 32768.0;
            out[0] = out[0].max(x.abs());
            energy += f64::from(x) * f64::from(x);
            buf[i] = Complex32::new(x * plan.hann[i], 0.0)
        }
        plan.fft.process_with_scratch(&mut buf, &mut work);
        for (sum, value) in power.iter_mut().zip(&buf) {
            *sum += value.norm_sqr();
        }
    }
    out[1] = (energy / pcm.len() as f64).sqrt() as f32;
    let mut best = 0.0;
    for (i, &v) in power.iter().enumerate().skip(1) {
        let scale = if i == WINDOW / 2 { 2.0 } else { 4.0 };
        let mag = (v / (pcm.len() / WINDOW) as f32).sqrt() * scale / WINDOW as f32;
        let band = ((i as f32).log2() * 3.2).floor() as usize;
        let pos = 3 + band.min(31);
        out[pos] = out[pos].max(mag);
        if mag > best {
            best = mag;
            out[2] = i as f32 * hz as f32 / WINDOW as f32;
        }
    }
    Some(out)
}

/// # Safety
/// Called only by the VM with live local short[] and float[] references of the declared signature.
/// Region copies never pin the heap. No callbacks, pointers or references survive this call.
#[no_mangle]
pub unsafe extern "system" fn Java_sf_SignalCore_measure(
    env: *mut JNIEnv,
    _class: jclass,
    pcm: jshortArray,
    hz: jint,
    out: jfloatArray,
) -> jint {
    if env.is_null() || (*env).is_null() || pcm.is_null() || out.is_null() {
        return -1;
    }
    let j = &**env;
    let (Some(len), Some(get), Some(put), Some(exception)) = (
        j.GetArrayLength,
        j.GetShortArrayRegion,
        j.SetFloatArrayRegion,
        j.ExceptionCheck,
    ) else {
        return -1;
    };
    if exception(env) != 0 {
        return -1;
    }
    let n = len(env, pcm);
    if exception(env) != 0
        || n < WINDOW as i32
        || n > LIMIT as i32
        || len(env, out) != SIZE as i32
        || exception(env) != 0
    {
        return -2;
    }
    let run = std::panic::catch_unwind(|| {
        let mut data = vec![0i16; n as usize];
        get(env, pcm, 0, n, data.as_mut_ptr());
        if exception(env) != 0 {
            return -3;
        }
        let Some(result) = inspect(&data, hz) else {
            return -4;
        };
        put(env, out, 0, SIZE as i32, result.as_ptr());
        if exception(env) != 0 {
            -3
        } else {
            0
        }
    });
    run.unwrap_or(-5)
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn silence() {
        assert_eq!(inspect(&[0; WINDOW], 44100).unwrap(), [0.; SIZE]);
    }
    #[test]
    fn bounds() {
        for n in [0, WINDOW - 1, WINDOW + 1, LIMIT + 1] {
            assert!(inspect(&vec![1; n], 48000).is_none())
        }
        assert!(inspect(&[1; WINDOW], 0).is_none());
    }
    #[test]
    fn calibrated() {
        let pcm: Vec<_> = (0..LIMIT)
            .map(|i| ((std::f32::consts::TAU * i as f32 / 32.0).sin() * 16384.0).round() as i16)
            .collect();
        let v = inspect(&pcm, 48000).unwrap();
        assert_eq!(v[2], 1500.0);
        assert_eq!(v[0], 0.5);
        assert!((v[1] - 0.353553).abs() < 0.00005);
        assert!((v[22] - 0.5).abs() < 0.0001);
    }
    #[test]
    fn full_scale() {
        let v = inspect(&[i16::MIN; WINDOW], 8000).unwrap();
        assert_eq!(v[0], 1.0);
        assert_eq!(v[1], 1.0);
        assert!(v.iter().all(|x| x.is_finite()));
    }
    #[test]
    fn concurrent() {
        let threads: Vec<_> = (0..8)
            .map(|n| {
                std::thread::spawn(move || {
                    let p = vec![n * 215; WINDOW * 3];
                    for _ in 0..20 {
                        assert_eq!(inspect(&p, 44100).unwrap()[0], n as f32 * 215. / 32768.0)
                    }
                })
            })
            .collect();
        for t in threads {
            t.join().unwrap()
        }
    }
}
