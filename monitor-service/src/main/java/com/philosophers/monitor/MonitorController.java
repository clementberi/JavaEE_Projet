package com.philosophers.monitor;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class MonitorController {

    private final EventStore store;

    public MonitorController(EventStore store) {
        this.store = store;
    }

    @PostMapping("/events")
    public void receive(@RequestBody PhilosopherEvent event) {
        if (event.state() == null || event.philosopherId() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Événement invalide");
        }
        store.record(event);
    }

    @GetMapping("/api/status")
    public List<PhilosopherStatus> status() {
        return store.statuses();
    }

    @GetMapping("/api/events")
    public List<PhilosopherEvent> events() {
        return store.events();
    }
}
