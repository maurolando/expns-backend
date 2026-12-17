package com.appgastos.backend.models;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDate;

/** Objetivo de ahorro que se junta a lo largo de varios meses (expns-frontend#103). */
@Data
@Entity
@Table(name = "metas_ahorro")
public class MetaAhorro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private Double monto;

    /** Null: sin apuro. Corto o largo plazo sale de esta fecha. */
    @Column(name = "fecha_limite")
    private LocalDate fechaLimite;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hogar_id")
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private Hogar hogar;

    // Regla global: los nombres van en MAYÚSCULAS.
    public void setNombre(String nombre) {
        this.nombre = nombre == null ? null : nombre.toUpperCase(java.util.Locale.ROOT);
    }
}
