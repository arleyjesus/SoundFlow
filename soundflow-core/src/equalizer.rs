//! One cascade per channel. Only the render thread owns Chain. No heap or external handles.
use crate::dsp::{Biquad, Shape, MAX_BYTES};
pub const BANDS: usize = 8;
pub const POINTS: usize = 257;
pub const PLAN_WORDS: usize = 2 + 5 * BANDS;
pub const DESIGN_WORDS: usize = PLAN_WORDS + 2 + POINTS;

#[derive(Clone, Copy, Debug)]
pub struct Band {
    pub kind: u8,
    pub hz: f64,
    pub db: f64,
    pub q: f64,
}

type Taps = [f64; 5];
#[repr(C)]
#[derive(Clone, Copy, PartialEq)]
pub struct Plan {
    pub gain: f64,
    count: u64,
    taps: [Taps; BANDS],
}
impl Plan {
    pub const DRY: Self = Self {
        gain: 1.,
        count: 0,
        taps: [[0.; 5]; BANDS],
    };
    pub fn neutral(&self) -> bool {
        self.count == 0 && self.gain == 1.
    }
    pub fn design(
        rate: u32,
        bands: &[Band],
        db: f64,
        compensate: bool,
    ) -> Option<(Self, f64, f64)> {
        if bands.len() > BANDS || !(8000..=384000).contains(&rate) || !(-18.0..=6.).contains(&db) {
            return None;
        }
        let mut p = Self::DRY;
        for &Band { kind, hz, db, q } in bands {
            let max_q = if matches!(kind, 1 | 2) { 1. } else { 10. };
            if !(20.0..=20000.).contains(&hz)
                || hz >= rate as f64 * 0.5
                || !(-12.0..=12.).contains(&db)
                || !(0.25..=max_q).contains(&q)
            {
                return None;
            }
            if kind <= 2 && db == 0. {
                continue;
            }
            let shape = match kind {
                0 => Shape::Peak(db),
                1 => Shape::LowShelf(db),
                2 => Shape::HighShelf(db),
                3 => Shape::HighPass,
                4 => Shape::LowPass,
                5 => Shape::Notch,
                _ => return None,
            };
            p.taps[p.count as usize] = Biquad::new(shape, rate, hz, q)?.coefficients();
            p.count += 1;
        }
        // Estimate over the entire digital band, including DC, Nyquist and the exact centres.
        let mut boost = 0f64;
        if p.count > 0 {
            let top = rate as f64 * 0.5;
            for i in 0..=4096 {
                boost = boost.max(p.db_at(top.powf(i as f64 / 4096.), rate));
            }
            boost = boost.max(p.db_at(0., rate));
            for b in bands {
                boost = boost.max(p.db_at(b.hz, rate));
            }
        }
        if boost < 1e-7 {
            boost = 0.;
        }
        let effective = if compensate { db.min(-boost) } else { db };
        p.gain = 10f64.powf(effective / 20.);
        Some((p, boost, effective))
    }
    pub fn db_at(&self, hz: f64, rate: u32) -> f64 {
        let (s, c) = (std::f64::consts::TAU * hz / rate as f64).sin_cos();
        let norm = |a: f64, b: f64, d: f64| ((a + d) * c + b).powi(2) + ((a - d) * s).powi(2);
        let mut power = self.gain * self.gain;
        for &[b0, b1, b2, a1, a2] in self.taps.iter().take(self.count as usize) {
            power *= norm(b0, b1, b2) / norm(1., a1, a2);
        }
        10. * power.max(1e-30).log10()
    }
    pub fn valid(&self) -> bool {
        self.count <= BANDS as u64
            && (0.0..=2.).contains(&self.gain)
            && self.gain > 0.
            && self.taps.iter().take(self.count as usize).all(|t| {
                t.iter().all(|v| v.is_finite() && v.abs() < 32.)
                    && t[4].abs() < 1.
                    && 1. + t[4] > t[3].abs()
            })
    }
}

#[repr(C)]
#[derive(Clone, Copy)]
struct Bank {
    plan: Plan,
    z: [[[f64; 2]; BANDS]; 2],
}
impl Bank {
    const CLEAR: Self = Self {
        plan: Plan::DRY,
        z: [[[0.; 2]; BANDS]; 2],
    };
    #[inline]
    fn run(&mut self, ch: usize, x: f64) -> f64 {
        let mut y = x * self.plan.gain;
        for ([b0, b1, b2, a1, a2], z) in self
            .plan
            .taps
            .iter()
            .zip(self.z[ch].iter_mut())
            .take(self.plan.count as usize)
        {
            let w = y * b0 + z[0];
            z[0] = b1 * y - a1 * w + z[1];
            z[1] = b2 * y - a2 * w;
            if !w.is_finite() {
                *z = [0.; 2];
                return 0.;
            }
            // Avoid slow subnormal tails on very quiet passages.
            if z[0].abs() < 1e-28 && z[1].abs() < 1e-28 {
                *z = [0.; 2];
            }
            y = w;
        }
        y
    }
}

#[repr(C)]
pub struct Chain {
    current: Bank,
    next: Bank,
    left: u64,
}
const _: () =
    assert!(std::mem::size_of::<Chain>() <= 1280 && std::mem::size_of::<Plan>() == PLAN_WORDS * 8);

#[derive(Default)]
pub struct Meter {
    pub clipped: u32,
    pub peak: f32,
    pub returning: bool,
    pub pending: bool,
}

impl Default for Chain {
    fn default() -> Self {
        Self {
            current: Bank::CLEAR,
            next: Bank::CLEAR,
            left: 0,
        }
    }
}

impl Chain {
    pub fn render(
        &mut self,
        plan: &Plan,
        rate: u32,
        channels: usize,
        float: bool,
        src: &[u8],
        dst: &mut [u8],
    ) -> Option<Meter> {
        let width = if float { 4 } else { 2 };
        if !(8000..=384000).contains(&rate)
            || !(1..=2).contains(&channels)
            || src.len() != dst.len()
            || !(1..=MAX_BYTES).contains(&src.len())
            || !src.len().is_multiple_of(width * channels)
            || !plan.valid()
        {
            return None;
        }
        let fade = (rate / 50) as u64;
        if self.current.plan.gain == 0. {
            *self = Self::default();
        }
        if self.left > fade
            || !self.current.plan.valid()
            || (self.left > 0 && !self.next.plan.valid())
        {
            return None;
        }
        let mut meter = Meter::default();
        if self.left == 0 && plan.neutral() && self.current.plan.neutral() {
            dst.copy_from_slice(src);
            for a in src.chunks_exact(width) {
                let x = sample(a, float);
                if x.is_finite() {
                    meter.peak = meter.peak.max(x.abs() as f32);
                }
            }
            return Some(meter);
        }
        let mut change = self.left == 0 && self.current.plan != *plan;
        for (input, output) in src
            .chunks_exact(channels * width)
            .zip(dst.chunks_exact_mut(channels * width))
        {
            if change {
                change = false;
                self.next = Bank {
                    plan: *plan,
                    ..Bank::CLEAR
                };
                // Reuse settled state for preamp-only changes without changing the filter poles.
                if self.current.plan.taps == plan.taps && self.current.plan.count == plan.count {
                    let ratio = plan.gain / self.current.plan.gain;
                    self.next.z = self.current.z;
                    for z in self.next.z.iter_mut().flatten().flatten() {
                        *z *= ratio;
                    }
                }
                self.left = fade;
            }
            let wet = if self.left == 0 {
                0.
            } else {
                (fade - self.left + 1) as f64 / fade as f64
            };
            for (ch, (a, b)) in input
                .chunks_exact(width)
                .zip(output.chunks_exact_mut(width))
                .enumerate()
            {
                let raw = sample(a, float);
                let x = if raw.is_finite() {
                    raw
                } else {
                    meter.clipped += 1;
                    0.
                };
                let mut y = self.current.run(ch, x);
                if self.left != 0 {
                    y += (self.next.run(ch, x) - y) * wet;
                }
                meter.peak = meter.peak.max(y.abs() as f32);
                if float {
                    meter.clipped += u32::from(y.abs() > 1.);
                    b.copy_from_slice(&(y.clamp(-1., 1.) as f32).to_le_bytes());
                } else {
                    let v = y * 32768.;
                    meter.clipped += u32::from(!(-32768.0..=32767.).contains(&v));
                    b.copy_from_slice(&(v.round() as i16).to_le_bytes());
                }
            }
            if self.left != 0 {
                self.left -= 1;
                if self.left == 0 {
                    self.current = self.next;
                    change = self.current.plan != *plan;
                }
            }
        }
        meter.returning = self.left != 0 || !self.current.plan.neutral();
        meter.pending = self.left != 0 || self.current.plan != *plan;
        Some(meter)
    }
}
#[inline]
fn sample(a: &[u8], float: bool) -> f64 {
    if float {
        f32::from_le_bytes([a[0], a[1], a[2], a[3]]) as f64
    } else {
        i16::from_le_bytes([a[0], a[1]]) as f64 / 32768.
    }
}
