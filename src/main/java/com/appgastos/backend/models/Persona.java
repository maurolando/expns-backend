package com.appgastos.backend.models;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "personas")
public class Persona {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;
    private String clave;

    @Column(name = "creado_en")
    private LocalDateTime creadoEn;

    private Boolean activo;

    // Avisos push (expns-frontend#102). Null en las preferencias es activado.
    @Column(name = "avisar_vencimientos")
    private Boolean avisarVencimientos;

    @Column(name = "avisar_reporte")
    private Boolean avisarReporte;

    @Column(name = "avisar_inactividad")
    private Boolean avisarInactividad;

    /** Ultimo dia que uso la app; lo anota JwtAuthFilter. */
    @Column(name = "ultimo_ingreso")
    private LocalDate ultimoIngreso;

    /** Ultimo dia que se le armaron los avisos, para no repetirlos. */
    @Column(name = "avisado_el")
    private LocalDate avisadoEl;

    @PrePersist
    public void prePersist() {
        if (this.creadoEn == null) {
            this.creadoEn = LocalDateTime.now();
        }
        if (this.activo == null) {
            this.activo = true;
        }
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hogar_id")
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private Hogar hogar;

    // Regla global: nombres de personas, categorías y descripciones de gastos en MAYÚSCULAS.
    public void setNombre(String nombre) {
        this.nombre = nombre == null ? null : nombre.toUpperCase(java.util.Locale.ROOT);
    }
}
