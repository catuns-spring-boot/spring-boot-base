package xyz.catuns.spring.base.autoconfigure;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import xyz.catuns.spring.base.autoconfigure.properties.KafkaTopicProperties;

/**
 * Creates the topics listed in {@code base.kafka.topics} through Spring Kafka's {@link KafkaAdmin}.
 */
@AutoConfiguration
@ConditionalOnClass({KafkaAdmin.class, NewTopic.class})
@EnableConfigurationProperties(KafkaTopicProperties.class)
public class KafkaTopicsAutoConfiguration {

    @Bean
    public KafkaAdmin.NewTopics baseKafkaTopics(KafkaTopicProperties properties) {
        return new KafkaAdmin.NewTopics(properties.topics().values().stream()
                .distinct()
                .map(name -> TopicBuilder.name(name)
                        .partitions(properties.partitions())
                        .replicas(properties.replicas())
                        .configs(properties.configs())
                        .build())
                .toArray(NewTopic[]::new));
    }
}
