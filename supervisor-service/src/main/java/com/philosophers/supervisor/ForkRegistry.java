package com.philosophers.supervisor;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.IntStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Fourchettes gérées une par une (superviseur naïf) ou par paires, sans puis avec verrou.
 */
@Component
public class ForkRegistry {

    private static final Logger log = LoggerFactory.getLogger(ForkRegistry.class);

    private final int count;
    private final long unsafeDelayMs;

    /** Rend atomiques les opérations sur les paires de fourchettes. */
    private final ReentrantLock lock = new ReentrantLock();

    /** Fourchettes occupées : numéro de la fourchette vers numéro du philosophe. */
    private final ConcurrentMap<Integer, Integer> owners = new ConcurrentHashMap<>();

    public ForkRegistry(@Value("${supervisor.forks.count}") int count,
            @Value("${supervisor.unsafe.delay-ms}") long unsafeDelayMs) {
        this.count = count;
        this.unsafeDelayMs = unsafeDelayMs;
    }

    public boolean exists(int forkId) {
        return forkId >= 0 && forkId < count;
    }

    public boolean isAvailable(int forkId) {
        return !owners.containsKey(forkId);
    }

    public boolean acquire(int forkId, int philosopherId) {
        return owners.putIfAbsent(forkId, philosopherId) == null;
    }

    /** Seul le propriétaire peut libérer sa fourchette. */
    public boolean release(int forkId, int philosopherId) {
        return owners.remove(forkId, philosopherId);
    }

    /**
     * Volontairement non synchronisé : deux requêtes simultanées peuvent toutes deux trouver
     * les fourchettes libres, puis la seconde écrase la réservation de la première.
     */
    public boolean acquireBothUnsafe(int left, int right, int philosopherId) {
        if (!isAvailable(left) || !isAvailable(right)) {
            return false;
        }
        pause();
        reserveUnchecked(left, philosopherId);
        reserveUnchecked(right, philosopherId);
        return true;
    }

    /** Vérification et réservation forment une seule section critique : les deux ou aucune. */
    public boolean acquireBoth(int left, int right, int philosopherId) {
        lock.lock();
        try {
            if (!isAvailable(left) || !isAvailable(right)) {
                return false;
            }
            owners.put(left, philosopherId);
            owners.put(right, philosopherId);
            return true;
        } finally {
            lock.unlock();
        }
    }

    public void releaseBoth(int left, int right, int philosopherId) {
        lock.lock();
        try {
            release(left, philosopherId);
            release(right, philosopherId);
        } finally {
            lock.unlock();
        }
    }

    private void reserveUnchecked(int forkId, int philosopherId) {
        Integer previous = owners.put(forkId, philosopherId);
        if (previous != null && previous != philosopherId) {
            log.warn("CONDITION DE COURSE : fourchette {} attribuée au philosophe {} alors que le philosophe {} la détient",
                    forkId, philosopherId, previous);
        }
    }

    private void pause() {
        try {
            Thread.sleep(unsafeDelayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public List<Fork> forks() {
        return IntStream.range(0, count)
                .mapToObj(id -> {
                    Integer owner = owners.get(id);
                    return new Fork(id, owner == null, owner);
                })
                .toList();
    }

    public void reset() {
        owners.clear();
    }
}
