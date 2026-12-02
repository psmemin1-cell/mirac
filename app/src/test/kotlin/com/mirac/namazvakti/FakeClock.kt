package com.mirac.namazvakti

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

class FakeClock(var current: Instant) : Clock {
    override fun now(): Instant = current
    fun advance(d: Duration) {
        current += d
    }
}
