package com.retail.inventory;

import com.retail.inventory.consumer.InventarioMovimientoValidator;
import com.retail.inventory.dto.InventarioMovimientoEvent;
import com.retail.inventory.service.impl.InventarioMovimientoProducer;
import jakarta.validation.Validation;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static com.retail.inventory.config.InventarioKafkaConfig.TOPIC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(OutputCaptureExtension.class)
class InventarioMovimientoProducerTest {
    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, InventarioMovimientoEvent> kafka = mock(KafkaTemplate.class);
    private static final jakarta.validation.ValidatorFactory validatorFactory = Validation.buildDefaultValidatorFactory();
    private final InventarioMovimientoProducer producer = new InventarioMovimientoProducer(
        kafka, new InventarioMovimientoValidator(validatorFactory.getValidator()));

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void invalidArithmeticMovementDoesNotCallKafka(CapturedOutput output) {
        var invalid = new InventarioMovimientoEvent(UUID.randomUUID(), 1L, "SKU-01", "Producto",
            10, 15, 1, InventarioMovimientoEvent.Tipo.ENTRADA, Instant.now(), "admin");
        producer.publicar(invalid);
        verifyNoInteractions(kafka);
        assertThat(output).contains("etapa=sincrono error=EventoInvalidoException");
    }

    @Test
    void logsSuccessWithPartitionAndOffset(CapturedOutput output) {
        var movement = validMovement();
        var metadata = new RecordMetadata(new TopicPartition(TOPIC, 2), 0L, 7, 0L, 0, 0);
        var sendResult = new SendResult<>(new ProducerRecord<>(TOPIC, "1", movement), metadata);
        when(kafka.send(TOPIC, "1", movement)).thenReturn(CompletableFuture.completedFuture(sendResult));

        producer.publicar(movement);

        verify(kafka).send(TOPIC, "1", movement);
        verifyNoMoreInteractions(kafka);
        assertThat(output).contains("Movimiento publicado topic=" + TOPIC,
            "eventId=" + movement.eventId(), "partition=2 offset=7");
    }

    @Test
    void logsSynchronousAndAsynchronousFailures(CapturedOutput output) {
        var movement = validMovement();
        var failure = new org.apache.kafka.common.errors.TimeoutException("prueba");
        when(kafka.send(eq(TOPIC), eq("1"), any()))
            .thenThrow(failure)
            .thenReturn(CompletableFuture.failedFuture(failure));

        producer.publicar(movement);
        producer.publicar(movement);

        verify(kafka, times(2)).send(eq(TOPIC), eq("1"), any());
        assertThat(output).contains("eventId=" + movement.eventId(),
            "etapa=sincrono error=TimeoutException", "etapa=asincrono error=TimeoutException");
    }

    private InventarioMovimientoEvent validMovement() {
        return new InventarioMovimientoEvent(UUID.randomUUID(), 1L, "SKU-01", "Producto",
            5, 12, 7, InventarioMovimientoEvent.Tipo.ENTRADA, Instant.now(), "usuario");
    }
}
