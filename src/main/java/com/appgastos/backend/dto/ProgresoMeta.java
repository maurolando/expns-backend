package com.appgastos.backend.dto;

import com.appgastos.backend.models.MetaAhorro;

import java.time.LocalDate;

/** Una meta de ahorro con lo que se le asignó en todos los meses, no solo en el actual. */
public record ProgresoMeta(Long id, String nombre, double monto, LocalDate fechaLimite, double ahorrado) {

    public ProgresoMeta(MetaAhorro meta, double ahorrado) {
        this(meta.getId(), meta.getNombre(), meta.getMonto(), meta.getFechaLimite(), ahorrado);
    }
}
