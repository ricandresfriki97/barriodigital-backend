package cl.duoc.barriodigital.consumer.config;

import cl.duoc.barriodigital.consumer.dto.AuditEventDto;
import cl.duoc.barriodigital.consumer.dto.TramiteEventDto;
import cl.duoc.barriodigital.consumer.support.EventValidationException;
import cl.duoc.barriodigital.consumer.support.FailedEventRecoverer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import java.util.HashMap;
import java.util.Map;

/**
 * Configuración del cliente Kafka (consumidor): brokers, deserializers tipados, consumer groups,
 * commit de offsets y estrategia de errores. Toda la mensajería vive aquí; la lógica de negocio
 * está en los services (separación de responsabilidades).
 */
@Configuration
public class KafkaConsumerConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${app.kafka.group-eventos}")
    private String groupEventos;

    @Value("${app.kafka.group-auditoria}")
    private String groupAuditoria;

    @Value("${app.kafka.concurrency:3}")
    private int concurrency;

    @Value("${app.kafka.retry.max-attempts:3}")
    private int maxRetries;

    @Value("${app.kafka.retry.initial-interval-ms:1000}")
    private long initialIntervalMs;

    /** Reintentos con backoff exponencial (1s, 2s, 4s). Un mensaje inválido NO se reintenta. Al final: FailedEventRecoverer. */
    @Bean
    public DefaultErrorHandler kafkaErrorHandler(FailedEventRecoverer recoverer) {
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(maxRetries);
        backOff.setInitialInterval(initialIntervalMs);
        backOff.setMultiplier(2.0);
        backOff.setMaxInterval(10_000L);

        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, backOff);
        handler.addNotRetryableExceptions(EventValidationException.class);
        handler.setCommitRecovered(true);   // tras descartar el mensaje, el offset avanza y la partición sigue fluyendo
        return handler;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, TramiteEventDto> eventosListenerFactory(DefaultErrorHandler errorHandler) {
        return containerFactory(TramiteEventDto.class, groupEventos, errorHandler);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, AuditEventDto> auditoriaListenerFactory(DefaultErrorHandler errorHandler) {
        return containerFactory(AuditEventDto.class, groupAuditoria, errorHandler);
    }

    private <T> ConcurrentKafkaListenerContainerFactory<String, T> containerFactory(
            Class<T> tipo, String groupId, DefaultErrorHandler errorHandler) {
        ConcurrentKafkaListenerContainerFactory<String, T> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory(tipo, groupId));
        factory.setConcurrency(concurrency);                                   // hilos = particiones
        factory.setCommonErrorHandler(errorHandler);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);  // commit tras cada registro
        return factory;
    }

    private <T> ConsumerFactory<String, T> consumerFactory(Class<T> tipo, String groupId) {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");        // grupo nuevo: lee desde el inicio
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);            // el commit lo hace el contenedor
        props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, 50);
        // ErrorHandlingDeserializer: un JSON corrupto no rompe el consumidor, se convierte en error manejable
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);
        props.put(ErrorHandlingDeserializer.KEY_DESERIALIZER_CLASS, StringDeserializer.class);
        props.put(ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS, JsonDeserializer.class);
        props.put(JsonDeserializer.VALUE_DEFAULT_TYPE, tipo.getName());        // DTO tipado de este tópico
        props.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        props.put(JsonDeserializer.TRUSTED_PACKAGES, "cl.duoc.barriodigital.consumer.dto");
        return new DefaultKafkaConsumerFactory<>(props);
    }
}
