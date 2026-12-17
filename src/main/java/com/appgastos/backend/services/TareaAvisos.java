package com.appgastos.backend.services;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
@RequiredArgsConstructor
public class TareaAvisos {

    private final AvisosService avisosService;
    private final PushService pushService;

    /** Cada hora de 9 a 20 y no una vez por dia: si Render estaba dormido o desplegando, sale en la siguiente. */
    @Scheduled(cron = "0 0 9-20 * * *", zone = "America/Asuncion")
    public void enviarDelDia() {
        if (pushService.clavePublica() == null) return;
        avisosService.prepararDelDia(LocalDate.now(AvisosService.ZONA))
                .forEach(e -> pushService.enviar(e.destino(), e.aviso()));
    }
}
