package org.ghizlane.creditservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicsConfig {

    @Bean
    NewTopic creditSubmittedTopic(@Value("${ebank.kafka.topics.submitted}") String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic creditDecidedTopic(@Value("${ebank.kafka.topics.decided}") String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }
}
