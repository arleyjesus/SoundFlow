//! Standalone numerical check of the production block without Android or dependencies.
#[allow(dead_code)]
#[path = "../../../soundflow-core/src/dsp.rs"]
mod dsp;

fn main() {
    let mut max = 0_f64;
    let mut frames = 0;
    for rate in [8000, 44100, 48000, 96000, 192000] {
        let mut pcm = Vec::new();
        for n in 0..rate {
            let t = std::f64::consts::TAU * n as f64 / rate as f64;
            let x = (0.25 * (233. * t).sin() + 0.2 * (3101. * t).cos()) as f32;
            for v in [x, 0_f32] {
                pcm.extend_from_slice(&v.to_le_bytes());
            }
        }
        let block = dsp::Block {
            channels: 2,
            float: true,
            from: 1.5,
            to: 1.5,
            ramp_frames: 0,
        };
        for input in pcm.chunks(8 * 257) {
            let mut out = vec![0; input.len()];
            assert_eq!(block.render(input, &mut out), Some(0));
            for (src, dst) in input.as_chunks::<8>().0.iter().zip(out.as_chunks::<8>().0) {
                assert_eq!(dst[4..], [0; 4]);
                let x = f32::from_le_bytes(src[..4].try_into().unwrap()) as f64;
                let y = f32::from_le_bytes(dst[..4].try_into().unwrap()) as f64;
                max = max.max((1.5 * x - y).abs());
                frames += 1;
            }
        }
    }
    println!("frames={frames} max={max} right=0");
    assert!(max < 1e-7);
}
