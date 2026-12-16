package xyz.catuns.spring.base.properties;

import java.util.HashMap;
import java.util.Map;

/**
 * Kafka broker properties
 * @author Devin Catuns
 * @since 1.0.0
 */
public class KafkaTopicProperties {
    /**
     * Map key to value topic name
     */
    private Map<String, String> topics = new HashMap<>();
    /**
     * Additional configuration properties to
     * apply to NewTopic builder
     */
    private Map<String, String> configs = new HashMap<>();
    /**
     * Number of partitions to apply to new topics
     */
    private Integer partitions = 1;
    /**
     * Number of replicas to apply to new topics
     */
    private Integer replicas = 1;

    public Map<String, String> getTopics() {
        return topics;
    }

    public void setTopics(Map<String, String> topics) {
        this.topics = topics;
    }

    public Map<String, String> getConfigs() {
        return configs;
    }

    public void setConfigs(Map<String, String> configs) {
        this.configs = configs;
    }

    public Integer getPartitions() {
        return partitions;
    }

    public void setPartitions(Integer partitions) {
        this.partitions = partitions;
    }

    public Integer getReplicas() {
        return replicas;
    }

    public void setReplicas(Integer replicas) {
        this.replicas = replicas;
    }
}
