package com.philosophers.philosopher;

public enum PhilosopherMode {
    /** Aucune ressource partagée : le philosophe mange dès qu'il a faim. */
    SPOILED,
    /** Les fourchettes sont demandées une par une à un superviseur sans contrôle global. */
    NAIVE_SUPERVISOR,
    /** Les deux fourchettes sont demandées ensemble, sans verrou côté superviseur. */
    UNSAFE_BOTH,
    /** Les deux fourchettes sont demandées ensemble, dans une section critique verrouillée. */
    SAFE_LOCK
}
