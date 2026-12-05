package cl.duoc.barriodigital.kafkaadmin.config;

import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaAdminClientConfig {

    // Cliente administrativo de Kafka (AdminClient). Se conecta de forma perezosa: si Kafka está caído la app igual arranca.
    @Bean(destroyMethod = "close")
    public AdminClient adminClient(KafkaAdminProperties props) {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, props.getBootstrapServers());
        cfg.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, 10_000);
        cfg.put(AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, props.getTimeoutSeconds() * 1000);
        return AdminClient.create(cfg);
    }
}
