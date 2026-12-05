package cl.duoc.barriodigital.consumer.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Eventos de negocio ya procesados (base de la reportería). eventId es PK: reprocesar un duplicado no cambia nada. */
@Entity
@Table(name = "EVENTOS_NEGOCIO")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class EventoNegocio {

    @Id
    @Column(name = "EVENT_ID", length = 100)
    private String eventId;

    @Column(name = "EVENT_TYPE", nullable = false, length = 60)
    private String eventType;

    @Column(name = "OCCURRED_AT", length = 40)
    private String occurredAt;

    @Column(name = "TRAMITE_ID")
    private Long tramiteId;

    @Column(name = "TIPO_TRAMITE_ID")
    private Long tipoTramiteId;

    @Column(name = "ESTADO", length = 30)
    private String estado;

    @Column(name = "ESTADO_ANTERIOR", length = 30)
    private String estadoAnterior;

    @Column(name = "VECINO_SUB", length = 200)
    private String vecinoSub;

    // Trazabilidad Kafka: de qué tópico / partición / offset salió este registro
    @Column(name = "KAFKA_TOPIC", length = 100)
    private String topic;

    @Column(name = "KAFKA_PARTITION")
    private Integer kafkaPartition;

    @Column(name = "KAFKA_OFFSET")
    private Long kafkaOffset;

    @Column(name = "RECIBIDO_EN")
    private LocalDateTime recibidoEn;
}
