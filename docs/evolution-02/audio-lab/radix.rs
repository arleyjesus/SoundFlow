//! Offline mono measurement exercise, deliberately independent from the player.
use std::f64::consts::TAU;

fn spectrum(block: &[f64]) -> Vec<f64> {
    fn fft(z: &mut [(f64, f64)]) {
        let n = z.len();
        if n == 1 {
            return;
        }
        let mut parts: Vec<_> = z
            .iter()
            .step_by(2)
            .chain(z.iter().skip(1).step_by(2))
            .copied()
            .collect();
        let (even, odd) = parts.split_at_mut(n / 2);
        fft(even);
        fft(odd);
        for k in 0..n / 2 {
            let (s, c) = (-TAU * k as f64 / n as f64).sin_cos();
            let (a, b) = odd[k];
            let (r, i) = (a * c - b * s, a * s + b * c);
            z[k] = (even[k].0 + r, even[k].1 + i);
            z[k + n / 2] = (even[k].0 - r, even[k].1 - i);
        }
    }
    assert!(block.len().is_power_of_two() && block.len() > 1);
    let mut z: Vec<_> = block.iter().map(|x| (*x, 0.0)).collect();
    fft(&mut z);
    z.iter()
        .take(z.len() / 2 + 1)
        .map(|(r, i)| r.hypot(*i))
        .collect()
}

fn metrics(samples: &[f64]) -> Option<(f64, f64)> {
    if samples.is_empty() || samples.iter().any(|v| !v.is_finite() || v.abs() > 1.0) {
        return None;
    }
    Some((
        samples.iter().fold(0.0_f64, |a, x| a.max(x.abs())),
        (samples.iter().map(|x| x * x).sum::<f64>() / samples.len() as f64).sqrt(),
    ))
}

fn main() {
    let samples: Vec<_> = (0..1024)
        .map(|i| 0.5 * (TAU * 32.0 * i as f64 / 1024.0).sin())
        .collect();
    let (peak, rms) = metrics(&samples).unwrap();
    let s = spectrum(&samples);
    let (bin, _) = s
        .iter()
        .enumerate()
        .max_by(|a, b| a.1.total_cmp(b.1))
        .unwrap();
    assert_eq!(bin, 32);
    assert!((s[bin] - 256.0).abs() < 1e-6);
    assert!((rms - 0.5 / 2f64.sqrt()).abs() < 1e-9);
    assert_eq!(metrics(&[0.0; 1024]), Some((0.0, 0.0)));
    assert!(metrics(&[f64::NAN]).is_none() && metrics(&[]).is_none());
    println!(
        "n=1024 fs=48000 peak={peak} rms={rms:.6} crest_db={:.4} bin={bin} hz={} checks=ok",
        20.0 * (peak / rms).log10(),
        bin * 48000 / 1024
    );
}
