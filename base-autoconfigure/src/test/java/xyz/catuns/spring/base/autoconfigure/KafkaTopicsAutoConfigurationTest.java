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

import java.util.Collection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class KafkaTopicsAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(KafkaTopicsAutoConfiguration.class));

    @Test
    void createsEachConfiguredTopic() {
        runner.withPropertyValues("base.kafka.topics.orders=shop.orders.v1", "base.kafka.topics.payments=shop.payments.v1",
                        "base.kafka.partitions=3", "base.kafka.replicas=2", "base.kafka.configs[retention.ms]=604800000")
                .run(context -> {
                    assertThat(newTopics(context))
                            .extracting(NewTopic::name, NewTopic::numPartitions, NewTopic::replicationFactor)
                            .containsExactlyInAnyOrder(
                                    org.assertj.core.groups.Tuple.tuple("shop.orders.v1", 3, (short) 2),
                                    org.assertj.core.groups.Tuple.tuple("shop.payments.v1", 3, (short) 2));
                    assertThat(newTopics(context))
                            .allSatisfy(topic -> assertThat(topic.configs()).containsEntry("retention.ms", "604800000"));
                });
    }

    @Test
    void looksTopicNamesUpByKey() {
        runner.withPropertyValues("base.kafka.topics.orders=shop.orders.v1")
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
            assertThat(context.getBean(KafkaTopicProperties.class))
                    .isEqualTo(new KafkaTopicProperties(null, 1, 1, null));
            assertThat(newTopics(context)).isEmpty();
        });
    }

    @Test
    void rejectsZeroPartitionsOrReplicas() {
        runner.withPropertyValues("base.kafka.partitions=0")
                .run(context -> assertThat(context).hasFailed()
                        .getFailure().rootCause().hasMessageContaining("partitions must be at least 1"));
        runner.withPropertyValues("base.kafka.replicas=0")
                .run(context -> assertThat(context).hasFailed()
                        .getFailure().rootCause().hasMessageContaining("replicas must be at least 1"));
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
