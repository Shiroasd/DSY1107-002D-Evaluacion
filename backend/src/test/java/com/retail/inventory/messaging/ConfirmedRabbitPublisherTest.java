package com.retail.inventory.messaging;

import com.retail.inventory.consumer.NotificacionesConsumer;
import com.retail.inventory.consumer.MessageAckHandler;
import com.retail.inventory.config.RabbitMQProperties;
import com.retail.inventory.dto.StockModificadoEvent;
import com.retail.inventory.messaging.publisher.ConfirmedRabbitPublisher;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(OutputCaptureExtension.class)
class ConfirmedRabbitPublisherTest {
    @Test
    void reportsConfirmNackAndReturnSeparately(CapturedOutput output) {
        var template = mock(RabbitTemplate.class);
        var publisher = new ConfirmedRabbitPublisher(template);
        var event = new Object();
        doAnswer(call -> {
            MessagePostProcessor processor = call.getArgument(3);
            CorrelationData correlation = call.getArgument(4);
            var message = processor.postProcessMessage(new Message(new byte[0]));
            assertThat(message.getMessageProperties().getDeliveryMode()).isEqualTo(MessageDeliveryMode.PERSISTENT);
            assertThat(message.getMessageProperties().getMessageId()).isEqualTo("event-1");
            String key = call.getArgument(1);
            if (key.equals("missing")) {
                correlation.setReturned(new ReturnedMessage(message, 312, "NO_ROUTE", "demo.exchange", key));
            }
            correlation.getFuture().complete(new CorrelationData.Confirm(!key.equals("nack"), null));
            return null;
        }).when(template).convertAndSend(eq("demo.exchange"), anyString(), same(event),
            any(MessagePostProcessor.class), any(CorrelationData.class));
        publisher.send("demo.exchange", "ok", event, "event-1");
        publisher.send("demo.exchange", "missing", event, "event-1");
        publisher.send("demo.exchange", "nack", event, "event-1");
        assertThat(output).contains("AMQP confirmado y enrutado exchange=demo.exchange routingKey=ok",
            "AMQP no enrutable exchange=demo.exchange routingKey=missing",
            "AMQP NACK exchange=demo.exchange routingKey=nack")
            .doesNotContain("AMQP confirmado y enrutado exchange=demo.exchange routingKey=missing");
    }

    @Test
    void rejectsInvalidStockMessageWithoutRequeue() throws Exception {
        var channel = mock(Channel.class);
        var consumer = new NotificacionesConsumer(new MessageAckHandler(), new RabbitMQProperties());
        consumer.procesarNotificacionStock(StockModificadoEvent.builder().stockActual(-1).build(),
            channel, 7L, false);
        verify(channel).basicNack(7L, false, false);
        verifyNoMoreInteractions(channel);
    }
}
