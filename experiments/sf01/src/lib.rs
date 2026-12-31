//! Bounded batch processing for the SoundFlow laboratory. No handles survive a call.
use jni_sys::{jint, jintArray, jlong, jobject, JNIEnv};
use std::time::Instant;

const WIDTH: usize = 32;
const MAX_INPUT: usize = 4_000_000;
const BLOCK: usize = 256;

// Word distance, clamped at three. Input is made of Unicode scalar values.
fn distance(a: &[i32], b: &[i32]) -> i32 {
    if a.len().abs_diff(b.len()) > 2 {
        return 3;
    }
    let mut row = [0i32; WIDTH + 1];
    for (j, v) in row.iter_mut().enumerate().take(b.len() + 1) {
        *v = j as i32;
    }
    for (i, x) in a.iter().enumerate() {
        let mut diagonal = row[0];
        row[0] = i as i32 + 1;
        let mut best = row[0];
        for (j, y) in b.iter().enumerate() {
            let old = row[j + 1];
            row[j + 1] = (old.min(row[j]) + 1).min(diagonal + i32::from(x != y));
            best = best.min(row[j + 1]);
            diagonal = old;
        }
        if best > 2 {
            return 3;
        }
    }
    row[b.len()].min(3)
}

// Frame: length-prefixed query followed by length-prefixed tokens.
fn word(data: &mut &[i32]) -> Option<usize> {
    let (&n, tail) = data.split_first()?;
    let n = usize::try_from(n).ok()?;
    if !(1..=WIDTH).contains(&n) || n > tail.len() {
        return None;
    }
    if tail[..n]
        .iter()
        .any(|&x| char::from_u32(x as u32).is_none())
    {
        return None;
    }
    *data = tail;
    Some(n)
}
fn process(mode: i32, mut data: &[i32], out: &mut [i32]) -> Option<()> {
    match mode {
        0 => {
            // Baseline transport of a batch, no algorithm.
            out.fill(0);
        }
        1 => {
            let n = word(&mut data)?;
            let (q, mut rest) = data.split_at(n);
            for v in out {
                let size = word(&mut rest)?;
                *v = distance(q, &rest[..size]);
                rest = &rest[size..];
            }
            if !rest.is_empty() {
                return None;
            }
        }
        2 => {
            // Absolute peak per block for a seek preview. Never modifies samples.
            if out.len() != data.len().div_ceil(BLOCK) {
                return None;
            }
            for (chunk, v) in data.chunks(BLOCK).zip(out) {
                *v = chunk.iter().map(|s| s.saturating_abs()).max()?;
            }
        }
        _ => return None,
    }
    Some(())
}

/// Returns kernel nanoseconds or a negative status. Copy arrays to avoid holding the VM pinned.
/// # Safety
/// Called exclusively by the JVM with its current thread's JNIEnv and two valid int arrays.
#[no_mangle]
pub unsafe extern "system" fn Java_sf_Lab_run(
    env: *mut JNIEnv,
    _this: jobject,
    mode: jint,
    input: jintArray,
    output: jintArray,
) -> jlong {
    if env.is_null() || input.is_null() || output.is_null() {
        return -1;
    }
    if (*env).is_null() {
        return -1;
    }
    let api = &**env;
    let (Some(length), Some(get), Some(set), Some(exception)) = (
        api.GetArrayLength,
        api.GetIntArrayRegion,
        api.SetIntArrayRegion,
        api.ExceptionCheck,
    ) else {
        return -1;
    };
    let n = length(env, input) as usize;
    let m = length(env, output) as usize;
    if n > MAX_INPUT || m > MAX_INPUT / 2 || n == 0 || m == 0 {
        return -2;
    }
    let mut data = Vec::new();
    let mut out = Vec::new();
    if data.try_reserve_exact(n).is_err() || out.try_reserve_exact(m).is_err() {
        return -3;
    }
    data.resize(n, 0);
    out.resize(m, 0);
    get(env, input, 0, n as i32, data.as_mut_ptr());
    if exception(env) != 0 {
        return -4;
    }
    let start = Instant::now();
    if process(mode, &data, &mut out).is_none() {
        return -5;
    }
    let ns = start.elapsed().as_nanos() as i64;
    set(env, output, 0, m as i32, out.as_ptr());
    if exception(env) != 0 {
        return -4;
    }
    ns
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn edits() {
        for (s, d) in [
            ("luz", 0),
            ("lus", 1),
            ("lu", 1),
            ("luna", 2),
            ("mar", 3),
            ("luces", 3),
        ] {
            let cp = |t: &str| t.chars().map(|c| c as i32).collect::<Vec<_>>();
            assert_eq!(distance(&cp("luz"), &cp(s)), d);
        }
    }
    #[test]
    fn supplementary_and_accents() {
        let mut out = [0; 2];
        process(1, &[2, 0x1f300, 233, 2, 0x1f300, 233, 1, 101], &mut out).unwrap();
        assert_eq!(out, [0, 2]);
    }
    #[test]
    fn broken_frames() {
        for data in [
            &[][..],
            &[-1],
            &[0],
            &[33],
            &[1, 0xd800, 1, 65],
            &[1, 65, 1, -1],
            &[1, 65, 2, 3],
            &[1, 65, 1, 65, 9],
        ] {
            assert!(process(1, data, &mut [0]).is_none());
        }
        assert!(process(2, &[1], &mut [0, 0]).is_none());
        assert!(process(3, &[1], &mut [0]).is_none());
    }
    #[test]
    fn peaks_and_tail() {
        let mut x = [-3; 257];
        x[42] = i32::MIN;
        x[256] = -12;
        let mut out = [0, 0];
        process(2, &x, &mut out).unwrap();
        assert_eq!(out, [i32::MAX, 12]);
    }
}
