use crate::dsp::{Block, MAX_BYTES};
use jni_sys::{jclass, jfloat, jint, jobject, JNIEnv};

/// # Safety
/// Only invoked by the VM with live direct ByteBuffers. The processor owns the
/// destination and guarantees exclusive access until return. Never retain addresses.
#[no_mangle]
pub unsafe extern "system" fn Java_sf_SignalCore_pcm(
    env: *mut JNIEnv,
    _class: jclass,
    src: jobject,
    offset: jint,
    dst: jobject,
    count: jint,
    channels: jint,
    width: jint,
    from: jfloat,
    to: jfloat,
    ramp: jint,
) -> jint {
    std::panic::catch_unwind(|| {
        if env.is_null()
            || (*env).is_null()
            || src.is_null()
            || dst.is_null()
            || offset < 0
            || !(1..=MAX_BYTES as i32).contains(&count)
            || !matches!(width, 2 | 4)
            || offset % width != 0
            || !matches!(channels, 1 | 2)
            || count % (channels * width) != 0
        {
            return -1;
        }
        let j = &**env;
        let (Some(cap), Some(addr), Some(exception)) = (
            j.GetDirectBufferCapacity,
            j.GetDirectBufferAddress,
            j.ExceptionCheck,
        ) else {
            return -1;
        };
        if cap(env, src) < offset as i64 + count as i64
            || exception(env) != 0
            || cap(env, dst) < count as i64
            || exception(env) != 0
        {
            return -1;
        }
        let i = addr(env, src).cast::<u8>();
        if i.is_null() || exception(env) != 0 {
            return -1;
        }
        let o = addr(env, dst).cast::<u8>();
        if o.is_null() || exception(env) != 0 {
            return -1;
        }
        let i = i.add(offset as usize);
        let n = count as usize;
        if (i as usize).abs_diff(o as usize) < n
            || !(i as usize).is_multiple_of(width as usize)
            || !(o as usize).is_multiple_of(width as usize)
        {
            return -1;
        }
        // Capacities and disjointness were checked before forming these scoped slices.
        let input = std::slice::from_raw_parts(i, n);
        let output = std::slice::from_raw_parts_mut(o, n);
        Block {
            channels: channels as usize,
            float: width == 4,
            from,
            to,
            ramp_frames: ramp as usize,
        }
        .render(input, output)
        .unwrap_or(-1)
    })
    .unwrap_or(-2)
}
