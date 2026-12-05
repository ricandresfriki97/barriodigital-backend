package cl.duoc.barriodigital.consumer.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Mensajes que no se pudieron procesar tras los reintentos (inválidos o con fallo persistente). No se pierden: quedan aquí. */
@Entity
@Table(name = "EVENTOS_FALLIDOS")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class EventoFallido {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "evento_fallido_seq")
    @SequenceGenerator(name = "evento_fallido_seq", sequenceName = "EVENTO_FALLIDO_SEQ", allocationSize = 1)
    private Long id;

    @Column(name = "KAFKA_TOPIC", length = 100)
    private String topic;

    @Column(name = "KAFKA_PARTITION")
    private Integer kafkaPartition;

    @Column(name = "KAFKA_OFFSET")
    private Long kafkaOffset;

    @Column(name = "RECORD_KEY", length = 200)
    private String recordKey;

    @Column(name = "PAYLOAD", length = 3900)
    private String payload;

    @Column(name = "ERROR_MSG", length = 1000)
    private String error;

    @Column(name = "FECHA")
    private LocalDateTime fecha;
}
