package com.retail.inventory.service;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.ListOffsetsResult.ListOffsetsResultInfo;
import org.apache.kafka.clients.admin.OffsetSpec;
import org.apache.kafka.common.ConsumerGroupState;
import org.apache.kafka.common.KafkaFuture;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.GroupIdNotFoundException;
import org.apache.kafka.common.errors.UnknownTopicOrPartitionException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class KafkaConsumerGroupService {
    private static final Comparator<TopicPartition> PARTITION_ORDER =
        Comparator.comparing(TopicPartition::topic).thenComparingInt(TopicPartition::partition);

    private final Admin admin;

    public List<GroupSummary> list() throws ExecutionException, InterruptedException, TimeoutException {
        return await(admin.listConsumerGroups().all()).stream()
            .map(group -> new GroupSummary(group.groupId(), group.state().orElse(ConsumerGroupState.UNKNOWN).name()))
            .sorted(Comparator.comparing(GroupSummary::groupId)).toList();
    }

    public GroupDetails describe(String groupId) throws ExecutionException, InterruptedException, TimeoutException {
        var description = await(admin.describeConsumerGroups(List.of(groupId)).describedGroups().get(groupId));
        if (description.state() == ConsumerGroupState.DEAD) {
            throw new GroupIdNotFoundException("Grupo no encontrado");
        }
        var committed = await(admin.listConsumerGroupOffsets(groupId).partitionsToOffsetAndMetadata());
        var members = description.members().stream()
            .map(member -> new GroupMember(member.consumerId(), member.clientId(),
                member.assignment().topicPartitions().stream().sorted(PARTITION_ORDER)
                    .map(p -> new AssignedPartition(p.topic(), p.partition())).toList()))
            .sorted(Comparator.comparing(GroupMember::consumerId)).toList();

        Set<TopicPartition> partitions = new TreeSet<>(PARTITION_ORDER);
        partitions.addAll(committed.keySet());
        description.members().forEach(member -> partitions.addAll(member.assignment().topicPartitions()));
        var offsets = new ArrayList<PartitionOffsets>();
        if (!partitions.isEmpty()) {
            var earliest = admin.listOffsets(partitions.stream()
                .collect(Collectors.toMap(partition -> partition, partition -> OffsetSpec.earliest())));
            var latest = admin.listOffsets(partitions.stream()
                .collect(Collectors.toMap(partition -> partition, partition -> OffsetSpec.latest())));
            for (var partition : partitions) {
                var offset = committed.get(partition);
                offsets.add(evaluate(partition, offset == null ? null : offset.offset(),
                    readOffset(earliest.partitionResult(partition)), readOffset(latest.partitionResult(partition))));
            }
        }
        long known = offsets.stream().filter(offset -> offset.lag() != null).count();
        var knownLag = offsets.stream().filter(offset -> offset.lag() != null)
            .map(offset -> BigInteger.valueOf(offset.lag()))
            .reduce(BigInteger.ZERO, BigInteger::add);
        boolean complete = known > 0 && known == offsets.size();
        return new GroupDetails(groupId, description.state().name(), members, offsets,
            complete ? knownLag : null, known == 0 ? null : knownLag,
            complete ? "COMPLETE" : known == 0 ? "INDETERMINATE" : "PARTIAL");
    }

    static PartitionOffsets evaluate(TopicPartition partition, Long committed, Long start, Long end) {
        boolean available = start != null && end != null && start <= end;
        String status;
        Long lag = null;
        if (committed == null) {
            status = "NO_COMMITTED_OFFSET";
        } else if (!available) {
            status = "LOG_RANGE_UNAVAILABLE";
        } else if (committed < start) {
            status = "BEFORE_LOG_START";
        } else if (committed > end) {
            status = "AFTER_LOG_END";
        } else {
            status = "CALCULABLE";
            lag = end - committed;
        }
        return new PartitionOffsets(partition.topic(), partition.partition(), committed, start, end,
            available ? start.equals(end) : null, lag, status);
    }

    private Long readOffset(KafkaFuture<ListOffsetsResultInfo> future)
        throws ExecutionException, InterruptedException, TimeoutException {
        try {
            long offset = await(future).offset();
            return offset >= 0 ? offset : null;
        } catch (ExecutionException error) {
            if (error.getCause() instanceof UnknownTopicOrPartitionException) {
                return null;
            }
            throw error;
        }
    }

    private <T> T await(KafkaFuture<T> future) throws ExecutionException, InterruptedException, TimeoutException {
        try {
            return future.get(5, TimeUnit.SECONDS);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw error;
        }
    }

    public record GroupSummary(String groupId, String state) {
    }

    public record GroupMember(String consumerId, String clientId, List<AssignedPartition> assignments) {
    }

    public record AssignedPartition(String topic, int partition) {
    }

    public record PartitionOffsets(String topic, int partition, Long committedOffset, Long logStartOffset,
        Long logEndOffset, Boolean emptyLog, Long lag, String status) {
    }

    public record GroupDetails(String groupId, String state, List<GroupMember> members, List<PartitionOffsets> offsets,
        BigInteger totalLag, BigInteger knownLag, String lagStatus) {
    }
}
