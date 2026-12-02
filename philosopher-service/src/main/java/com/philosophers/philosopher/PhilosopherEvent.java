package com.philosophers.philosopher;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonFormat;

public record PhilosopherEvent(
        int philosopherId,
        PhilosopherState state,
        long logicalClock,
        // Texte ISO-8601 aussi avec le sérialiseur Kafka, qui écrirait sinon un nombre
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant timestamp) {
}
