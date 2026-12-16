package xyz.catuns.spring.base.autoconfigure;

import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.test.util.ReflectionTestUtils;
import xyz.catuns.spring.base.autoconfigure.properties.KafkaTopicProperties;
import xyz.catuns.spring.base.autoconfigure.properties.KafkaTopicProperties.ResolvedTopic;

import java.util.Collection;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.groups.Tuple.tuple;

class KafkaTopicsAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(KafkaTopicsAutoConfiguration.class));

    @Test
    void eachTopicHasItsOwnSettings() {
        runner.withPropertyValues(
                        "base.kafka.topics.orders.name=shop.orders.v1",
                        "base.kafka.topics.orders.partitions=12",
                        "base.kafka.topics.orders.replicas=3",
                        "base.kafka.topics.audit.name=shop.audit.v1",
                        "base.kafka.topics.audit.partitions=1",
                        "base.kafka.topics.audit.replicas=3")
                .run(context -> assertThat(newTopics(context))
                        .extracting(NewTopic::name, NewTopic::numPartitions, NewTopic::replicationFactor)
                        .containsExactlyInAnyOrder(
                                tuple("shop.orders.v1", 12, (short) 3),
                                tuple("shop.audit.v1", 1, (short) 3)));
    }

    @Test
    void topicSettingsFallBackToDefaultsAndConfigsMerge() {
        runner.withPropertyValues(
                        "base.kafka.defaults.partitions=3",
                        "base.kafka.defaults.replicas=2",
                        "base.kafka.defaults.configs[min.insync.replicas]=2",
                        "base.kafka.defaults.configs[retention.ms]=604800000",
                        "base.kafka.topics.orders.partitions=12",
                        "base.kafka.topics.order-state.configs[cleanup.policy]=compact",
                        "base.kafka.topics.order-state.configs[retention.ms]=-1")
                .run(context -> {
                    KafkaTopicProperties properties = context.getBean(KafkaTopicProperties.class);

                    assertThat(properties.resolve("orders")).isEqualTo(new ResolvedTopic("orders", "orders", 12, 2,
                            Map.of("min.insync.replicas", "2", "retention.ms", "604800000"), true));
                    assertThat(properties.resolve("order-state")).isEqualTo(new ResolvedTopic("order-state",
                            "order-state", 3, 2,
                            Map.of("min.insync.replicas", "2", "retention.ms", "-1", "cleanup.policy", "compact"),
                            true));
                    assertThat(newTopics(context))
                            .filteredOn(topic -> topic.name().equals("order-state"))
                            .singleElement()
                            .satisfies(topic -> assertThat(topic.configs()).containsEntry("cleanup.policy", "compact"));
                });
    }

    @Test
    void unsetPartitionsAndReplicasUseTheBrokerDefaults() {
        runner.withPropertyValues("base.kafka.topics.orders.name=shop.orders.v1")
                .run(context -> {
                    assertThat(context.getBean(KafkaTopicProperties.class).resolve("orders"))
                            .extracting(ResolvedTopic::partitions, ResolvedTopic::replicas)
                            .containsExactly(null, null);
                    // NewTopic reports -1 when the broker decides
                    assertThat(newTopics(context))
                            .extracting(NewTopic::numPartitions, NewTopic::replicationFactor)
                            .containsExactly(tuple(-1, (short) -1));
                });
    }

    @Test
    void topicsOwnedElsewhereAreLookedUpButNotCreated() {
        runner.withPropertyValues(
                        "base.kafka.topics.orders.name=shop.orders.v1",
                        "base.kafka.topics.payments.name=billing.payments.v1",
                        "base.kafka.topics.payments.create=false")
                .run(context -> {
                    assertThat(context.getBean(KafkaTopicProperties.class).topic("payments"))
                            .isEqualTo("billing.payments.v1");
                    assertThat(newTopics(context)).extracting(NewTopic::name).containsExactly("shop.orders.v1");
                });
    }

    @Test
    void creationCanBeOffByDefaultAndOnPerTopic() {
        runner.withPropertyValues(
                        "base.kafka.defaults.create=false",
                        "base.kafka.topics.orders.create=true",
                        "base.kafka.topics.payments.name=billing.payments.v1")
                .run(context -> assertThat(newTopics(context)).extracting(NewTopic::name).containsExactly("orders"));
    }

    @Test
    void looksTopicNamesUpByKey() {
        runner.withPropertyValues("base.kafka.topics.orders.name=shop.orders.v1")
                .run(context -> {
                    KafkaTopicProperties topics = context.getBean(KafkaTopicProperties.class);
                    assertThat(topics.topic("orders")).isEqualTo("shop.orders.v1");
                    assertThatIllegalArgumentException().isThrownBy(() -> topics.topic("missing"))
                            .withMessageContaining("base.kafka.topics.missing");
                });
    }

    @Test
    void defaults() {
        runner.run(context -> {
            KafkaTopicProperties properties = context.getBean(KafkaTopicProperties.class);
            assertThat(properties.topics()).isEmpty();
            assertThat(properties.defaults())
                    .isEqualTo(new KafkaTopicProperties.TopicDefaults(null, null, Map.of(), true));
            assertThat(newTopics(context)).isEmpty();
        });
    }

    @Test
    void rejectsInvalidSettings() {
        runner.withPropertyValues("base.kafka.topics.orders.partitions=0")
                .run(context -> assertThat(context).hasFailed()
                        .getFailure().rootCause().hasMessageContaining("partitions must be at least 1"));
        runner.withPropertyValues("base.kafka.defaults.replicas=0")
                .run(context -> assertThat(context).hasFailed()
                        .getFailure().rootCause().hasMessageContaining("replicas must be at least 1"));
        runner.withPropertyValues("base.kafka.topics.orders.name= ")
                .run(context -> assertThat(context).hasFailed()
                        .getFailure().rootCause().hasMessageContaining("name must not be blank"));
    }

    @Test
    void rejectsTwoKeysForTheSameTopic() {
        runner.withPropertyValues("base.kafka.topics.orders.name=shop.orders.v1",
                        "base.kafka.topics.orders-again.name=shop.orders.v1")
                .run(context -> assertThat(context).hasFailed()
                        .getFailure().rootCause().hasMessageContaining("both name the topic 'shop.orders.v1'"));
    }

    @Test
    void backsOffWithoutSpringKafka() {
        runner.withClassLoader(new FilteredClassLoader(KafkaAdmin.class))
                .run(context -> assertThat(context)
                        .doesNotHaveBean(KafkaAdmin.NewTopics.class)
                        .doesNotHaveBean(KafkaTopicProperties.class));
    }

    /** What KafkaAdmin will create; NewTopics#getNewTopics is package-private. */
    private static Collection<NewTopic> newTopics(ApplicationContext context) {
        return ReflectionTestUtils.invokeMethod(context.getBean(KafkaAdmin.NewTopics.class), "getNewTopics");
    }
}
