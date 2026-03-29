package com.frauddetect.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Value("${fraud.kafka.topic}")
    private String topic;

    @Value("${fraud.kafka.partitions}")
    private int partitions;

    @Value("${fraud.kafka.replication-factor}")
    private int replicationFactor;

    @Bean
    public NewTopic transactionsTopic() {
        return TopicBuilder.name(topic)
            .partitions(partitions)
            .replicas(replicationFactor)
            .build();
    }
}
