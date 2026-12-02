package com.philosophers.monitor;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

/** Stockage en mémoire ; toutes les méthodes sont synchronisées pour rester thread-safe. */
@Component
public class EventStore {

    private static final int HISTORY_SIZE = 100;

    private final Deque<PhilosopherEvent> history = new ArrayDeque<>();
    private final Map<Integer, PhilosopherStatus> statuses = new TreeMap<>();

    public synchronized void record(PhilosopherEvent event) {
        history.addLast(event);
        if (history.size() > HISTORY_SIZE) {
            history.removeFirst();
        }

        PhilosopherStatus current = statuses.get(event.philosopherId());
        int meals = current == null ? 0 : current.mealsCompleted();
        if (event.state() == PhilosopherState.DONE) {
            meals++;
        }

        // Un événement arrivé en retard compte dans l'historique mais ne fait pas reculer l'état.
        boolean newer = current == null || event.logicalClock() > current.logicalClock();
        statuses.put(event.philosopherId(), new PhilosopherStatus(
                event.philosopherId(),
                newer ? event.state() : current.state(),
                newer ? event.logicalClock() : current.logicalClock(),
                meals));
    }

    public synchronized List<PhilosopherStatus> statuses() {
        return new ArrayList<>(statuses.values());
    }

    /** Les derniers événements, dans l'ordre de réception. */
    public synchronized List<PhilosopherEvent> events() {
        return new ArrayList<>(history);
    }
}
