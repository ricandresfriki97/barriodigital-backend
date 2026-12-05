package cl.duoc.barriodigital.kafkaadmin.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Parámetros de administración: brokers, límites y definición de los tópicos funcionales (retención, cleanup, particiones, réplicas). */
@Data
@Component
@ConfigurationProperties(prefix = "app.kafka")
public class KafkaAdminProperties {

    private String bootstrapServers;
    private int timeoutSeconds = 15;
    private int maxPartitions = 50;
    private List<String> protectedGroups = new ArrayList<>();
    private List<FunctionalTopic> functionalTopics = new ArrayList<>();

    @Data
    public static class FunctionalTopic {
        private String name;
        private int partitions = 3;
        private short replicationFactor = 3;
        private long retentionMs = 604800000L;
        private String cleanupPolicy = "delete";
        private int minInsyncReplicas = 2;
    }
}
