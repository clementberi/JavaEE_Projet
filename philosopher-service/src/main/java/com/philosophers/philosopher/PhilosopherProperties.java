package com.philosophers.philosopher;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "philosopher")
public record PhilosopherProperties(
        int id,
        int total,
        PhilosopherMode mode,
        long minDelayMs,
        long maxDelayMs,
        long retryDelayMs,
        long pauseBetweenForksMs) {

    public PhilosopherProperties {
        if (total < 1 || id < 0 || id >= total) {
            throw new IllegalArgumentException("philosopher.id doit être compris entre 0 et philosopher.total - 1");
        }
        if (minDelayMs < 0 || maxDelayMs < minDelayMs) {
            throw new IllegalArgumentException("Il faut 0 <= philosopher.min-delay-ms <= philosopher.max-delay-ms");
        }
        if (retryDelayMs < 1 || pauseBetweenForksMs < 0) {
            throw new IllegalArgumentException(
                    "Il faut philosopher.retry-delay-ms >= 1 et philosopher.pause-between-forks-ms >= 0");
        }
    }

    public int leftFork() {
        return id;
    }

    public int rightFork() {
        return (id + 1) % total;
    }
}
