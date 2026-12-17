package com.appgastos.backend.controllers;

import com.appgastos.backend.dto.ProgresoMeta;
import com.appgastos.backend.services.MetaAhorroService;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class MetaAhorroGraphqlController {

    private final MetaAhorroService service;

    @QueryMapping
    public List<ProgresoMeta> getMetasAhorro() {
        return service.getMetas();
    }

    @MutationMapping
    public boolean guardarMetaAhorro(@Argument Long id, @Argument String nombre, @Argument Double monto,
            @Argument String fechaLimite) {
        service.guardar(id, nombre, monto, fechaLimite != null ? LocalDate.parse(fechaLimite) : null);
        return true;
    }

    @MutationMapping
    public boolean deleteMetaAhorro(@Argument Long id) {
        service.borrar(id);
        return true;
    }
}
