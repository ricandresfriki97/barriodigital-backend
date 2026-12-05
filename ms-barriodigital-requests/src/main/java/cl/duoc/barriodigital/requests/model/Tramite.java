package cl.duoc.barriodigital.requests.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "TRAMITES")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Tramite {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "tramite_seq")
    @SequenceGenerator(name = "tramite_seq", sequenceName = "TRAMITE_SEQ", allocationSize = 1)
    private Long id;

    @Column(name = "TIPO_TRAMITE_ID", nullable = false)
    private Long tipoTramiteId;

    @Column(name = "VECINO_SUB", nullable = false)
    private String vecinoSub;

    @Column(name = "VECINO_EMAIL")
    private String vecinoEmail;

    @Column(name = "VECINO_TELEFONO")
    private String vecinoTelefono;

    @Column(name = "DESCRIPCION", length = 1000)
    private String descripcion;

    @Column(name = "DIRECCION")
    private String direccion;

    @Enumerated(EnumType.STRING)
    @Column(name = "ESTADO", nullable = false)
    private EstadoTramite estado;

    @Column(name = "FECHA_CREACION", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "FECHA_ACTUALIZACION", nullable = false)
    private LocalDateTime fechaActualizacion;

    @PrePersist
    public void prePersist() {
        this.fechaCreacion = LocalDateTime.now();
        this.fechaActualizacion = LocalDateTime.now();
        if (this.estado == null) {
            this.estado = EstadoTramite.INGRESADO;
        }
    }

    @PreUpdate
    public void preUpdate() {
        this.fechaActualizacion = LocalDateTime.now();
    }
}
