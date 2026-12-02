package com.retail.inventory.service.impl;

import com.retail.inventory.config.RabbitMQProperties;
import com.retail.inventory.consumer.InventarioMovimientoValidator;
import com.retail.inventory.dto.InventarioAlertaEvent;
import com.retail.inventory.dto.InventarioMovimientoEvent;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import static com.retail.inventory.config.InventarioKafkaConfig.TOPIC_ALERTAS;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class InventarioAlertaProducer {
    private final KafkaTemplate<String, InventarioAlertaEvent> kafkaTemplate;
    private final RabbitMQProperties properties;
    private final InventarioMovimientoValidator validator;

    @PostConstruct
    void registrarConfiguracion() {
        log.info("Alertas Kafka habilitadas topic={} umbralCritico={}", TOPIC_ALERTAS, properties.getStockCriticoUmbral());
    }

    @TransactionalEventListener
    public void publicar(InventarioMovimientoEvent movement) {
        try {
            String key = movement == null ? null : java.util.Objects.toString(movement.productoId(), null);
            validator.validar(movement, key);
            int umbral = properties.getStockCriticoUmbral();
            if (movement.stockNuevo() > umbral) {
                return;
            }
            var event = new InventarioAlertaEvent(movement.eventId(), movement.productoId(), movement.sku(),
                movement.nombre(), movement.stockNuevo(), umbral, movement.fecha(), movement.usuario());
            validator.validar(event, key);
            kafkaTemplate.send(TOPIC_ALERTAS, key, event).whenComplete((result, error) -> {
                if (error != null) {
                    registrarFallo(movement, "asincrono", error);
                } else {
                    var metadata = result.getRecordMetadata();
                    log.info("Alerta Kafka publicada topic={} eventId={} productoId={} partition={} offset={}",
                        TOPIC_ALERTAS, event.eventId(), event.productoId(), metadata.partition(), metadata.offset());
                }
            });
        } catch (RuntimeException error) {
            registrarFallo(movement, "sincrono", error);
        }
    }

    private void registrarFallo(InventarioMovimientoEvent event, String stage, Throwable error) {
        log.error("Fallo Kafka post-commit topic={} eventId={} productoId={} etapa={} error={}",
            TOPIC_ALERTAS, event == null ? null : event.eventId(), event == null ? null : event.productoId(),
            stage, error.getClass().getSimpleName());
    }
}
