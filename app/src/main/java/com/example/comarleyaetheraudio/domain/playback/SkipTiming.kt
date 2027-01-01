package com.example.comarleyaetheraudio.domain.playback

/** Preserve single-tap response. During a chain, wait across 5 Hz taps but
 * make forward progress even when the user never lifts off the controls. */
internal fun skipDelayMs(chaining: Boolean, elapsedMs: Long): Long =
    if (!chaining) 150L else minOf(250L, (560L - elapsedMs).coerceAtLeast(1L))

/** A pending seek takes precedence even if the controller looper is late.
 * A regular track change still uses only the existing 220 ms decode delay. */
internal fun coverWaitMs(pending: Boolean, sinceTapMs: Long): Long =
    maxOf(if (pending) 60L else 0L, 300L - sinceTapMs)
