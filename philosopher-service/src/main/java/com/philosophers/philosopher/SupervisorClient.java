package com.philosophers.philosopher;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class SupervisorClient {

    private final RestTemplate restTemplate;

    public SupervisorClient(RestTemplateBuilder builder, @Value("${supervisor.url}") String supervisorUrl) {
        this.restTemplate = builder
                .rootUri(supervisorUrl)
                .connectTimeout(Duration.ofSeconds(2))
                .readTimeout(Duration.ofSeconds(2))
                .build();
    }

    public boolean isAvailable(int forkId) {
        return Boolean.TRUE.equals(
                restTemplate.getForObject("/forks/{id}/available", Boolean.class, forkId));
    }

    public boolean acquire(int forkId, int philosopherId) {
        return post("/forks/{id}/acquire?philosopherId={philosopherId}", forkId, philosopherId);
    }

    public boolean release(int forkId, int philosopherId) {
        return post("/forks/{id}/release?philosopherId={philosopherId}", forkId, philosopherId);
    }

    public boolean acquireBothUnsafe(int left, int right, int philosopherId) {
        return postPair("/forks/acquire-both-unsafe", left, right, philosopherId);
    }

    public boolean acquireBoth(int left, int right, int philosopherId) {
        return postPair("/forks/acquire-both", left, right, philosopherId);
    }

    public void releaseBoth(int left, int right, int philosopherId) {
        postPair("/forks/release-both", left, right, philosopherId);
    }

    private boolean postPair(String path, int left, int right, int philosopherId) {
        return Boolean.TRUE.equals(restTemplate.postForObject(
                path + "?philosopherId={philosopherId}&left={left}&right={right}",
                null, Boolean.class, philosopherId, left, right));
    }

    private boolean post(String path, int forkId, int philosopherId) {
        return Boolean.TRUE.equals(
                restTemplate.postForObject(path, null, Boolean.class, forkId, philosopherId));
    }
}
