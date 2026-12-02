package com.philosophers.philosopher;

import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "false", matchIfMissing = true)
public class MonitorClient implements EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(MonitorClient.class);

    private final RestTemplate restTemplate;

    public MonitorClient(RestTemplateBuilder builder, @Value("${monitor.url}") String monitorUrl) {
        this.restTemplate = builder
                .rootUri(monitorUrl)
                .connectTimeout(Duration.ofSeconds(2))
                .readTimeout(Duration.ofSeconds(2))
                .build();
    }

    /** Un moniteur indisponible ne doit pas interrompre le cycle du philosophe. */
    @Override
    public void send(PhilosopherEvent event) {
        try {
            restTemplate.postForEntity("/events", event, Void.class);
        } catch (RestClientException e) {
            log.warn("Moniteur injoignable, événement {} (horloge {}) non transmis : {}",
                    event.state(), event.logicalClock(), e.getMessage());
        }
    }
}
