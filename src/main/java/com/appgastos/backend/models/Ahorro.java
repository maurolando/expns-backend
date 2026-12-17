package com.appgastos.backend.models;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;

@Data
@Entity
@Table(name = "ahorros")
public class Ahorro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Double monto;

    @Column(nullable = false)
    private LocalDate fecha;

    private String descripcion;

    // #82: de qué billetera sale lo que se aparta.
    private String formaPago;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "persona_id", nullable = true)
    private Persona persona;

    /** Meta a la que aporta (expns-frontend#103); null es un ahorro suelto. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "meta_id")
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private MetaAhorro meta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hogar_id")
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private Hogar hogar;
}
