package com.example.comarleyaetheraudio.domain.playback

/** Preserve single-tap response. During a chain, wait across 5 Hz taps but
 * make forward progress even when the user never lifts off the controls. */
internal fun skipDelayMs(chaining: Boolean, elapsedMs: Long): Long =
    if (!chaining) 150L else minOf(250L, (560L - elapsedMs).coerceAtLeast(1L))
