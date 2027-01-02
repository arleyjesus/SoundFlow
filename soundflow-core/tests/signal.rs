use soundflow_core::dsp::{Biquad, Block, Shape};
use std::f64::consts::{FRAC_1_SQRT_2 as Q, TAU};

fn pcm() -> Block {
    Block {
        channels: 2,
        float: false,
        from: 1.,
        to: 1.,
        ramp_frames: 0,
    }
}

#[test]
fn pcm16_identity_all_codes_and_gain() {
    let data: Vec<u8> = (i16::MIN..=i16::MAX).flat_map(i16::to_le_bytes).collect();
    for chunk in data.chunks(16384) {
        let mut dst = vec![0; chunk.len()];
        assert_eq!(pcm().render(chunk, &mut dst), Some(0));
        assert_eq!(&dst, chunk);
        for db in [-18., -6., 3., 6.] {
            let gain = 10f64.powf(db / 20.);
            let stage = Block {
                to: gain as f32,
                ..pcm()
            };
            let count = stage.render(chunk, &mut dst).unwrap();
            let mut clipped = 0;
            for (a, b) in chunk.as_chunks::<2>().0.iter().zip(dst.as_chunks::<2>().0) {
                let x = i16::from_le_bytes([a[0], a[1]]) as f64 * gain;
                if !(-32768.0..=32767.0).contains(&x) {
                    clipped += 1;
                }
                assert!((x.round() as i16).abs_diff(i16::from_le_bytes([b[0], b[1]])) <= 1);
            }
            assert_eq!(count, clipped);
        }
    }
}

#[test]
fn monotone_stereo_ramp_and_chunk_boundary() {
    let mut gain = 1.;
    let mut left = 960;
    let mut frame = 0;
    for n in [100, 63, 255, 128, 512] {
        let mut out = vec![0; n * 4];
        let block = Block {
            from: gain,
            to: 0.25,
            ramp_frames: left,
            ..pcm()
        };
        assert_eq!(
            block.render(&12000i16.to_le_bytes().repeat(n * 2), &mut out),
            Some(0)
        );
        for pair in out.as_chunks::<4>().0 {
            frame += 1;
            assert_eq!(&pair[..2], &pair[2..]);
            let y = i16::from_le_bytes([pair[0], pair[1]]);
            assert!(
                y.abs_diff((12000. - 9000. * frame.min(960) as f32 / 960.).round() as i16) <= 1
            );
        }
        gain += (0.25 - gain) * (n.min(left) as f32 / left as f32);
        left = left.saturating_sub(n);
    }
}

#[test]
fn errors_and_nonfinite() {
    let mut out = [11; 16];
    let input = [0; 16];
    for invalid in [
        Block {
            channels: 0,
            ..pcm()
        },
        Block {
            to: f32::NAN,
            ..pcm()
        },
        Block {
            from: f32::INFINITY,
            ..pcm()
        },
        Block { to: 2.1, ..pcm() },
        Block {
            ramp_frames: 7681,
            ..pcm()
        },
    ] {
        assert!(invalid.render(&input, &mut out).is_none());
    }
    assert!(pcm().render(&input[..7], &mut out[..7]).is_none());
    assert!(pcm().render(&input, &mut out[..8]).is_none());
    assert_eq!(out, [11; 16]);
    let xs = [f32::NAN, f32::INFINITY, -1.2, 0.125]
        .map(f32::to_le_bytes)
        .concat();
    assert_eq!(
        Block {
            float: true,
            channels: 1,
            ..pcm()
        }
        .render(&xs, &mut out),
        Some(3)
    );
    assert_eq!(
        out.to_vec(),
        [0f32, 0., -1., 0.125].map(f32::to_le_bytes).concat()
    );
}

fn response(shape: Shape, rate: u32, frequency: f64) -> f64 {
    let mut f = Biquad::new(shape, rate, 1000., Q).unwrap();
    let mut acc = 0.;
    for n in 0..rate {
        let x = (TAU * frequency * n as f64 / rate as f64).sin();
        let y = f.tick(x as f32) as f64;
        if n >= rate / 2 {
            acc += y * y;
        }
    }
    10. * (4. * acc / (rate as f64)).log10()
}
#[test]
fn corner_peak_and_stopbands() {
    for rate in [8000, 16000, 44100, 48000, 96000, 192000, 384000] {
        for (shape, db) in [
            (Shape::HighPass, -3.0103),
            (Shape::LowPass, -3.0103),
            (Shape::Peak(6.), 6.),
            (Shape::Peak(-12.), -12.),
        ] {
            assert!((response(shape, rate, 1000.) - db).abs() < 0.001);
        }
        assert!(response(Shape::HighPass, rate, 100.) < -39.);
        assert!(response(Shape::LowPass, rate, 3000.) < -19.);
    }
}
#[test]
fn unstable_parameters_are_rejected() {
    for (f, q) in [
        (24000., 1.),
        (0., 1.),
        (1000., 0.),
        (1000., 25.),
        (f64::NAN, 1.),
    ] {
        assert!(Biquad::new(Shape::LowPass, 48000, f, q).is_none());
    }
    assert!(Biquad::new(Shape::Peak(f64::NAN), 48000, 100., Q).is_none());
}
#[test]
fn impulse_sweep_white_pink_silence_and_reset() {
    for rate in [8000, 44100, 48000, 96000, 192000] {
        for shape in [Shape::LowPass, Shape::HighPass, Shape::Peak(6.)] {
            for q in [0.1, Q, 24.] {
                let mut f = Biquad::new(shape, rate, 800., q).unwrap();
                let mut seed = 713u32;
                let mut pink = [0.; 12];
                let mut phase = 0.;
                for i in 1..=rate {
                    seed = seed.wrapping_mul(1664525).wrapping_add(1013904223);
                    let white = seed as f32 / u32::MAX as f32 - 0.5;
                    pink[(i.trailing_zeros() as usize).min(11)] = white;
                    phase += TAU * (20. + (rate as f64 * 0.45 - 20.) * (i as f64 / rate as f64))
                        / rate as f64;
                    for x in [
                        white,
                        pink.iter().sum::<f32>() / 12.,
                        phase.sin() as f32 * 0.2,
                        0.,
                        if i == 1 { 1. } else { 0. },
                    ] {
                        assert!(f.tick(x).abs() < 20.);
                    }
                }
                assert_eq!(f.tick(f32::NAN), 0.);
                assert_eq!(f.tick(0.), 0.);
                let y = f.tick(1.);
                f.reset();
                assert_eq!(y, f.tick(1.));
            }
        }
    }
}
