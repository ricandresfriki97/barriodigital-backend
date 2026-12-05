package cl.duoc.barriodigital.consumer.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Bitácora de auditoría (quién hizo qué sobre qué entidad). */
@Entity
@Table(name = "AUDITORIA_TRAMITES")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditoriaRegistro {

    @Id
    @Column(name = "EVENT_ID", length = 100)
    private String eventId;

    @Column(name = "OCCURRED_AT", length = 40)
    private String occurredAt;

    @Column(name = "ACTOR", length = 200)
    private String actor;

    @Column(name = "ACTOR_ROLES", length = 200)
    private String actorRoles;

    @Column(name = "ACCION", length = 60)
    private String action;

    @Column(name = "ENTIDAD", length = 60)
    private String entity;

    @Column(name = "ENTIDAD_ID", length = 100)
    private String entityId;

    @Column(name = "CORRELATION_ID", length = 100)
    private String correlationId;

    @Column(name = "DETALLE", length = 3000)
    private String detalle;

    @Column(name = "KAFKA_TOPIC", length = 100)
    private String topic;

    @Column(name = "KAFKA_PARTITION")
    private Integer kafkaPartition;

    @Column(name = "KAFKA_OFFSET")
    private Long kafkaOffset;

    @Column(name = "RECIBIDO_EN")
    private LocalDateTime recibidoEn;
}
