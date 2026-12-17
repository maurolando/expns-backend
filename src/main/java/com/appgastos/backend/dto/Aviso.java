package com.appgastos.backend.dto;

/** Lo que se ve en la notificacion; url es la pantalla que abre al tocarla. */
public record Aviso(String titulo, String cuerpo, String url) {
}
