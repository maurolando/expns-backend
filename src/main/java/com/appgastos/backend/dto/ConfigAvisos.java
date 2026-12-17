package com.appgastos.backend.dto;

/** Avisos de la persona logueada. clavePublica en null: el servidor no tiene claves VAPID y no puede enviar. */
public record ConfigAvisos(String clavePublica, boolean vencimientos, boolean reporte, boolean inactividad) {
}
