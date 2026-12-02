
package com.retail.inventory.config;

import com.retail.inventory.consumer.InventarioMovimientoValidator.EventoInvalidoException;
import com.retail.inventory.dto.InventarioMovimientoEvent;
import com.retail.inventory.dto.InventarioAlertaEvent;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.config.TopicConfig;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.kafka.ConcurrentKafkaListenerContainerFactoryConfigurer;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonContainerStoppingErrorHandler;
import org.springframework.kafka.listener.CommonDelegatingErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.HashMap;
import java.util.Map;

@Configuration
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
@Slf4j
public class InventarioKafkaConfig {

    public static final String TOPIC = "inventario.movimientos";
    public static final String TOPIC_ALERTAS = "inventario.alertas";
    public static final String TOPIC_MOVIMIENTOS_DLQ = "inventario.movimientos.dlq";
    public static final String TOPIC_ALERTAS_DLQ = "inventario.alertas.dlq";

    private DefaultKafkaProducerFactory<Object, Object> dlqProducerFactory;

    @PreDestroy
    void closeDlqProducer() {
        if (dlqProducerFactory != null) {
            dlqProducerFactory.destroy();
        }
    }

    @Bean
    ConcurrentKafkaListenerContainerFactory<Object, Object> inventarioKafkaListenerContainerFactory(
        ConcurrentKafkaListenerContainerFactoryConfigurer configurer,
        ConsumerFactory<Object, Object> consumerFactory,
        DefaultErrorHandler inventarioKafkaErrorHandler,
        @Value("${app.kafka.group-id}") String historialGroup,
        @Value("${app.kafka.analitica-group-id}") String analiticaGroup,
        @Value("${app.kafka.listener-concurrency:1}") int concurrency
    ) {
        if (analiticaGroup.isBlank() || analiticaGroup.equals(historialGroup)) {
            throw new IllegalArgumentException("Kafka requiere un grupo de analitica distinto al de historial");
        }
        if (concurrency < 1 || concurrency > 12) {
            throw new IllegalArgumentException("Kafka requiere concurrencia de listeners entre 1 y 12");
        }
        var factory = new ConcurrentKafkaListenerContainerFactory<Object, Object>();
        configurer.configure(factory, consumerFactory);
        factory.setConcurrency(concurrency);
        var errorHandler = new CommonDelegatingErrorHandler(new CommonContainerStoppingErrorHandler());
        errorHandler.setErrorHandlers(Map.of(
            EventoInvalidoException.class, inventarioKafkaErrorHandler,
            DeserializationException.class, inventarioKafkaErrorHandler
        ));
        errorHandler.setCauseChainTraversing(true);
        factory.setCommonErrorHandler(errorHandler);
        return factory;
    }

    @Bean(destroyMethod = "close")
    Admin kafkaAdminClient(KafkaAdmin kafkaAdmin) {
        var properties = new HashMap<>(kafkaAdmin.getConfigurationProperties());
        properties.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, 3000);
        properties.put(AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, 4500);
        return Admin.create(properties);
    }

    @Bean
    NewTopic movimientosTopic(@Value("${app.kafka.replication-factor}") int replicas,
        @Value("${app.kafka.min-insync-replicas}") int minIsr) {
        return inventarioTopic(TOPIC, replicas, minIsr);
    }

    @Bean
    NewTopic alertasTopic(@Value("${app.kafka.replication-factor}") int replicas,
        @Value("${app.kafka.min-insync-replicas}") int minIsr) {
        return inventarioTopic(TOPIC_ALERTAS, replicas, minIsr);
    }

    @Bean
    NewTopic movimientosDlqTopic(@Value("${app.kafka.replication-factor}") int replicas,
        @Value("${app.kafka.min-insync-replicas}") int minIsr) {
        return inventarioTopic(TOPIC_MOVIMIENTOS_DLQ, replicas, minIsr);
    }

    @Bean
    NewTopic alertasDlqTopic(@Value("${app.kafka.replication-factor}") int replicas,
        @Value("${app.kafka.min-insync-replicas}") int minIsr) {
        return inventarioTopic(TOPIC_ALERTAS_DLQ, replicas, minIsr);
    }

    private NewTopic inventarioTopic(String name, int replicas, int minIsr) {
        if (minIsr < 1 || minIsr > replicas) {
            throw new IllegalArgumentException("Kafka requiere que min.insync.replicas este entre 1 y RF");
        }
        return TopicBuilder.name(name)
            .partitions(3)
            .replicas(replicas)
            .config(TopicConfig.RETENTION_MS_CONFIG, "604800000")
            .config(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_DELETE)
            .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, Integer.toString(minIsr))
            .build();
    }

    @Bean
    DefaultErrorHandler inventarioKafkaErrorHandler(
        KafkaProperties kafkaProperties,
        @Value("${app.kafka.dlq-enabled:true}") boolean dlqEnabled
    ) {
        DeadLetterPublishingRecoverer dlqRecoverer = null;
        if (dlqEnabled) {
            Map<String, Object> props = new HashMap<>(kafkaProperties.buildProducerProperties(null));
            props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
            var delegates = new java.util.LinkedHashMap<Class<?>, org.apache.kafka.common.serialization.Serializer<?>>();
            delegates.put(byte[].class, new ByteArraySerializer());
            delegates.put(String.class, new StringSerializer());
            delegates.put(Object.class, new JsonSerializer<>());
            var valueSerializer = new DelegatingByTypeSerializer(delegates, true);
            this.dlqProducerFactory = new DefaultKafkaProducerFactory<>(props, null, valueSerializer);
            var dlqTemplate = new KafkaTemplate<>(this.dlqProducerFactory);
            dlqRecoverer = new DeadLetterPublishingRecoverer(dlqTemplate, (record, ex) -> new TopicPartition(
                record.topic() + ".dlq",
                TOPIC.equals(record.topic()) || TOPIC_ALERTAS.equals(record.topic()) ? record.partition() : -1));
        }
        final DeadLetterPublishingRecoverer recoverer = dlqRecoverer;
        var handler = new DefaultErrorHandler(
            (record, error) -> {
                log.error(
                    "Evento Kafka invalido descartado: topic={} partition={} offset={} eventId={} error={}",
                    record.topic(),
                    record.partition(),
                    record.offset(),
                    record.value() instanceof InventarioMovimientoEvent movement ? movement.eventId()
                        : record.value() instanceof InventarioAlertaEvent alert ? alert.eventId() : null,
                    NestedExceptionUtils.getMostSpecificCause(error).getClass().getSimpleName()
                );
                if (recoverer != null) {
                    try {
                        recoverer.accept(record, error);
                        log.info("Evento Kafka derivado a DLQ: dlqTopic={}.dlq originalPartition={} originalOffset={}",
                            record.topic(), record.partition(), record.offset());
                    } catch (RuntimeException dlqError) {
                        log.error("Fallo publicando en DLQ Kafka dlqTopic={}.dlq error={}",
                            record.topic(), dlqError.getClass().getSimpleName());
                    }
                }
            },
            new FixedBackOff(0L, 0L)
        );

        return handler;
    }
}
