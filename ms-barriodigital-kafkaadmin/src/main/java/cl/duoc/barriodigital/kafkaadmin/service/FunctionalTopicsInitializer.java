package cl.duoc.barriodigital.kafkaadmin.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Al iniciar, asegura que existan los 2 tópicos del caso (3 particiones, RF 3) con su retención y cleanup.policy. */
@Slf4j
@Component
@RequiredArgsConstructor
public class FunctionalTopicsInitializer implements ApplicationRunner {

    private final KafkaAdminService service;

    @Override
    public void run(ApplicationArguments args) {
        Thread t = new Thread(() -> {
            for (int intento = 1; intento <= 10; intento++) {
                try {
                    log.info("Topicos funcionales asegurados: {}", service.ensureFunctionalTopics());
                    return;
                } catch (Exception e) {
                    log.warn("Kafka aun no responde (intento {}/10): {}", intento, e.getMessage());
                    try {
                        Thread.sleep(6000);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
            log.error("No se pudieron asegurar los topicos funcionales; use POST /api/kafka/topics/functional/ensure");
        }, "functional-topics-init");
        t.setDaemon(true);
        t.start();
    }
}
