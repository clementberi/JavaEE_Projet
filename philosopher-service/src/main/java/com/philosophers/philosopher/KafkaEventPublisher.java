package com.philosophers.philosopher;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class KafkaEventPublisher implements EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventPublisher.class);

    private final KafkaTemplate<String, PhilosopherEvent> kafkaTemplate;

    public KafkaEventPublisher(KafkaTemplate<String, PhilosopherEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public void send(PhilosopherEvent event) {
        // La clé garantit que les événements d'un philosophe vont dans la même partition, donc restent ordonnés.
        String key = String.valueOf(event.philosopherId());
        try {
            kafkaTemplate.send(KafkaTopicConfig.TOPIC, key, event).whenComplete((result, error) -> {
                if (error != null) {
                    warn(event, error);
                }
            });
        } catch (RuntimeException e) {
            warn(event, e);
        }
    }

    private void warn(PhilosopherEvent event, Throwable error) {
        log.warn("Kafka indisponible, événement {} (horloge {}) non transmis : {}",
                event.state(), event.logicalClock(), error.getMessage());
    }
}
