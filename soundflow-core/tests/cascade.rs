use soundflow_core::equalizer::{Band, Chain, Plan};
fn band(kind: u8, hz: f64, db: f64, q: f64) -> Band {
    Band { kind, hz, db, q }
}

#[test]
fn headroom_uses_combined_response() {
    let same = [band(0, 1000., 6., 2.); 2];
    let (raw, boost, _) = Plan::design(48000, &same, 3., false).unwrap();
    assert!((boost - 12.).abs() < 1e-7);
    assert!((raw.db_at(1000., 48000) - 15.).abs() < 1e-7);
    let (safe, _, trim) = Plan::design(48000, &same, 3., true).unwrap();
    assert!((trim + 12.).abs() < 1e-7);
    assert!(safe.db_at(1000., 48000).abs() < 1e-7);
    assert_eq!(Plan::design(48000, &same, -16., true).unwrap().2, -16.);
    let zero = Plan::design(48000, &[band(1, 30., 0., 1.); 8], 0., true)
        .unwrap()
        .0;
    assert!(zero.neutral());
}
#[test]
fn guard_design() {
    for b in [
        band(0, 4000., 0., 1.),
        band(1, 2000., 1., 1.1),
        band(2, 199., f64::NAN, 1.),
        band(6, 60., 0., 1.),
        band(0, 60., 1., 0.24),
    ] {
        assert!(Plan::design(8000, &[b], 0., false).is_none());
    }
    assert!(Plan::design(48000, &[band(0, 60., 1., 1.); 9], 0., false).is_none());
}
#[test]
fn poles_and_silence() {
    for rate in [8000, 22050, 44100, 48000, 96000, 192000, 384000] {
        for kind in 0..=5 {
            for db in [-12., 12.] {
                for hz in [20., 20000f64.min(rate as f64 * 0.49)] {
                    for q in [0.25, if kind == 1 || kind == 2 { 1. } else { 10. }] {
                        let (p, boost, _) =
                            Plan::design(rate, &[band(kind, hz, db, q)], 6., true).unwrap();
                        assert!(p.valid() && boost.is_finite());
                        let mut dst = [255; 2048];
                        let mut c = Chain::default();
                        assert_eq!(
                            c.render(&p, rate, 1, false, &[0; 2048], &mut dst)
                                .unwrap()
                                .peak,
                            0.
                        );
                        assert_eq!(dst, [0; 2048]);
                    }
                }
            }
        }
    }
}
#[test]
fn sweep_noise_isolation_rapid_edits_and_exact_return() {
    let mut seed = 45u32;
    let mut pink = 0.;
    for float in [false, true] {
        let mut c = Chain::default();
        let mut src = vec![];
        let mut dst = vec![0; if float { 2048 } else { 1024 }];
        for i in 0..120 {
            let p = Plan::design(
                48000,
                &[band(i % 6, 50. + 100. * i as f64, 6., 0.8); 8],
                -9.,
                true,
            )
            .unwrap()
            .0;
            src.clear();
            for n in 0..256 {
                seed = seed.wrapping_mul(1664525).wrapping_add(1013904223);
                let noise = seed as i32 as f64 / i32::MAX as f64;
                pink = 0.93 * pink + 0.07 * noise;
                let t = (i as usize * 256 + n) as f64 / 48000.;
                let x = 0.08 * (noise + pink + (90000. * t * t).sin() + (3141. * t).sin());
                if float {
                    src.extend((x as f32).to_le_bytes());
                    src.extend([0; 4]);
                } else {
                    src.extend(((x * 32768.) as i16).to_le_bytes());
                    src.extend([0; 2]);
                }
            }
            let m = c.render(&p, 48000, 2, float, &src, &mut dst).unwrap();
            assert!(m.peak.is_finite() && m.clipped == 0);
            for f in dst.chunks_exact(if float { 8 } else { 4 }) {
                assert!(f[f.len() / 2..].iter().all(|v| *v == 0));
            }
        }
        for _ in 0..9 {
            c.render(&Plan::DRY, 48000, 2, float, &src, &mut dst)
                .unwrap();
        }
        src.fill(255);
        assert!(
            !c.render(&Plan::DRY, 48000, 2, float, &src, &mut dst)
                .unwrap()
                .returning
        );
        assert_eq!(src, dst);
    }
}
#[test]
fn meters_before_safety_clip() {
    let p = Plan::design(48000, &[], 6., false).unwrap().0;
    let mut c = Chain::default();
    let mut out = [0; 4096];
    let src = 30000i16.to_le_bytes().repeat(2048);
    let m = c.render(&p, 48000, 1, false, &src, &mut out).unwrap();
    assert!(m.peak > 1.8 && m.clipped > 1000);
    assert_eq!(out[4094..], 32767i16.to_le_bytes());
}
