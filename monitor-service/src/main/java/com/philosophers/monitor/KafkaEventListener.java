package com.philosophers.monitor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class KafkaEventListener {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventListener.class);

    private final EventStore store;

    public KafkaEventListener(EventStore store) {
        this.store = store;
    }

    @KafkaListener(topics = KafkaTopicConfig.TOPIC, groupId = "monitor-group")
    public void consume(PhilosopherEvent event) {
        if (event.state() == null || event.philosopherId() < 0) {
            log.warn("Événement Kafka invalide ignoré : {}", event);
            return;
        }
        log.info("Message Kafka consommé : {}", event);
        store.record(event);
    }
}
