package cl.duoc.barriodigital.catalog.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "TIPOS_TRAMITE")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TipoTramite {

    @Id
    // initialValue=100 evita chocar con los IDs 1,2,3 precargados en data.sql
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "tipo_tramite_seq")
    @SequenceGenerator(name = "tipo_tramite_seq", sequenceName = "TIPO_TRAMITE_SEQ", allocationSize = 1, initialValue = 100)
    private Long id;

    @Column(name = "NOMBRE", nullable = false)
    private String nombre;

    @Column(name = "DESCRIPCION")
    private String descripcion;

    @Column(name = "CUPO_DIARIO", nullable = false)
    private Integer cupoDiario;

    @Column(name = "CUPO_DISPONIBLE", nullable = false)
    private Integer cupoDisponible;
}
