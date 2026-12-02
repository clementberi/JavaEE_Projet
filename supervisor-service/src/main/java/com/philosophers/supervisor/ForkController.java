package com.philosophers.supervisor;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/forks")
public class ForkController {

    private static final Logger log = LoggerFactory.getLogger(ForkController.class);

    private final ForkRegistry registry;

    public ForkController(ForkRegistry registry) {
        this.registry = registry;
    }

    @GetMapping
    public List<Fork> forks() {
        return registry.forks();
    }

    @GetMapping("/{id}/available")
    public boolean available(@PathVariable("id") int id) {
        check(id);
        return registry.isAvailable(id);
    }

    @PostMapping("/{id}/acquire")
    public boolean acquire(@PathVariable("id") int id, @RequestParam("philosopherId") int philosopherId) {
        check(id);
        boolean acquired = registry.acquire(id, philosopherId);
        log.info("Fourchette {} {} au philosophe {}", id, acquired ? "attribuée" : "refusée", philosopherId);
        return acquired;
    }

    @PostMapping("/{id}/release")
    public boolean release(@PathVariable("id") int id, @RequestParam("philosopherId") int philosopherId) {
        check(id);
        boolean released = registry.release(id, philosopherId);
        if (released) {
            log.info("Fourchette {} libérée par le philosophe {}", id, philosopherId);
        }
        return released;
    }

    @PostMapping("/acquire-both-unsafe")
    public boolean acquireBothUnsafe(@RequestParam("philosopherId") int philosopherId,
            @RequestParam("left") int left, @RequestParam("right") int right) {
        checkPair(left, right);
        boolean acquired = registry.acquireBothUnsafe(left, right, philosopherId);
        logPair(acquired, left, right, philosopherId);
        return acquired;
    }

    @PostMapping("/acquire-both")
    public boolean acquireBoth(@RequestParam("philosopherId") int philosopherId,
            @RequestParam("left") int left, @RequestParam("right") int right) {
        checkPair(left, right);
        boolean acquired = registry.acquireBoth(left, right, philosopherId);
        logPair(acquired, left, right, philosopherId);
        return acquired;
    }

    @PostMapping("/release-both")
    public void releaseBoth(@RequestParam("philosopherId") int philosopherId,
            @RequestParam("left") int left, @RequestParam("right") int right) {
        checkPair(left, right);
        registry.releaseBoth(left, right, philosopherId);
        log.info("Fourchettes {} et {} libérées par le philosophe {}", left, right, philosopherId);
    }

    @PostMapping("/reset")
    public void reset() {
        registry.reset();
        log.info("Toutes les fourchettes sont libérées");
    }

    private void logPair(boolean acquired, int left, int right, int philosopherId) {
        log.info("Fourchettes {} et {} {} au philosophe {}",
                left, right, acquired ? "attribuées" : "refusées", philosopherId);
    }

    private void checkPair(int left, int right) {
        check(left);
        check(right);
        if (left == right) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Les deux fourchettes doivent être différentes");
        }
    }

    private void check(int id) {
        if (!registry.exists(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fourchette inconnue : " + id);
        }
    }
}
