package com.philosophers.philosopher;

import java.time.Instant;
import java.util.concurrent.ThreadLocalRandom;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

@Component
public class PhilosopherLoop implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(PhilosopherLoop.class);

    private final PhilosopherProperties properties;
    private final EventPublisher eventPublisher;
    private final SupervisorClient supervisorClient;
    private final Thread thread;

    /** Horloge logique locale, modifiée uniquement par le thread du philosophe. */
    private long logicalClock;

    public PhilosopherLoop(PhilosopherProperties properties, EventPublisher eventPublisher,
            SupervisorClient supervisorClient) {
        this.supervisorClient = supervisorClient;
        this.properties = properties;
        this.eventPublisher = eventPublisher;
        this.thread = new Thread(this::live, "philosopher-" + properties.id());
    }

    @Override
    public void run(String... args) {
        log.info("Philosophe {}/{} démarré en mode {}", properties.id(), properties.total(), properties.mode());
        thread.start();
    }

    @PreDestroy
    public void stop() {
        thread.interrupt();
    }

    private void live() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                think();
                transition(PhilosopherState.HUNGRY);
                takeForks();
                transition(PhilosopherState.EATING);
                pause();
                transition(PhilosopherState.DONE);
                releaseForks();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void takeForks() throws InterruptedException {
        switch (properties.mode()) {
            case SPOILED -> { }
            case NAIVE_SUPERVISOR -> {
                takeFork(properties.leftFork());
                Thread.sleep(properties.pauseBetweenForksMs());
                // La fourchette gauche reste détenue tant que la droite n'est pas obtenue.
                takeFork(properties.rightFork());
            }
            case UNSAFE_BOTH, SAFE_LOCK -> takeBothForks();
        }
    }

    private void releaseForks() throws InterruptedException {
        switch (properties.mode()) {
            case SPOILED -> { }
            case NAIVE_SUPERVISOR -> {
                releaseFork(properties.leftFork());
                releaseFork(properties.rightFork());
            }
            case UNSAFE_BOTH, SAFE_LOCK -> releaseBothForks();
        }
    }

    private void takeBothForks() throws InterruptedException {
        int left = properties.leftFork();
        int right = properties.rightFork();
        while (true) {
            try {
                boolean acquired = properties.mode() == PhilosopherMode.SAFE_LOCK
                        ? supervisorClient.acquireBoth(left, right, properties.id())
                        : supervisorClient.acquireBothUnsafe(left, right, properties.id());
                if (acquired) {
                    log.info("Philosophe {} : obtient les fourchettes {} et {}", properties.id(), left, right);
                    return;
                }
                log.info("Philosophe {} : fourchettes {} et {} indisponibles", properties.id(), left, right);
            } catch (RestClientException e) {
                log.warn("Superviseur injoignable : {}", e.getMessage());
            }
            // Pause aléatoire pour éviter que les voisins réessaient tous au même instant.
            Thread.sleep(ThreadLocalRandom.current().nextLong(1, properties.retryDelayMs() + 1));
        }
    }

    private void releaseBothForks() throws InterruptedException {
        while (true) {
            try {
                supervisorClient.releaseBoth(properties.leftFork(), properties.rightFork(), properties.id());
                return;
            } catch (RestClientException e) {
                log.warn("Superviseur injoignable, fourchettes non libérées : {}", e.getMessage());
                Thread.sleep(properties.retryDelayMs());
            }
        }
    }

    /** Vérifie puis réserve en deux requêtes distinctes : un voisin peut passer entre les deux. */
    private void takeFork(int forkId) throws InterruptedException {
        while (true) {
            try {
                if (supervisorClient.isAvailable(forkId)) {
                    if (supervisorClient.acquire(forkId, properties.id())) {
                        log.info("Philosophe {} : obtient la fourchette {}", properties.id(), forkId);
                        return;
                    }
                    log.info("Philosophe {} : fourchette {} prise entre la vérification et la réservation",
                            properties.id(), forkId);
                } else {
                    log.info("Philosophe {} : attend la fourchette {}", properties.id(), forkId);
                }
            } catch (RestClientException e) {
                log.warn("Superviseur injoignable : {}", e.getMessage());
            }
            Thread.sleep(properties.retryDelayMs());
        }
    }

    /** Réessaie jusqu'à ce que le superviseur réponde, pour ne pas laisser la fourchette occupée. */
    private void releaseFork(int forkId) throws InterruptedException {
        while (true) {
            try {
                supervisorClient.release(forkId, properties.id());
                return;
            } catch (RestClientException e) {
                log.warn("Superviseur injoignable, fourchette {} non libérée : {}", forkId, e.getMessage());
                Thread.sleep(properties.retryDelayMs());
            }
        }
    }

    private void think() throws InterruptedException {
        log.info("Philosophe {} : {}", properties.id(), PhilosopherState.THINKING);
        pause();
    }

    private void transition(PhilosopherState state) {
        logicalClock++;
        log.info("Philosophe {} : {} (horloge {})", properties.id(), state, logicalClock);
        eventPublisher.send(new PhilosopherEvent(properties.id(), state, logicalClock, Instant.now()));
    }

    private void pause() throws InterruptedException {
        Thread.sleep(ThreadLocalRandom.current()
                .nextLong(properties.minDelayMs(), properties.maxDelayMs() + 1));
    }
}
