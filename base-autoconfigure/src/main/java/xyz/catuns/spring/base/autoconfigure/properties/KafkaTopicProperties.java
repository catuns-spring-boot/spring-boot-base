package xyz.catuns.spring.base.autoconfigure.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.Map;

/**
 * Kafka topics to create on startup. Inject this bean to look topic names up by key:
 * {@code topics.topic("orders")}.
 *
 * @param topics     Topic names by key, for example {@code orders: shop.orders.v1}.
 * @param partitions Partitions of each created topic.
 * @param replicas   Replicas of each created topic.
 * @param configs    Topic configuration applied to each created topic, for example
 *                   {@code retention.ms: 604800000}.
 */
@ConfigurationProperties(prefix = KafkaTopicProperties.PREFIX)
public record KafkaTopicProperties(
        Map<String, String> topics,
        @DefaultValue("1") int partitions,
        @DefaultValue("1") int replicas,
        Map<String, String> configs
) {

    public static final String PREFIX = "base.kafka";

    public KafkaTopicProperties {
        if (partitions < 1) {
            throw new IllegalArgumentException(PREFIX + ".partitions must be at least 1, but was " + partitions);
        }
        if (replicas < 1) {
            throw new IllegalArgumentException(PREFIX + ".replicas must be at least 1, but was " + replicas);
        }
        topics = topics == null ? Map.of() : Map.copyOf(topics);
        configs = configs == null ? Map.of() : Map.copyOf(configs);
    }

    /**
     * The topic name for a key.
     *
     * @throws IllegalArgumentException if {@code base.kafka.topics.<key>} is not set
     */
    public String topic(String key) {
        String name = topics.get(key);
        if (name == null) {
            throw new IllegalArgumentException("No topic configured for " + PREFIX + ".topics." + key);
        }
        return name;
    }
}
