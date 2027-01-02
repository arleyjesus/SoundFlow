//! Direct buffers are scoped to one call. No global JVM references or raw handles.
use crate::equalizer::{Band, Chain, Plan, BANDS, DESIGN_WORDS, PLAN_WORDS, POINTS};
use jni_sys::{jclass, jint, jlong, jobject, JNIEnv};
use std::mem::size_of;

unsafe fn checked(
    env: *mut JNIEnv,
    buf: jobject,
    off: usize,
    n: usize,
    align: usize,
) -> Option<*mut u8> {
    if env.is_null() || (*env).is_null() || buf.is_null() {
        return None;
    }
    let j = &**env;
    let exc = j.ExceptionCheck?;
    let cap = j.GetDirectBufferCapacity?(env, buf);
    if exc(env) != 0 || cap < 0 || off.checked_add(n)? as u64 > cap as u64 {
        return None;
    }
    let base = j.GetDirectBufferAddress?(env, buf).cast::<u8>();
    if exc(env) != 0 || base.is_null() {
        return None;
    }
    let p = base.add(off);
    if !(p as usize).is_multiple_of(align) {
        return None;
    }
    Some(p)
}

/// # Safety
/// The JVM passes one writable, exclusively held direct buffer. No reference escapes.
#[no_mangle]
pub unsafe extern "system" fn Java_sf_SignalCore_design(
    env: *mut JNIEnv,
    _: jclass,
    buf: jobject,
    rate: jint,
) -> jint {
    std::panic::catch_unwind(|| -> Option<jint> {
        let addr = checked(env, buf, 0, DESIGN_WORDS * 8, 8)?;
        let words = std::slice::from_raw_parts_mut(addr.cast::<f64>(), DESIGN_WORDS);
        let n = words[2] as usize;
        if n > BANDS || n as f64 != words[2] || !matches!(words[1], 0. | 1.) {
            return None;
        }
        let mut list = [Band {
            kind: 0,
            hz: 0.,
            db: 0.,
            q: 0.,
        }; BANDS];
        for (b, w) in list[..n].iter_mut().zip(words[3..].as_chunks::<4>().0) {
            if w[0] as u8 as f64 != w[0] {
                return None;
            }
            *b = Band {
                kind: w[0] as u8,
                hz: w[1],
                db: w[2],
                q: w[3],
            };
        }
        let (p, boost, applied) = Plan::design(rate as u32, &list[..n], words[0], words[1] == 1.)?;
        let upper = 20000f64.min(rate as f64 * 0.49);
        words[PLAN_WORDS] = boost;
        words[PLAN_WORDS + 1] = applied;
        for (i, y) in words[PLAN_WORDS + 2..].iter_mut().enumerate() {
            *y = p.db_at(
                20. * (upper / 20.).powf(i as f64 / (POINTS - 1) as f64),
                rate as u32,
            );
        }
        addr.cast::<Plan>().write(p);
        Some(0)
    })
    .ok()
    .flatten()
    .unwrap_or(-1)
}

/// # Safety
/// Only the render thread writes state/output. All structs use only plain numbers.
/// Capacity, alignment and disjointness are checked before forming borrowed slices.
#[no_mangle]
pub unsafe extern "system" fn Java_sf_SignalCore_cascade(
    env: *mut JNIEnv,
    _: jclass,
    src: jobject,
    off: jint,
    dst: jobject,
    count: jint,
    channels: jint,
    width: jint,
    rate: jint,
    config: jobject,
    history: jobject,
) -> jlong {
    std::panic::catch_unwind(|| -> Option<jlong> {
        if off < 0 || !matches!(width, 2 | 4) || !(1..=65536).contains(&count) {
            return None;
        }
        let n = count as usize;
        let i = checked(env, src, off as usize, n, width as usize)?;
        let o = checked(env, dst, 0, n, width as usize)?;
        let p = checked(env, config, 0, size_of::<Plan>(), 8)?;
        let h = checked(env, history, 0, size_of::<Chain>(), 8)?;
        let regions = [
            (i, n),
            (o, n),
            (p, size_of::<Plan>()),
            (h, size_of::<Chain>()),
        ];
        for (k, &(a, bytes)) in regions.iter().enumerate() {
            for &(b, len) in &regions[..k] {
                if (a as usize) < (b as usize).checked_add(len)?
                    && (b as usize) < (a as usize).checked_add(bytes)?
                {
                    return None;
                }
            }
        }
        let m = (&mut *h.cast::<Chain>()).render(
            &*p.cast::<Plan>(),
            rate as u32,
            channels as usize,
            width == 4,
            std::slice::from_raw_parts(i, n),
            std::slice::from_raw_parts_mut(o, n),
        )?;
        Some(
            m.peak.to_bits() as i64
                | ((m.clipped as i64) << 32)
                | ((m.returning as i64) << 56)
                | ((m.pending as i64) << 57),
        )
    })
    .ok()
    .flatten()
    .unwrap_or(-1)
}
