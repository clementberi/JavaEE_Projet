package com.philosophers.philosopher;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class KafkaTopicConfig {

    public static final String TOPIC = "philosopher-events";

    @Bean
    public NewTopic philosopherEventsTopic() {
        return TopicBuilder.name(TOPIC).partitions(5).replicas(1).build();
    }
}
