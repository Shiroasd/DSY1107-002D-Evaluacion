package com.retail.inventory.service.impl;

import com.retail.inventory.dto.InventarioMovimientoEvent;
import com.retail.inventory.consumer.InventarioMovimientoValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import static com.retail.inventory.config.InventarioKafkaConfig.TOPIC;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class InventarioMovimientoProducer {
    private final KafkaTemplate<String, InventarioMovimientoEvent> kafkaTemplate;
    private final InventarioMovimientoValidator validator;

    @TransactionalEventListener
    public void publicar(InventarioMovimientoEvent event) {
        // shortcut: un fallo tras el commit puede perder el evento, usar outbox si se exige entrega durable.
        try {
            String key = event == null ? null : java.util.Objects.toString(event.productoId(), null);
            validator.validar(event, key);
            kafkaTemplate.send(TOPIC, key, event).whenComplete((result, error) -> {
                if (error != null) {
                    registrarFallo(event, "asincrono", error);
                } else {
                    log.info("Movimiento publicado topic={} eventId={} productoId={} partition={} offset={}",
                        TOPIC, event.eventId(), event.productoId(), result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
                }
            });
        } catch (RuntimeException error) {
            registrarFallo(event, "sincrono", error);
        }
    }

    private void registrarFallo(InventarioMovimientoEvent event, String stage, Throwable error) {
        log.error("Fallo Kafka post-commit topic={} eventId={} productoId={} etapa={} error={}",
            TOPIC, event == null ? null : event.eventId(), event == null ? null : event.productoId(),
            stage, error.getClass().getSimpleName());
    }
}
