package com.retail.inventory.messaging.publisher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
@Slf4j
public class ConfirmedRabbitPublisher {
    private final RabbitTemplate rabbitTemplate;

    public void send(String exchange, String routingKey, Object event, String eventId) {
        var correlation = new CorrelationData(UUID.randomUUID().toString());
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, event, message -> {
                message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                message.getMessageProperties().setMessageId(eventId);
                return message;
            }, correlation);
        } catch (RuntimeException error) {
            log.error("Fallo AMQP sincrono exchange={} routingKey={} eventId={} error={}",
                exchange, routingKey, eventId, error.getClass().getSimpleName());
            return;
        }
        correlation.getFuture().orTimeout(10, TimeUnit.SECONDS).whenComplete((confirm, error) -> {
            var returned = correlation.getReturned();
            if (returned != null) {
                log.error("AMQP no enrutable exchange={} routingKey={} eventId={} replyCode={}",
                    exchange, routingKey, eventId, returned.getReplyCode());
            } else if (error != null) {
                log.error("Confirmacion AMQP indeterminada exchange={} routingKey={} eventId={} error={}",
                    exchange, routingKey, eventId, error.getClass().getSimpleName());
            } else if (!confirm.isAck()) {
                log.error("AMQP NACK exchange={} routingKey={} eventId={}", exchange, routingKey, eventId);
            } else {
                log.info("AMQP confirmado y enrutado exchange={} routingKey={} eventId={}", exchange, routingKey, eventId);
            }
        });
    }
}
