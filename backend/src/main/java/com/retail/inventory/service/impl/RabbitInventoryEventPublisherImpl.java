package com.retail.inventory.service.impl;

import com.retail.inventory.config.RabbitMQProperties;
import com.retail.inventory.dto.StockModificadoEvent;
import com.retail.inventory.service.InventoryEventPublisher;
import com.retail.inventory.messaging.publisher.ConfirmedRabbitPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;
/**
 * Publicación asíncrona de eventos con Spring AMQP. Nombres de exchange y routing keys vienen de
 * RabbitMQProperties; un fallo del broker se registra y no afecta la operación síncrona de negocio.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class RabbitInventoryEventPublisherImpl implements InventoryEventPublisher {

    private final ConfirmedRabbitPublisher publisher;
    private final RabbitMQProperties props;

    @Override
    public void publishStockModificado(StockModificadoEvent event) {
        if (!StockModificadoEvent.esValido(event)) {
            log.error("Evento AMQP de stock invalido despues del commit");
            return;
        }
        String eventId = UUID.randomUUID().toString();
        publisher.send(props.getExchange(), props.getRoutingKeys().getStockModificado(), event, eventId);

        Integer stock = event.getStockActual();
        if (stock <= props.getStockCriticoUmbral()) {
            publisher.send(props.getExchange(), props.getRoutingKeys().getStockCritico(), event, eventId);
        }
    }
}
