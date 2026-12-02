package com.philosophers.monitor;

public record PhilosopherStatus(
        int philosopherId,
        PhilosopherState state,
        long logicalClock,
        int mealsCompleted) {
}
