package com.retail.inventory.consumer;

import com.retail.inventory.dto.InventarioAlertaEvent;
import com.retail.inventory.service.AlertaInventarioService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import static com.retail.inventory.config.InventarioKafkaConfig.TOPIC_ALERTAS;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class InventarioAlertaConsumer {
    public static final String LISTENER_ID = "inventario-alertas";
    private final InventarioMovimientoValidator validator;
    private final AlertaInventarioService service;
    private final InventarioKafkaPersistence persistence;

    @KafkaListener(id = LISTENER_ID, topics = TOPIC_ALERTAS, groupId = "${app.kafka.alertas-group-id}",
        containerFactory = "inventarioKafkaListenerContainerFactory",
        properties = "spring.json.value.default.type=com.retail.inventory.dto.InventarioAlertaEvent")
    public void consumir(ConsumerRecord<String, InventarioAlertaEvent> record) {
        InventarioAlertaEvent event = record.value();
        validator.validar(event, record.key());
        boolean registrado = persistence.persist(record, event.eventId(), () -> service.registrar(event));
        log.info("Alerta Kafka procesada eventId={} productoId={} stock={} umbral={} registrada={}",
            event.eventId(), event.productoId(), event.stockActual(), event.umbral(), registrado);
    }
}
