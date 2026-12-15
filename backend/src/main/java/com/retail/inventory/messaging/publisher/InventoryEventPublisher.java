package com.retail.inventory.messaging.publisher;

import com.retail.inventory.config.RabbitMQProperties;
import com.retail.inventory.messaging.event.InventoryEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/**
 * Publicador de eventos de inventario hacia el broker RabbitMQ.
 * Implementa manejo defensivo de excepciones para asegurar que una indisponibilidad
 * del broker AMQP nunca aborte o degrade las transacciones en base de datos.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryEventPublisher {

    private final ConfirmedRabbitPublisher publisher;
    private final RabbitMQProperties rabbitMQProperties;

    /**
     * Emite una alerta de stock crítico hacia el exchange temático con routing key de stock bajo.
     *
     * @param productId identificador único del producto
     * @param sku código SKU
     * @param name nombre del producto
     * @param stock cantidad actual en stock (crítico <= 5)
     */
    public void publishCriticalStockAlert(Long productId, String sku, String name, Integer stock) {
        InventoryEvent event = InventoryEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("STOCK_CRITICAL")
                .productId(productId)
                .sku(sku)
                .name(name)
                .stock(stock)
                .timestamp(Instant.now())
                .build();

        String exchange = rabbitMQProperties.getExchanges().getInventoryTopic();
        String routingKey = rabbitMQProperties.getRoutingKeys().getProductStockLow();

        publish(exchange, routingKey, event);
    }

    /**
     * Emisión genérica con captura defensiva de fallos de conectividad o broker.
     */
    public void publish(String exchange, String routingKey, InventoryEvent event) {
        if (event == null || event.getEventId() == null || event.getEventId().isBlank()
                || event.getProductId() == null || event.getProductId() <= 0
                || event.getStock() == null || event.getStock() < 0 || event.getTimestamp() == null) {
            log.warn("Evento AMQP invalido exchange={} routingKey={}", exchange, routingKey);
            return;
        }
        publisher.send(exchange, routingKey, event, event.getEventId());
    }
}
