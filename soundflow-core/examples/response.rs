//! Emit measured, normalized responses from the production code, not a plot formula.
use soundflow_core::dsp::{Biquad, Block, Shape};
use std::f64::consts::{FRAC_1_SQRT_2, TAU};

fn main() {
    let rate = 48000;
    for (label, shape) in [
        ("LP", Shape::LowPass),
        ("HP", Shape::HighPass),
        ("Peak", Shape::Peak(6.)),
    ] {
        let mut f = Biquad::new(shape, rate, 1000., FRAC_1_SQRT_2).unwrap();
        let impulse: Vec<f64> = (0..4096)
            .map(|n| f.tick(if n == 0 { 1. } else { 0. }) as f64)
            .collect();
        for hz in (0..=180)
            .map(|i| 20. * 1000f64.powf(i as f64 / 180.))
            .chain([1000.])
        {
            let mut x = 0.;
            let mut y = 0.;
            for (n, sample) in impulse.iter().enumerate() {
                let (a, b) = (TAU * hz * n as f64 / rate as f64).sin_cos();
                x += b * sample;
                y += a * sample;
            }
            println!("{label},{hz:.5},{:.8}", 20. * x.hypot(y).log10());
        }
    }
    for amp in [0.01, 0.5, 0.9999] {
        let pcm: Vec<u8> = (0..4800)
            .flat_map(|n| {
                (((TAU * 1000. * n as f64 / 48000.).sin() * amp * 32767.).round() as i16)
                    .to_le_bytes()
            })
            .collect();
        for db in [-18., -6., 0., 6.] {
            let g = 10f32.powf(db / 20.);
            let mut out = vec![0; pcm.len()];
            let n = Block {
                channels: 1,
                float: false,
                from: g,
                to: g,
                ramp_frames: 0,
            }
            .render(&pcm, &mut out)
            .unwrap();
            let mut levels = [0.; 10];
            let mut error = 0.;
            for (i, (a, b)) in pcm
                .as_chunks::<2>()
                .0
                .iter()
                .zip(out.as_chunks::<2>().0)
                .enumerate()
            {
                let v = i16::from_le_bytes(*b) as f64;
                let ideal = i16::from_le_bytes(*a) as f64 * 10f64.powf(db as f64 / 20.);
                error += (v - ideal).powi(2);
                for (j, level) in levels.iter_mut().enumerate() {
                    *level += v * (TAU * (j + 1) as f64 * i as f64 / 48.).sin();
                }
            }
            let thd =
                levels[1..].iter().map(|v| v * v).sum::<f64>().sqrt() / levels[0].abs() * 100.;
            println!("gain,{amp},{db},{n},{:.6},{thd:.6}", (error / 4800.).sqrt());
        }
    }
}
