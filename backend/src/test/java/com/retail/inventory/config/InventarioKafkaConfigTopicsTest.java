package com.retail.inventory.config;

import org.apache.kafka.common.config.TopicConfig;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class InventarioKafkaConfigTopicsTest {
    private final InventarioKafkaConfig config = new InventarioKafkaConfig();

    @Test
    void declaresBusinessAndDlqTopicsWithThreePartitionsAndQuorumOfTwo() {
        var topics = List.of(
            config.movimientosTopic(3, 2),
            config.alertasTopic(3, 2),
            config.movimientosDlqTopic(3, 2),
            config.alertasDlqTopic(3, 2)
        );
        assertThat(topics).allSatisfy(topic -> {
            assertThat(topic.numPartitions()).isEqualTo(3);
            assertThat(topic.replicationFactor()).isEqualTo((short) 3);
            assertThat(topic.configs()).containsEntry(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, "2")
                .containsEntry(TopicConfig.RETENTION_MS_CONFIG, "604800000")
                .containsEntry(TopicConfig.CLEANUP_POLICY_CONFIG, "delete");
        });
    }

    @Test
    void supportsSingleBrokerTestsAndRejectsImpossibleQuorum() {
        assertThat(config.movimientosTopic(1, 1).configs())
            .containsEntry(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, "1");
        assertThatIllegalArgumentException().isThrownBy(() -> config.alertasTopic(1, 2));
    }
}
