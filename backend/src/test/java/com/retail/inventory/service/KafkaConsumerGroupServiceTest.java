package com.retail.inventory.service;

import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.Test;

import static com.retail.inventory.service.KafkaConsumerGroupService.evaluate;
import static org.assertj.core.api.Assertions.assertThat;

class KafkaConsumerGroupServiceTest {
    private final TopicPartition partition = new TopicPartition("demo.offsets", 0);

    @Test
    void distinguishesExpiredOffsetFromAnEmptyUpToDateLog() {
        var expired = evaluate(partition, 3L, 4L, 4L);
        assertThat(expired.status()).isEqualTo("BEFORE_LOG_START");
        assertThat(expired.emptyLog()).isTrue();
        assertThat(expired.lag()).isNull();

        var current = evaluate(partition, 4L, 4L, 4L);
        assertThat(current.status()).isEqualTo("CALCULABLE");
        assertThat(current.emptyLog()).isTrue();
        assertThat(current.lag()).isZero();
    }

    @Test
    void leavesLagIndeterminateWhenTheBrokerCannotSupplyTheLogRange() {
        var unknown = evaluate(partition, 4L, null, 5L);
        assertThat(unknown.status()).isEqualTo("LOG_RANGE_UNAVAILABLE");
        assertThat(unknown.emptyLog()).isNull();
        assertThat(unknown.lag()).isNull();
    }
}
