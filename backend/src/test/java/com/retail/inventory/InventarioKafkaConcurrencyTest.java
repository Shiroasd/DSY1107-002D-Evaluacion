package com.retail.inventory;

import com.retail.inventory.service.KafkaConsumerGroupService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(properties = {
    "app.kafka.enabled=true",
    "app.kafka.replication-factor=1",
    "app.kafka.listener-concurrency=3",
    "spring.datasource.url=jdbc:h2:mem:concurrency-${random.uuid};DB_CLOSE_ON_EXIT=FALSE",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.sql.init.mode=always",
    "spring.rabbitmq.listener.simple.auto-startup=false"
})
@EmbeddedKafka(kraft = false)
@DirtiesContext
class InventarioKafkaConcurrencyTest {

    @Autowired
    private KafkaConsumerGroupService consumerGroups;

    @Test
    void distributesThreePartitionsAcrossThreeConcurrentConsumers() {
        await().atMost(20, TimeUnit.SECONDS).untilAsserted(() -> {
            var details = consumerGroups.describe("inventario-historial-group");
            assertThat(details.state()).isEqualTo("STABLE");
            assertThat(details.members()).hasSize(3);
            assertThat(details.members()).allSatisfy(member ->
                assertThat(member.assignments()).hasSize(1));
        });
    }
}
