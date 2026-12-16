package xyz.catuns.spring.base.autoconfigure.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Kafka topics of the application, by key. Inject this bean to look names up by key:
 * {@code topics.topic("orders")}.
 * <p>
 * Each setting of a topic falls back to {@code defaults}, then to the broker's own default
 * ({@code num.partitions}, {@code default.replication.factor}, ...). Configs are merged key by key.
 *
 * @param topics   Topics by key. The key is what code looks a topic up with; the name defaults to it.
 * @param defaults Settings for every topic that does not set its own.
 */
@ConfigurationProperties(prefix = KafkaTopicProperties.PREFIX)
public record KafkaTopicProperties(
        Map<String, Topic> topics,
        @DefaultValue TopicDefaults defaults
) {

    public static final String PREFIX = "base.kafka";

    public KafkaTopicProperties {
        topics = topics == null ? Map.of() : Map.copyOf(topics);
        defaults = defaults == null ? new TopicDefaults(null, null, null, true) : defaults;

        Map<String, String> keysByName = new HashMap<>();
        for (Map.Entry<String, Topic> entry : topics.entrySet()) {
            String name = entry.getValue().nameOr(entry.getKey());
            String other = keysByName.putIfAbsent(name, entry.getKey());
            if (other != null) {
                throw new IllegalArgumentException(PREFIX + ".topics." + other + " and " + PREFIX + ".topics."
                        + entry.getKey() + " both name the topic '" + name + "'");
            }
        }
    }

    /**
     * The topic name for a key.
     *
     * @throws IllegalArgumentException if {@code base.kafka.topics.<key>} is not configured
     */
    public String topic(String key) {
        return resolve(key).name();
    }

    /**
     * A topic with its defaults applied.
     *
     * @throws IllegalArgumentException if {@code base.kafka.topics.<key>} is not configured
     */
    public ResolvedTopic resolve(String key) {
        Topic topic = topics.get(key);
        if (topic == null) {
            throw new IllegalArgumentException("No topic configured for " + PREFIX + ".topics." + key);
        }
        return resolve(key, topic);
    }

    /** Every topic with its defaults applied. */
    public List<ResolvedTopic> resolved() {
        return topics.entrySet().stream()
                .map(entry -> resolve(entry.getKey(), entry.getValue()))
                .toList();
    }

    private ResolvedTopic resolve(String key, Topic topic) {
        Map<String, String> configs = new LinkedHashMap<>(defaults.configs());
        configs.putAll(topic.configs());
        return new ResolvedTopic(
                key,
                topic.nameOr(key),
                topic.partitions() != null ? topic.partitions() : defaults.partitions(),
                topic.replicas() != null ? topic.replicas() : defaults.replicas(),
                Map.copyOf(configs),
                topic.create() != null ? topic.create() : defaults.create());
    }

    /**
     * One topic. Settings left unset come from {@code base.kafka.defaults}.
     *
     * @param name       Topic name. Defaults to the key.
     * @param partitions Number of partitions.
     * @param replicas   Replication factor.
     * @param configs    Topic configuration, for example {@code cleanup.policy: compact} or
     *                   {@code retention.ms: 604800000}. Merged over the default configs.
     * @param create     Create the topic on startup. Set to {@code false} for a topic another
     *                   application owns, to look its name up only.
     */
    public record Topic(String name, Integer partitions, Integer replicas, Map<String, String> configs,
                        Boolean create) {

        public Topic {
            if (name != null && name.isBlank()) {
                throw new IllegalArgumentException("name must not be blank");
            }
            requireAtLeastOne("partitions", partitions);
            requireAtLeastOne("replicas", replicas);
            configs = configs == null ? Map.of() : Map.copyOf(configs);
        }

        String nameOr(String key) {
            return name != null ? name : key;
        }
    }

    /**
     * Settings for every topic that does not set its own. Unset partitions and replicas fall back
     * to the broker's defaults.
     *
     * @param partitions Number of partitions.
     * @param replicas   Replication factor.
     * @param configs    Topic configuration applied to every topic, for example
     *                   {@code min.insync.replicas: 2}.
     * @param create     Create topics on startup. {@code spring.kafka.admin.auto-create=false}
     *                   turns topic creation off altogether.
     */
    public record TopicDefaults(Integer partitions, Integer replicas, Map<String, String> configs,
                                @DefaultValue("true") boolean create) {

        public TopicDefaults {
            requireAtLeastOne("partitions", partitions);
            requireAtLeastOne("replicas", replicas);
            configs = configs == null ? Map.of() : Map.copyOf(configs);
        }
    }

    /**
     * A topic with {@code base.kafka.defaults} applied. {@code partitions} and {@code replicas} are
     * {@code null} when the broker's default applies.
     */
    public record ResolvedTopic(String key, String name, Integer partitions, Integer replicas,
                                Map<String, String> configs, boolean create) {
    }

    private static void requireAtLeastOne(String setting, Integer value) {
        if (value != null && value < 1) {
            throw new IllegalArgumentException(setting + " must be at least 1, but was " + value);
        }
    }
}
