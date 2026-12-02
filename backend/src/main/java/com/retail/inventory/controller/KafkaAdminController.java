package com.retail.inventory.controller;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.retail.inventory.exception.BadRequestException;
import com.retail.inventory.service.KafkaConsumerGroupService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AlterConfigOp;
import org.apache.kafka.clients.admin.ConfigEntry;
import org.apache.kafka.clients.admin.NewPartitions;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.KafkaException;
import org.apache.kafka.common.KafkaFuture;
import org.apache.kafka.common.Node;
import org.apache.kafka.common.config.ConfigResource;
import org.apache.kafka.common.config.TopicConfig;
import org.apache.kafka.common.errors.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@RestController
@RequestMapping("/api/v1/admin/kafka")
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class KafkaAdminController {
    private static final String MANAGED_NAME = "demo[.][a-zA-Z0-9][a-zA-Z0-9._-]{0,243}";
    private final Admin admin;
    private final KafkaConsumerGroupService groups;
    private final KafkaListenerEndpointRegistry listeners;

    @Value("${app.kafka.allow-topic-deletion:false}")
    private boolean allowTopicDeletion;

    @GetMapping("/topics")
    public List<String> listar() throws ExecutionException, InterruptedException, TimeoutException {
        return esperar(admin.listTopics().names()).stream().sorted().toList();
    }

    @GetMapping("/topics/{name}")
    public TopicDetails consultar(@PathVariable String name)
        throws ExecutionException, InterruptedException, TimeoutException {
        if (!name.matches("[a-zA-Z0-9._-]{1,249}") || name.equals(".") || name.equals("..")) {
            throw new BadRequestException("Nombre de topico invalido");
        }
        var resource = new ConfigResource(ConfigResource.Type.TOPIC, name);
        var topicFuture = admin.describeTopics(List.of(name)).topicNameValues().get(name);
        var configFuture = admin.describeConfigs(List.of(resource)).values().get(resource);
        var topic = esperar(topicFuture);
        var config = esperar(configFuture);
        var minIsr = setting(config.get(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG));
        int minimum = Integer.parseInt(minIsr.value());
        var partitions = topic.partitions().stream().map(partition -> new PartitionDetails(
            partition.partition(), partition.leader() == null || partition.leader().isEmpty()
                ? null : partition.leader().id(),
            partition.replicas().stream().map(Node::id).toList(),
            partition.isr().stream().map(Node::id).toList(),
            partition.replicas().size(), partition.isr().size() < partition.replicas().size(),
            partition.isr().size() < minimum
        )).toList();
        var factors = partitions.stream().map(PartitionDetails::replicationFactor).distinct().toList();
        var retention = setting(config.get(TopicConfig.RETENTION_MS_CONFIG));
        var bytes = setting(config.get(TopicConfig.RETENTION_BYTES_CONFIG));
        var cleanup = setting(config.get(TopicConfig.CLEANUP_POLICY_CONFIG));
        return new TopicDetails(name, partitions, retention.value(), cleanup.value(), partitions.size(),
            factors.size() == 1 ? factors.get(0) : null, factors.size() > 1, bytes.value(), minimum,
            partitions.stream().filter(p -> p.leader() == null).map(PartitionDetails::partition).toList(),
            partitions.stream().filter(PartitionDetails::underReplicated).map(PartitionDetails::partition).toList(),
            partitions.stream().filter(PartitionDetails::belowMinIsr).map(PartitionDetails::partition).toList(),
            Map.of("retention.ms", retention, "retention.bytes", bytes, "cleanup.policy", cleanup,
                "min.insync.replicas", minIsr));
    }

    @GetMapping("/consumer-groups")
    public List<KafkaConsumerGroupService.GroupSummary> listarGrupos()
        throws ExecutionException, InterruptedException, TimeoutException {
        return groups.list();
    }

    @GetMapping("/consumer-groups/{groupId}")
    public KafkaConsumerGroupService.GroupDetails consultarGrupo(@PathVariable String groupId)
        throws ExecutionException, InterruptedException, TimeoutException {
        if (groupId.isBlank() || groupId.length() > 1024 || groupId.chars().anyMatch(Character::isISOControl)) {
            throw new BadRequestException("Identificador de grupo invalido");
        }
        return groups.describe(groupId);
    }

    @GetMapping("/listeners")
    public List<ListenerStatus> listarListeners() {
        return listeners.getListenerContainers().stream()
            .map(this::toListenerStatus)
            .sorted(java.util.Comparator.comparing(ListenerStatus::listenerId))
            .toList();
    }

    @PostMapping("/listeners/{listenerId}/resume")
    public ListenerStatus reanudarListener(@PathVariable String listenerId) {
        if (!listenerId.matches("[a-zA-Z0-9._-]{1,120}")) {
            throw new BadRequestException("Identificador de listener invalido");
        }
        MessageListenerContainer container = listeners.getListenerContainer(listenerId);
        if (container == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Listener no encontrado");
        }
        if (container.isPauseRequested()) {
            container.resume();
        }
        if (!container.isRunning()) {
            container.start();
        }
        log.info("Listener Kafka reanudado listenerId={} running={}", listenerId, container.isRunning());
        return toListenerStatus(container);
    }

    private ListenerStatus toListenerStatus(MessageListenerContainer container) {
        var assigned = container.getAssignedPartitions() == null ? List.<String>of()
            : container.getAssignedPartitions().stream()
                .map(tp -> tp.topic() + "-" + tp.partition())
                .sorted()
                .toList();
        return new ListenerStatus(
            container.getListenerId(),
            container.getGroupId(),
            container.isRunning(),
            container.isPauseRequested(),
            assigned
        );
    }

    @PostMapping("/topics")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> crear(@Valid @RequestBody CreateTopic request)
        throws ExecutionException, InterruptedException, TimeoutException {
        if (request.replicationFactor() > esperar(admin.describeCluster().nodes()).size()) {
            throw new BadRequestException("El factor de replicacion supera los brokers disponibles");
        }
        var topic = new NewTopic(request.name(), request.partitions(), request.replicationFactor())
            .configs(Map.of(TopicConfig.RETENTION_MS_CONFIG, request.retentionMs().toString(),
                TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_DELETE));
        esperar(admin.createTopics(List.of(topic)).all());
        return Map.of("name", request.name());
    }

    @PatchMapping("/topics/{name}/config")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void actualizarConfiguracion(@PathVariable String name, @Valid @RequestBody UpdateTopicConfig request)
        throws ExecutionException, InterruptedException, TimeoutException {
        protegerTopico(name);
        var operations = new ArrayList<AlterConfigOp>();
        agregarConfiguracion(operations, TopicConfig.RETENTION_MS_CONFIG, request.retentionMs());
        agregarConfiguracion(operations, TopicConfig.RETENTION_BYTES_CONFIG, request.retentionBytes());
        agregarConfiguracion(operations, TopicConfig.CLEANUP_POLICY_CONFIG, request.cleanupPolicy());
        if (operations.isEmpty()) {
            throw new BadRequestException("Indique al menos una configuracion permitida");
        }
        var resource = new ConfigResource(ConfigResource.Type.TOPIC, name);
        esperar(admin.incrementalAlterConfigs(Map.of(resource, operations)).all());
    }

    @PatchMapping("/topics/{name}/partitions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void aumentarParticiones(@PathVariable String name, @Valid @RequestBody IncreasePartitions request)
        throws ExecutionException, InterruptedException, TimeoutException {
        protegerTopico(name);
        var topic = esperar(admin.describeTopics(List.of(name)).topicNameValues().get(name));
        if (request.partitions() <= topic.partitions().size()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El total debe superar las particiones actuales");
        }
        esperar(admin.createPartitions(Map.of(name, NewPartitions.increaseTo(request.partitions()))).all());
    }

    @DeleteMapping("/topics/{name}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable String name, @RequestParam(required = false) String confirm)
        throws ExecutionException, InterruptedException, TimeoutException {
        if (!allowTopicDeletion) {
            throw new AccessDeniedException("El topico esta protegido");
        }
        protegerTopico(name);
        if (!name.equals(confirm)) {
            throw new BadRequestException("Confirme el nombre del topico en el parametro confirm");
        }
        esperar(admin.deleteTopics(List.of(name)).all());
    }

    private void protegerTopico(String name) {
        if (!name.matches(MANAGED_NAME)) {
            throw new AccessDeniedException("El topico esta protegido");
        }
    }

    private void agregarConfiguracion(List<AlterConfigOp> operations, String key, Object value) {
        if (value != null) {
            operations.add(new AlterConfigOp(new ConfigEntry(key, value.toString()), AlterConfigOp.OpType.SET));
        }
    }

    private TopicSetting setting(ConfigEntry entry) {
        return new TopicSetting(entry.value(), entry.source().name(),
            entry.source() == ConfigEntry.ConfigSource.DYNAMIC_TOPIC_CONFIG);
    }

    private <T> T esperar(KafkaFuture<T> future) throws ExecutionException, InterruptedException, TimeoutException {
        try {
            return future.get(5, TimeUnit.SECONDS);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw error;
        }
    }

    @ExceptionHandler({ExecutionException.class, InterruptedException.class, TimeoutException.class, KafkaException.class})
    public ProblemDetail kafkaError(Exception error, HttpServletRequest request) {
        Throwable cause = error instanceof ExecutionException ? error.getCause() : error;
        HttpStatus status = HttpStatus.SERVICE_UNAVAILABLE;
        if (cause instanceof UnknownTopicOrPartitionException || cause instanceof GroupIdNotFoundException) {
            status = HttpStatus.NOT_FOUND;
        } else if (cause instanceof TopicExistsException || cause instanceof TopicDeletionDisabledException
            || cause instanceof InvalidPartitionsException) {
            status = HttpStatus.CONFLICT;
        } else if (cause instanceof InvalidTopicException || cause instanceof InvalidReplicationFactorException
            || cause instanceof InvalidConfigurationException || cause instanceof InvalidRequestException) {
            status = HttpStatus.BAD_REQUEST;
        } else if (cause instanceof TimeoutException || cause instanceof org.apache.kafka.common.errors.TimeoutException) {
            status = HttpStatus.GATEWAY_TIMEOUT;
        }
        log.warn("Operacion administrativa Kafka fallida metodo={} status={} error={}", request.getMethod(), status.value(),
            cause.getClass().getSimpleName());
        return ProblemDetail.forStatusAndDetail(status, switch (status) {
            case NOT_FOUND -> cause instanceof GroupIdNotFoundException ? "Grupo no encontrado" : "Topico no encontrado";
            case CONFLICT -> "La operacion contradice el estado o la configuracion del topico";
            case BAD_REQUEST -> "Kafka rechazo los parametros de la operacion";
            case GATEWAY_TIMEOUT -> "Kafka no respondio dentro del plazo administrativo";
            default -> "Kafka no pudo confirmar la operacion";
        });
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail conflicto(ResponseStatusException error) {
        return ProblemDetail.forStatusAndDetail(error.getStatusCode(), error.getReason());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ProblemDetail cuerpoInvalido() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Cuerpo JSON invalido");
    }

    public record CreateTopic(
        @NotNull @Pattern(regexp = MANAGED_NAME) String name,
        @NotNull @Min(1) @Max(12) Integer partitions,
        @NotNull @Min(1) Short replicationFactor,
        @NotNull @Positive Long retentionMs
    ) {
    }

    public record UpdateTopicConfig(@Min(-1) Long retentionMs, @Min(-1) Long retentionBytes,
        @Pattern(regexp = "delete|compact|delete,compact|compact,delete") String cleanupPolicy) {
        @JsonAnySetter
        public void rejectUnknown(String name, Object value) {
            throw new IllegalArgumentException("Configuracion no permitida");
        }
    }

    public record IncreasePartitions(@NotNull @Min(1) @Max(12) Integer partitions) {
    }

    public record TopicDetails(String name, List<PartitionDetails> partitions, String retentionMs,
                               String cleanupPolicy, int partitionCount, Integer replicationFactor,
                               boolean mixedReplicationFactors, String retentionBytes, int minInSyncReplicas,
                               List<Integer> partitionsWithoutLeader, List<Integer> underReplicatedPartitions,
                               List<Integer> partitionsBelowMinIsr, Map<String, TopicSetting> configurations) {
    }

    public record PartitionDetails(int partition, Integer leader, List<Integer> replicas, List<Integer> isr,
                                   int replicationFactor, boolean underReplicated, boolean belowMinIsr) {
    }

    public record TopicSetting(String value, String source, boolean explicit) {
    }

    public record ListenerStatus(String listenerId, String groupId, boolean running,
                                 boolean pauseRequested, List<String> assignedPartitions) {
    }
}
