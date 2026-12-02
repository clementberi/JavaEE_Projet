package com.philosophers.monitor;

import java.time.Instant;

public record PhilosopherEvent(
        int philosopherId,
        PhilosopherState state,
        long logicalClock,
        Instant timestamp) {
}
