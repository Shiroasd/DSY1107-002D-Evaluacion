package com.retail.inventory.consumer;

import com.retail.inventory.dto.InventarioMovimientoEvent;
import com.retail.inventory.service.AnaliticaInventarioService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import static com.retail.inventory.config.InventarioKafkaConfig.TOPIC;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class InventarioAnaliticaConsumer {
    public static final String LISTENER_ID = "inventario-analitica";

    private final InventarioMovimientoValidator validator;
    private final AnaliticaInventarioService service;
    private final InventarioKafkaPersistence persistence;

    @KafkaListener(id = LISTENER_ID, topics = TOPIC, groupId = "${app.kafka.analitica-group-id}",
        containerFactory = "inventarioKafkaListenerContainerFactory")
    public void consumir(ConsumerRecord<String, InventarioMovimientoEvent> record) {
        var event = validator.validar(record);
        boolean aplicado = persistence.persist(record, event.eventId(), () -> service.procesar(event));
        log.info("Analitica Kafka eventId={} productoId={} aplicado={}", event.eventId(), event.productoId(), aplicado);
    }
}
