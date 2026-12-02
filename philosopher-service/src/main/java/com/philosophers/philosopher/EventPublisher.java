package com.philosophers.philosopher;

/** Transmet les événements au moniteur, en REST ou via Kafka. */
public interface EventPublisher {

    /** Ne lève pas d'exception : un échec est seulement journalisé. */
    void send(PhilosopherEvent event);
}
