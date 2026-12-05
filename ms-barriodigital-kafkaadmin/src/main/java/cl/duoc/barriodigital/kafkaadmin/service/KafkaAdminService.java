package cl.duoc.barriodigital.kafkaadmin.service;

import cl.duoc.barriodigital.kafkaadmin.config.KafkaAdminProperties;
import cl.duoc.barriodigital.kafkaadmin.config.KafkaAdminProperties.FunctionalTopic;
import cl.duoc.barriodigital.kafkaadmin.dto.CreateTopicRequest;
import cl.duoc.barriodigital.kafkaadmin.dto.UpdateTopicConfigRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.ConsumerGroupState;
import org.apache.kafka.common.KafkaFuture;
import org.apache.kafka.common.Node;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.TopicPartitionInfo;
import org.apache.kafka.common.config.ConfigResource;
import org.apache.kafka.common.errors.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Operaciones de administración del clúster Kafka (tópicos, configuraciones, consumer groups, offsets y lag). */
@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaAdminService {

    private static final Pattern NOMBRE = Pattern.compile("^[a-zA-Z0-9._-]{1,249}$");
    private static final Set<String> CLEANUP = Set.of("delete", "compact", "compact,delete", "delete,compact");
    private static final List<String> CLAVES = List.of(
            "retention.ms", "cleanup.policy", "min.insync.replicas", "retention.bytes", "segment.bytes", "max.message.bytes");

    private final AdminClient admin;
    private final KafkaAdminProperties props;

    // ======================= Clúster =======================

    public Map<String, Object> cluster() {
        DescribeClusterResult r = admin.describeCluster();
        Collection<Node> nodos = await(r.nodes());
        Node controlador = await(r.controller());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("clusterId", await(r.clusterId()));
        m.put("controllerBrokerId", controlador != null ? controlador.id() : null);
        m.put("brokerCount", nodos.size());
        m.put("brokers", nodos.stream().sorted(Comparator.comparingInt(Node::id)).map(n -> {
            Map<String, Object> b = new LinkedHashMap<>();
            b.put("id", n.id());
            b.put("host", n.host());
            b.put("port", n.port());
            return b;
        }).toList());
        return m;
    }

    // ======================= Tópicos =======================

    public List<Map<String, Object>> listTopics() {
        Set<String> nombres = await(admin.listTopics().names());
        if (nombres.isEmpty()) {
            return List.of();
        }
        Map<String, TopicDescription> desc = await(admin.describeTopics(nombres).allTopicNames());
        return desc.values().stream()
                .sorted(Comparator.comparing(TopicDescription::name))
                .map(this::resumen)
                .toList();
    }

    public Map<String, Object> describeTopic(String name) {
        checkNombre(name);
        TopicDescription td = await(admin.describeTopics(List.of(name)).allTopicNames()).get(name);
        Map<String, Object> m = resumen(td);
        boolean sinSync = false;
        List<Map<String, Object>> particiones = new ArrayList<>();
        for (TopicPartitionInfo p : td.partitions()) {
            Map<String, Object> f = new LinkedHashMap<>();
            f.put("partition", p.partition());
            f.put("leader", p.leader() != null ? p.leader().id() : null);
            f.put("replicas", p.replicas().stream().map(Node::id).toList());
            f.put("isr", p.isr().stream().map(Node::id).toList());
            particiones.add(f);
            if (p.isr().size() < p.replicas().size()) {
                sinSync = true;
            }
        }
        m.put("underReplicated", sinSync);
        m.put("partitionDetails", particiones);
        return m;
    }

    public Map<String, Object> createTopic(CreateTopicRequest r) {
        checkNombre(r.name());
        if (r.name().startsWith("__")) {
            throw error(HttpStatus.BAD_REQUEST, "Los nombres que empiezan con '__' estan reservados para Kafka");
        }
        if (r.partitions() > props.getMaxPartitions()) {
            throw error(HttpStatus.BAD_REQUEST, "partitions no puede superar " + props.getMaxPartitions());
        }
        int brokers = await(admin.describeCluster().nodes()).size();
        if (r.replicationFactor() > brokers) {
            throw error(HttpStatus.BAD_REQUEST, "replicationFactor (" + r.replicationFactor()
                    + ") no puede superar el numero de brokers activos (" + brokers + ")");
        }
        Map<String, String> cfg = new LinkedHashMap<>();
        if (r.retentionMs() != null) cfg.put("retention.ms", String.valueOf(r.retentionMs()));
        if (r.cleanupPolicy() != null) cfg.put("cleanup.policy", r.cleanupPolicy());
        cfg.put("min.insync.replicas", String.valueOf(Math.min(2, r.replicationFactor())));

        await(admin.createTopics(List.of(
                new NewTopic(r.name(), r.partitions(), r.replicationFactor().shortValue()).configs(cfg))).all());
        log.info("Topico creado name={} partitions={} rf={} configs={}", r.name(), r.partitions(), r.replicationFactor(), cfg);
        return describeTopic(r.name());
    }

    public Map<String, Object> getConfigs(String name) {
        checkNombre(name);
        ConfigResource res = new ConfigResource(ConfigResource.Type.TOPIC, name);
        Config cfg = await(admin.describeConfigs(List.of(res)).all()).get(res);

        Map<String, Object> principales = new LinkedHashMap<>();
        Map<String, Object> sobrescritas = new LinkedHashMap<>();
        for (ConfigEntry e : cfg.entries()) {
            if (CLAVES.contains(e.name())) {
                Map<String, Object> d = new LinkedHashMap<>();
                d.put("value", e.value());
                d.put("default", e.isDefault());
                d.put("source", e.source().name());
                principales.put(e.name(), d);
            }
            if (!e.isDefault() && !e.isSensitive()) {
                sobrescritas.put(e.name(), e.value());
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("topic", name);
        m.put("configs", principales);
        m.put("overrides", sobrescritas);
        return m;
    }

    public Map<String, Object> updateConfigs(String name, UpdateTopicConfigRequest r) {
        checkNombre(name);
        Map<String, String> cambios = new LinkedHashMap<>();
        if (r.retentionMs() != null) cambios.put("retention.ms", String.valueOf(r.retentionMs()));
        if (r.cleanupPolicy() != null) cambios.put("cleanup.policy", r.cleanupPolicy());
        if (r.minInsyncReplicas() != null) cambios.put("min.insync.replicas", String.valueOf(r.minInsyncReplicas()));
        if (cambios.isEmpty()) {
            throw error(HttpStatus.BAD_REQUEST, "Indique al menos una configuracion: retentionMs, cleanupPolicy o minInsyncReplicas");
        }
        if (esFuncional(name)) {
            log.warn("Se modifican configuraciones de un topico FUNCIONAL: {} -> {}", name, cambios);
        }
        alterar(name, cambios);
        log.info("Configuracion actualizada topic={} cambios={}", name, cambios);
        return getConfigs(name);   // se vuelve a leer para comprobar el resultado
    }

    public Map<String, Object> addPartitions(String name, int total) {
        checkNombre(name);
        if (total > props.getMaxPartitions()) {
            throw error(HttpStatus.BAD_REQUEST, "totalPartitions no puede superar " + props.getMaxPartitions());
        }
        int actuales = ((Number) describeTopic(name).get("partitions")).intValue();
        if (total <= actuales) {
            throw error(HttpStatus.BAD_REQUEST, "Kafka solo permite AUMENTAR particiones: el topico tiene " + actuales + " y se pidio " + total);
        }
        await(admin.createPartitions(Map.of(name, NewPartitions.increaseTo(total))).all());
        return describeTopic(name);
    }

    public Map<String, Object> topicOffsets(String name) {
        checkNombre(name);
        TopicDescription td = await(admin.describeTopics(List.of(name)).allTopicNames()).get(name);
        List<TopicPartition> tps = td.partitions().stream().map(p -> new TopicPartition(name, p.partition())).toList();
        Map<TopicPartition, Long> fin = offsets(tps, OffsetSpec.latest());
        Map<TopicPartition, Long> inicio = offsets(tps, OffsetSpec.earliest());
        long total = 0;
        List<Map<String, Object>> filas = new ArrayList<>();
        for (TopicPartition tp : tps) {
            long e = fin.getOrDefault(tp, 0L);
            long b = inicio.getOrDefault(tp, 0L);
            total += (e - b);
            Map<String, Object> f = new LinkedHashMap<>();
            f.put("partition", tp.partition());
            f.put("earliestOffset", b);
            f.put("latestOffset", e);
            f.put("messages", e - b);
            filas.add(f);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("topic", name);
        m.put("totalMessages", total);
        m.put("partitions", filas);
        return m;
    }

    public void deleteTopic(String name) {
        checkNombre(name);
        if (esFuncional(name) || name.startsWith("__")) {
            throw error(HttpStatus.FORBIDDEN, "El topico '" + name
                    + "' es funcional/interno y no se puede eliminar. Use un topico temporal de prueba.");
        }
        await(admin.deleteTopics(List.of(name)).all());
        log.info("Topico eliminado name={}", name);
    }

    /** Crea (si faltan) y alinea la configuración de los tópicos funcionales definidos en application.yml. */
    public List<Map<String, Object>> ensureFunctionalTopics() {
        List<Map<String, Object>> resultado = new ArrayList<>();
        Set<String> existentes = await(admin.listTopics().names());
        for (FunctionalTopic ft : props.getFunctionalTopics()) {
            Map<String, String> cfg = new LinkedHashMap<>();
            cfg.put("retention.ms", String.valueOf(ft.getRetentionMs()));
            cfg.put("cleanup.policy", ft.getCleanupPolicy());
            cfg.put("min.insync.replicas", String.valueOf(ft.getMinInsyncReplicas()));

            Map<String, Object> r = new LinkedHashMap<>();
            r.put("topic", ft.getName());
            if (existentes.contains(ft.getName())) {
                alterar(ft.getName(), cfg);
                r.put("accion", "YA_EXISTIA: configuracion alineada");
            } else {
                await(admin.createTopics(List.of(
                        new NewTopic(ft.getName(), ft.getPartitions(), ft.getReplicationFactor()).configs(cfg))).all());
                r.put("accion", "CREADO");
            }
            r.put("partitions", ft.getPartitions());
            r.put("replicationFactor", ft.getReplicationFactor());
            r.put("configs", cfg);
            resultado.add(r);
        }
        return resultado;
    }

    // ======================= Consumer groups =======================

    public List<Map<String, Object>> listGroups() {
        Collection<ConsumerGroupListing> grupos = await(admin.listConsumerGroups().all());
        return grupos.stream()
                .sorted(Comparator.comparing(ConsumerGroupListing::groupId))
                .map(g -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("groupId", g.groupId());
                    m.put("state", g.state().map(Enum::name).orElse("UNKNOWN"));
                    m.put("protected", props.getProtectedGroups().contains(g.groupId()));
                    return m;
                }).toList();
    }

    public Map<String, Object> describeGroup(String id) {
        ConsumerGroupDescription d = describe(id);
        List<Map<String, Object>> miembros = new ArrayList<>();
        for (MemberDescription mb : d.members()) {
            Map<String, Object> f = new LinkedHashMap<>();
            f.put("clientId", mb.clientId());
            f.put("consumerId", mb.consumerId());
            f.put("host", mb.host());
            f.put("assignedPartitions", mb.assignment().topicPartitions().stream()
                    .sorted(Comparator.comparing(TopicPartition::topic).thenComparingInt(TopicPartition::partition))
                    .map(tp -> tp.topic() + "-" + tp.partition()).toList());
            miembros.add(f);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("groupId", d.groupId());
        m.put("state", d.state().name());
        m.put("partitionAssignor", d.partitionAssignor());
        m.put("coordinatorBrokerId", d.coordinator() != null ? d.coordinator().id() : null);
        m.put("memberCount", miembros.size());
        m.put("members", miembros);
        return m;
    }

    /** Offsets confirmados, último offset disponible y LAG por partición, con el miembro que la atiende. */
    public Map<String, Object> groupLag(String id) {
        ConsumerGroupDescription d = describe(id);
        Map<TopicPartition, OffsetAndMetadata> confirmados =
                await(admin.listConsumerGroupOffsets(id).partitionsToOffsetAndMetadata());

        Map<TopicPartition, String> atendidoPor = new HashMap<>();
        for (MemberDescription mb : d.members()) {
            for (TopicPartition tp : mb.assignment().topicPartitions()) {
                atendidoPor.put(tp, mb.clientId());
            }
        }
        Set<TopicPartition> todas = new TreeSet<>(
                Comparator.comparing(TopicPartition::topic).thenComparingInt(TopicPartition::partition));
        todas.addAll(confirmados.keySet());
        todas.addAll(atendidoPor.keySet());

        Map<TopicPartition, Long> fin = offsets(todas, OffsetSpec.latest());
        Map<TopicPartition, Long> inicio = offsets(todas, OffsetSpec.earliest());

        long lagTotal = 0;
        List<Map<String, Object>> filas = new ArrayList<>();
        for (TopicPartition tp : todas) {
            OffsetAndMetadata oam = confirmados.get(tp);
            long end = fin.getOrDefault(tp, 0L);
            long actual = (oam != null) ? oam.offset() : inicio.getOrDefault(tp, 0L);
            long lag = Math.max(0, end - actual);
            lagTotal += lag;
            Map<String, Object> f = new LinkedHashMap<>();
            f.put("topic", tp.topic());
            f.put("partition", tp.partition());
            f.put("committedOffset", oam != null ? oam.offset() : null);
            f.put("logEndOffset", end);
            f.put("lag", lag);
            f.put("assignedTo", atendidoPor.get(tp));
            filas.add(f);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("groupId", id);
        m.put("state", d.state().name());
        m.put("members", d.members().size());
        m.put("totalLag", lagTotal);
        m.put("partitions", filas);
        return m;
    }

    public void deleteGroup(String id) {
        checkGroupId(id);
        if (props.getProtectedGroups().contains(id)) {
            throw error(HttpStatus.FORBIDDEN, "El consumer group '" + id + "' es funcional y no se puede eliminar");
        }
        await(admin.deleteConsumerGroups(List.of(id)).all());
        log.info("Consumer group eliminado id={}", id);
    }

    // ======================= Utilidades =======================

    private ConsumerGroupDescription describe(String id) {
        checkGroupId(id);
        ConsumerGroupDescription d = await(admin.describeConsumerGroups(List.of(id)).all()).get(id);
        if (d == null || (d.state() == ConsumerGroupState.DEAD && d.members().isEmpty())) {
            throw error(HttpStatus.NOT_FOUND, "El consumer group '" + id + "' no existe");
        }
        return d;
    }

    private Map<String, Object> resumen(TopicDescription td) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", td.name());
        m.put("partitions", td.partitions().size());
        m.put("replicationFactor", td.partitions().isEmpty() ? 0 : td.partitions().get(0).replicas().size());
        m.put("functional", esFuncional(td.name()));
        return m;
    }

    private boolean esFuncional(String name) {
        return props.getFunctionalTopics().stream().anyMatch(t -> t.getName().equals(name));
    }

    private void alterar(String topic, Map<String, String> cambios) {
        ConfigResource res = new ConfigResource(ConfigResource.Type.TOPIC, topic);
        Collection<AlterConfigOp> ops = new ArrayList<>();
        cambios.forEach((k, v) -> ops.add(new AlterConfigOp(new ConfigEntry(k, v), AlterConfigOp.OpType.SET)));
        Map<ConfigResource, Collection<AlterConfigOp>> peticion = new HashMap<>();
        peticion.put(res, ops);
        await(admin.incrementalAlterConfigs(peticion).all());
    }

    private Map<TopicPartition, Long> offsets(Collection<TopicPartition> tps, OffsetSpec spec) {
        if (tps.isEmpty()) {
            return Map.of();
        }
        Map<TopicPartition, OffsetSpec> peticion = new HashMap<>();
        tps.forEach(tp -> peticion.put(tp, spec));
        Map<TopicPartition, ListOffsetsResult.ListOffsetsResultInfo> res = await(admin.listOffsets(peticion).all());
        return res.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().offset()));
    }

    private void checkNombre(String name) {
        if (name == null || !NOMBRE.matcher(name).matches() || name.equals(".") || name.equals("..")) {
            throw error(HttpStatus.BAD_REQUEST, "Nombre de topico invalido: use letras, numeros, '.', '_' o '-' (max 249)");
        }
    }

    private void checkGroupId(String id) {
        if (id == null || id.isBlank() || id.length() > 255) {
            throw error(HttpStatus.BAD_REQUEST, "groupId invalido");
        }
    }

    private static ResponseStatusException error(HttpStatus status, String msg) {
        return new ResponseStatusException(status, msg);
    }

    private <T> T await(KafkaFuture<T> future) {
        try {
            return future.get(props.getTimeoutSeconds(), TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw traducir(e.getCause() != null ? e.getCause() : e);
        } catch (TimeoutException e) {
            throw error(HttpStatus.GATEWAY_TIMEOUT, "Kafka no respondio en " + props.getTimeoutSeconds() + "s (¿brokers caidos?)");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw error(HttpStatus.SERVICE_UNAVAILABLE, "Operacion interrumpida");
        }
    }

    private ResponseStatusException traducir(Throwable t) {
        if (t instanceof UnknownTopicOrPartitionException) return error(HttpStatus.NOT_FOUND, "El topico no existe");
        if (t instanceof TopicExistsException) return error(HttpStatus.CONFLICT, "El topico ya existe");
        if (t instanceof GroupIdNotFoundException) return error(HttpStatus.NOT_FOUND, "El consumer group no existe");
        if (t instanceof GroupNotEmptyException) return error(HttpStatus.CONFLICT, "El consumer group tiene miembros activos; no se puede eliminar");
        if (t instanceof InvalidReplicationFactorException || t instanceof InvalidPartitionsException
                || t instanceof InvalidConfigurationException || t instanceof InvalidTopicException
                || t instanceof InvalidRequestException) {
            return error(HttpStatus.BAD_REQUEST, t.getMessage());
        }
        log.error("Error de Kafka: {}", t.toString());
        return error(HttpStatus.BAD_GATEWAY, "Error de Kafka: " + t.getMessage());
    }
}
