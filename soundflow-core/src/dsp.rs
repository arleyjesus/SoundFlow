//! Interleaved little-endian PCM. No heap, locks, global filter state or transport handles.
pub const MAX_BYTES: usize = 65536;
pub const MAX_GAIN: f32 = 2.0;

#[derive(Clone, Copy, Debug)]
pub struct Block {
    pub channels: usize,
    pub float: bool,
    pub from: f32,
    pub to: f32,
    pub ramp_frames: usize,
}

impl Block {
    /// Returns the number of clipped or non-finite samples. None leaves output untouched.
    pub fn render(self, input: &[u8], output: &mut [u8]) -> Option<i32> {
        let bytes = if self.float { 4 } else { 2 };
        if !(1..=2).contains(&self.channels)
            || !(0.0..=MAX_GAIN).contains(&self.from)
            || !(0.0..=MAX_GAIN).contains(&self.to)
            || self.ramp_frames > 7680
            || input.len() != output.len()
            || !(1..=MAX_BYTES).contains(&input.len())
            || !input.len().is_multiple_of(bytes * self.channels)
        {
            return None;
        }
        let mut clipped = 0;
        let stride = self.channels * bytes;
        let step = (self.to - self.from) / self.ramp_frames.max(1) as f32;
        for (ix, (i, o)) in input
            .chunks_exact(stride)
            .zip(output.chunks_exact_mut(stride))
            .enumerate()
        {
            let gain = if ix + 1 >= self.ramp_frames {
                self.to
            } else {
                self.from + step * (ix + 1) as f32
            };
            for (sample, dest) in i.chunks_exact(bytes).zip(o.chunks_exact_mut(bytes)) {
                if self.float {
                    let x = f32::from_le_bytes([sample[0], sample[1], sample[2], sample[3]]) * gain;
                    let y = if x.is_finite() {
                        x.clamp(-1.0, 1.0)
                    } else {
                        0.0
                    };
                    clipped += i32::from(x != y);
                    dest.copy_from_slice(&y.to_le_bytes());
                } else {
                    let x = i16::from_le_bytes([sample[0], sample[1]]) as f32 * gain;
                    clipped += i32::from(!(-32768.0..=32767.0).contains(&x));
                    dest.copy_from_slice(&(x.round() as i16).to_le_bytes());
                }
            }
        }
        Some(clipped)
    }
}

#[derive(Debug, Copy, Clone)]
pub enum Shape {
    HighPass,
    LowPass,
    Peak(f64),
    Notch,
    LowShelf(f64),
    HighShelf(f64),
}

/// One state per channel. Coefficients are computed outside the sample loop.
#[derive(Clone)]
pub struct Biquad {
    b: [f64; 3],
    a: [f64; 2],
    z: [f64; 2],
}

impl Biquad {
    pub fn new(shape: Shape, rate: u32, freq: f64, q: f64) -> Option<Self> {
        if !(8000..=384000).contains(&rate)
            || !(1.0..rate as f64 * 0.5).contains(&freq)
            || !(0.1..=24.0).contains(&q)
        {
            return None;
        }
        let (s, c) = (std::f64::consts::TAU * freq / rate as f64).sin_cos();
        let alpha = s / (2.0 * q);
        let (b, den) = match shape {
            Shape::Notch => ([1., -2. * c, 1.], alpha),
            Shape::LowShelf(db) | Shape::HighShelf(db) => {
                if !(-24.0..=24.0).contains(&db) {
                    return None;
                }
                // RBJ shelf, Q definition of alpha (not the slope parameter S).
                let a = 10f64.powf(db / 40.);
                let k = 2. * a.sqrt() * alpha;
                let sign = if matches!(shape, Shape::LowShelf(_)) {
                    1.
                } else {
                    -1.
                };
                let u = a + 1.;
                let v = a - 1.;
                let num = u - sign * v * c;
                let den = u + sign * v * c;
                return Self::normalized(
                    [a * (num + k), 2. * a * (sign * v - u * c), a * (num - k)],
                    [den + k, -2. * (sign * v + u * c), den - k],
                );
            }
            Shape::LowPass => ([(1. - c) / 2., 1. - c, (1. - c) / 2.], alpha),
            Shape::HighPass => ([(1. + c) / 2., -1. - c, (1. + c) / 2.], alpha),
            Shape::Peak(db) => {
                if !(-24.0..=24.0).contains(&db) {
                    return None;
                }
                let a = 10f64.powf(db / 40.);
                ([1. + alpha * a, -2. * c, 1. - alpha * a], alpha / a)
            }
        };
        Self::normalized(b, [1. + den, -2. * c, 1. - den])
    }
    pub fn coefficients(&self) -> [f64; 5] {
        [self.b[0], self.b[1], self.b[2], self.a[0], self.a[1]]
    }
    fn normalized(b: [f64; 3], d: [f64; 3]) -> Option<Self> {
        let a0 = d[0];
        let a = [d[1] / a0, d[2] / a0];
        if a[1].abs() >= 1. || 1. + a[1] <= a[0].abs() {
            return None;
        }
        Some(Self {
            a,
            b: b.map(|v| v / a0),
            z: [0.; 2],
        })
    }
    pub fn reset(&mut self) {
        self.z = [0.; 2];
    }
    pub fn tick(&mut self, x: f32) -> f32 {
        if !x.is_finite() {
            self.reset();
            return 0.;
        }
        let x = x as f64;
        let y = self.b[0] * x + self.z[0];
        if !(y as f32).is_finite() {
            self.reset();
            return 0.;
        }
        self.z = [
            self.b[1] * x - self.a[0] * y + self.z[1],
            self.b[2] * x - self.a[1] * y,
        ];
        y as f32
    }
}
