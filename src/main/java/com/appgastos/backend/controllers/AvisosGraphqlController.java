package com.appgastos.backend.controllers;

import com.appgastos.backend.dto.ConfigAvisos;
import com.appgastos.backend.services.AvisosService;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class AvisosGraphqlController {

    private final AvisosService service;

    @QueryMapping
    public ConfigAvisos getConfigAvisos() {
        return service.getConfig();
    }

    @MutationMapping
    public ConfigAvisos setConfigAvisos(@Argument boolean vencimientos, @Argument boolean reporte,
            @Argument boolean inactividad) {
        return service.setConfig(vencimientos, reporte, inactividad);
    }

    @MutationMapping
    public boolean suscribirPush(@Argument String endpoint, @Argument String p256dh, @Argument String auth) {
        service.suscribir(endpoint, p256dh, auth);
        return true;
    }
}
