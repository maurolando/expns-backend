package com.appgastos.backend.models;

import jakarta.persistence.*;
import lombok.Data;

/** Un navegador que acepto recibir avisos. Una persona puede tener varios (celular, notebook). */
@Data
@Entity
@Table(name = "suscripciones_push")
public class SuscripcionPush {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** URL del servicio push del navegador; identifica al dispositivo. */
    @Column(nullable = false, unique = true, length = 1000)
    private String endpoint;

    /** Claves del navegador (base64url) con las que se cifra cada aviso. */
    @Column(nullable = false)
    private String p256dh;

    @Column(nullable = false)
    private String auth;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "persona_id", nullable = false)
    @lombok.ToString.Exclude
    @lombok.EqualsAndHashCode.Exclude
    private Persona persona;
}
