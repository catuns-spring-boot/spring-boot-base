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
 * Creates the topics in {@code base.kafka.topics} (except those with {@code create: false}) through
 * Spring Kafka's {@link KafkaAdmin}. Boot's {@code spring.kafka.admin.*} settings still apply: for
 * example {@code auto-create=false} turns creation off, and {@code modify-topic-configs=true} lets
 * config changes reach existing topics.
 */
@AutoConfiguration
@ConditionalOnClass({KafkaAdmin.class, NewTopic.class})
@EnableConfigurationProperties(KafkaTopicProperties.class)
public class KafkaTopicsAutoConfiguration {

    @Bean
    public KafkaAdmin.NewTopics baseKafkaTopics(KafkaTopicProperties properties) {
        return new KafkaAdmin.NewTopics(properties.resolved().stream()
                .filter(KafkaTopicProperties.ResolvedTopic::create)
                .map(KafkaTopicsAutoConfiguration::newTopic)
                .toArray(NewTopic[]::new));
    }

    private static NewTopic newTopic(KafkaTopicProperties.ResolvedTopic topic) {
        TopicBuilder builder = TopicBuilder.name(topic.name()).configs(topic.configs());
        // Left unset, the broker's num.partitions and default.replication.factor apply
        if (topic.partitions() != null) {
            builder.partitions(topic.partitions());
        }
        if (topic.replicas() != null) {
            builder.replicas(topic.replicas());
        }
        return builder.build();
    }
}
