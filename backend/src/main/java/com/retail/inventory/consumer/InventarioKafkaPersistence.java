package com.retail.inventory.consumer;

import jakarta.persistence.PersistenceException;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.dao.DataAccessException;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;

import java.util.UUID;
import java.util.function.BooleanSupplier;

@Component
@Slf4j
class InventarioKafkaPersistence {
    private final RetryTemplate retry = RetryTemplate.builder()
        .maxAttempts(3)
        .fixedBackoff(1000)
        .retryOn(DataAccessException.class)
        .retryOn(PersistenceException.class)
        .retryOn(TransactionException.class)
        .build();

    boolean persist(ConsumerRecord<?, ?> record, UUID eventId, BooleanSupplier operation) {
        try {
            return retry.execute(context -> {
                if (context.getRetryCount() > 0) {
                    log.warn("Reintento Kafka topic={} partition={} offset={} eventId={} intento={}",
                        record.topic(), record.partition(), record.offset(), eventId, context.getRetryCount() + 1);
                }
                return operation.getAsBoolean();
            });
        } catch (RuntimeException error) {
            log.error("Listener Kafka se detendra sin confirmar topic={} partition={} offset={} eventId={} error={}",
                record.topic(), record.partition(), record.offset(), eventId, error.getClass().getSimpleName());
            throw error;
        }
    }
}
