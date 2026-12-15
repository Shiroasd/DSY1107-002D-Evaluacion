package com.retail.inventory;

import com.retail.inventory.consumer.InventarioAlertaConsumer;
import com.retail.inventory.consumer.InventarioMovimientoConsumer;
import com.retail.inventory.dto.InventarioAlertaEvent;
import com.retail.inventory.dto.InventarioMovimientoEvent;
import com.retail.inventory.service.AlertaInventarioService;
import com.retail.inventory.service.MovimientoInventarioService;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static com.retail.inventory.config.InventarioKafkaConfig.TOPIC;
import static com.retail.inventory.config.InventarioKafkaConfig.TOPIC_ALERTAS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest(properties = {
    "app.kafka.enabled=true", "app.kafka.replication-factor=1",
    "spring.datasource.url=jdbc:h2:mem:recovery-${random.uuid};DB_CLOSE_ON_EXIT=FALSE",
    "spring.jpa.hibernate.ddl-auto=create-drop", "spring.sql.init.mode=always",
    "spring.rabbitmq.listener.simple.auto-startup=false"
})
@EmbeddedKafka(kraft = false)
@DirtiesContext
class InventarioKafkaRecoveryTest {
    @Autowired KafkaTemplate<String, Object> kafka;
    @Autowired Admin admin;
    @Autowired KafkaListenerEndpointRegistry registry;
    @SpyBean MovimientoInventarioService history;
    @SpyBean AlertaInventarioService alerts;

    @Test
    void prolongedFailurePreservesOffsetsAndReplaysAfterControlledRestart() throws Exception {
        var first = movement();
        var failed = movement();
        var firstAlert = alert(first);
        var failedAlert = alert(failed);
        var moves = new TopicPartition(TOPIC, 0);
        var critical = new TopicPartition(TOPIC_ALERTAS, 0);
        var historyGroup = "inventario-historial-group";
        var alertGroup = "inventario-alertas-group";
        var movementListener = registry.getListenerContainer(InventarioMovimientoConsumer.LISTENER_ID);
        var alertListener = registry.getListenerContainer(InventarioAlertaConsumer.LISTENER_ID);

        kafka.send(TOPIC, 0, "1", first).get(10, TimeUnit.SECONDS);
        kafka.send(TOPIC_ALERTAS, 0, "1", firstAlert).get(10, TimeUnit.SECONDS);
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            assertThat(committed(historyGroup, moves)).isEqualTo(1);
            assertThat(committed(alertGroup, critical)).isEqualTo(1);
        });

        var unavailable = new TransientDataAccessResourceException("test");
        doThrow(unavailable).when(history).registrar(argThat(event -> failed.equals(event)));
        doThrow(unavailable).when(alerts).registrar(argThat(event -> failedAlert.equals(event)));
        kafka.send(TOPIC, 0, "1", failed).get(10, TimeUnit.SECONDS);
        kafka.send(TOPIC_ALERTAS, 0, "1", failedAlert).get(10, TimeUnit.SECONDS);
        await().atMost(Duration.ofSeconds(20)).until(() -> !movementListener.isRunning() && !alertListener.isRunning());
        verify(history, times(3)).registrar(failed);
        verify(alerts, times(3)).registrar(failedAlert);
        assertThat(committed(historyGroup, moves)).isEqualTo(1);
        assertThat(committed(alertGroup, critical)).isEqualTo(1);

        reset(history, alerts);
        movementListener.start();
        alertListener.start();
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            assertThat(committed(historyGroup, moves)).isEqualTo(2);
            assertThat(committed(alertGroup, critical)).isEqualTo(2);
        });
        verify(history).registrar(failed);
        verify(alerts).registrar(failedAlert);
    }

    private Long committed(String group, TopicPartition partition) throws Exception {
        var offset = admin.listConsumerGroupOffsets(group).partitionsToOffsetAndMetadata()
            .get(5, TimeUnit.SECONDS).get(partition);
        return offset == null ? null : offset.offset();
    }

    private InventarioMovimientoEvent movement() {
        return new InventarioMovimientoEvent(UUID.randomUUID(), 1L, "TEST", "Producto", 5, 3, -2,
            InventarioMovimientoEvent.Tipo.SALIDA, Instant.now(), null);
    }

    private InventarioAlertaEvent alert(InventarioMovimientoEvent event) {
        return new InventarioAlertaEvent(event.eventId(), 1L, "TEST", "Producto", 3, 3, event.fecha(), null);
    }
}
