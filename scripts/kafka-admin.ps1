param(
    [Parameter(Mandatory = $true, Position = 0)]
    [ValidateSet(
        'cluster-info',
        'topics-list',
        'topic-describe',
        'topic-create',
        'topic-alter-config',
        'topic-alter-partitions',
        'topic-delete',
        'groups-list',
        'group-describe',
        'topic-offsets'
    )]
    [string]$Action,

    [string]$Topic,
    [string]$Group,
    [int]$Partitions = 3,
    [int]$ReplicationFactor = 3,
    [long]$RetentionMs = 604800000,
    [ValidateSet('delete', 'compact', 'delete,compact', 'compact,delete')]
    [string]$CleanupPolicy = 'delete',
    [string]$Confirm,
    [string]$Container = 'inventario-kafka-kafka1-1',
    [string]$BootstrapServer = 'kafka1:29092'
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

function Assert-DemoTopic {
    param([string]$Name)
    if ([string]::IsNullOrWhiteSpace($Name) -or $Name -notmatch '^demo\.[a-zA-Z0-9][a-zA-Z0-9._-]{0,243}$') {
        throw "Operacion restringida a topicos con prefijo 'demo.' para proteger los topicos de negocio."
    }
}

function Invoke-KafkaCli {
    param([string[]]$CliArgs)
    & docker exec $Container @CliArgs
    if ($LASTEXITCODE -ne 0) {
        throw "Comando Kafka fallo con codigo $LASTEXITCODE"
    }
}

switch ($Action) {
    'cluster-info' {
        Invoke-KafkaCli @('kafka-cluster', 'cluster-id', '--bootstrap-server', $BootstrapServer)
    }
    'topics-list' {
        Invoke-KafkaCli @('kafka-topics', '--bootstrap-server', $BootstrapServer, '--list')
    }
    'topic-describe' {
        $target = if ($Topic) { $Topic } else { 'inventario\.(movimientos|alertas)(\.dlq)?' }
        Invoke-KafkaCli @('kafka-topics', '--bootstrap-server', $BootstrapServer, '--describe', '--topic', $target)
    }
    'topic-create' {
        Assert-DemoTopic $Topic
        Invoke-KafkaCli @(
            'kafka-topics', '--bootstrap-server', $BootstrapServer,
            '--create', '--topic', $Topic,
            '--partitions', $Partitions.ToString(),
            '--replication-factor', $ReplicationFactor.ToString(),
            '--config', "retention.ms=$RetentionMs",
            '--config', "cleanup.policy=$CleanupPolicy"
        )
    }
    'topic-alter-config' {
        Assert-DemoTopic $Topic
        Invoke-KafkaCli @(
            'kafka-configs', '--bootstrap-server', $BootstrapServer,
            '--alter', '--entity-type', 'topics', '--entity-name', $Topic,
            '--add-config', "retention.ms=$RetentionMs,cleanup.policy=$CleanupPolicy"
        )
    }
    'topic-alter-partitions' {
        Assert-DemoTopic $Topic
        Invoke-KafkaCli @(
            'kafka-topics', '--bootstrap-server', $BootstrapServer,
            '--alter', '--topic', $Topic,
            '--partitions', $Partitions.ToString()
        )
    }
    'topic-delete' {
        Assert-DemoTopic $Topic
        if ($Confirm -ne $Topic) {
            throw "Debe confirmar la eliminacion pasando -Confirm '$Topic'."
        }
        Invoke-KafkaCli @('kafka-topics', '--bootstrap-server', $BootstrapServer, '--delete', '--topic', $Topic)
    }
    'groups-list' {
        Invoke-KafkaCli @('kafka-consumer-groups', '--bootstrap-server', $BootstrapServer, '--list')
    }
    'group-describe' {
        if ([string]::IsNullOrWhiteSpace($Group)) {
            Invoke-KafkaCli @('kafka-consumer-groups', '--bootstrap-server', $BootstrapServer, '--describe', '--all-groups')
        } else {
            Invoke-KafkaCli @('kafka-consumer-groups', '--bootstrap-server', $BootstrapServer, '--describe', '--group', $Group, '--members', '--verbose')
        }
    }
    'topic-offsets' {
        if ([string]::IsNullOrWhiteSpace($Topic)) {
            throw "Debe especificar -Topic para consultar offsets."
        }
        Write-Host "--- Earliest (--time -2) ---"
        Invoke-KafkaCli @('kafka-get-offsets', '--bootstrap-server', $BootstrapServer, '--topic', $Topic, '--time', '-2')
        Write-Host "--- Latest (--time -1) ---"
        Invoke-KafkaCli @('kafka-get-offsets', '--bootstrap-server', $BootstrapServer, '--topic', $Topic, '--time', '-1')
    }
}
