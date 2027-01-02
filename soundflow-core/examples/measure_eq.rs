//! Offline measurement fixture. Raw mono f32 LE in, ten responses of identical length out.
use soundflow_core::equalizer::{Band, Chain, Plan};
use std::io::{self, Read, Write};

fn main() {
    let mut input = Vec::new();
    io::stdin()
        .take(8 * 1024 * 1024)
        .read_to_end(&mut input)
        .unwrap();
    assert!(input.len().is_multiple_of(4));
    let mut output = io::stdout().lock();
    let mut dst = [0; 4096];
    for i in 0..10 {
        let mut bands = vec![Band {
            kind: i.min(5),
            hz: 1000.,
            db: 6.,
            q: 0.8,
        }];
        if i >= 6 {
            bands = vec![
                Band {
                    kind: 0,
                    hz: 850.,
                    db: 6.,
                    q: 1.6,
                },
                Band {
                    kind: 0,
                    hz: 1150.,
                    db: 5.,
                    q: 1.4,
                },
                Band {
                    kind: 1,
                    hz: 180.,
                    db: -3.,
                    q: 0.71,
                },
            ];
        }
        let wet = Plan::design(48000, &bands, 0., i == 7).unwrap().0;
        let mut c = Chain::default();
        if i < 8 {
            c.render(&wet, 48000, 1, true, &[0; 4096], &mut dst)
                .unwrap();
        }
        for (k, src) in input.chunks(4096).enumerate() {
            let p = if i == 9 || i == 8 && !(3..8).contains(&k) {
                &Plan::DRY
            } else {
                &wet
            };
            c.render(p, 48000, 1, true, src, &mut dst[..src.len()])
                .unwrap();
            output.write_all(&dst[..src.len()]).unwrap();
        }
    }
}
