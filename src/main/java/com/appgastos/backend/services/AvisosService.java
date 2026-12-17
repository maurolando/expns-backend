package com.appgastos.backend.services;

import com.appgastos.backend.config.HogarActual;
import com.appgastos.backend.dto.Aviso;
import com.appgastos.backend.dto.ConfigAvisos;
import com.appgastos.backend.dto.EnvioAviso;
import com.appgastos.backend.models.Gasto;
import com.appgastos.backend.models.Persona;
import com.appgastos.backend.models.SuscripcionPush;
import com.appgastos.backend.repositories.GastoRepository;
import com.appgastos.backend.repositories.PersonaRepository;
import com.appgastos.backend.repositories.SuscripcionPushRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.joining;

/** Avisos push (expns-frontend#102): vencimientos, reporte del mes e inactividad. */
@Service
@RequiredArgsConstructor
public class AvisosService {

    /** shortcut: un solo huso para todos, hacerlo por hogar si alguien la usa fuera de Paraguay. */
    public static final ZoneId ZONA = ZoneId.of("America/Asuncion");

    static final int DIAS_DE_ANTICIPACION = 3;
    static final int DIAS_DE_INACTIVIDAD = 3;

    private final SuscripcionPushRepository suscripcionRepository;
    private final PersonaRepository personaRepository;
    private final GastoRepository gastoRepository;
    private final PushService pushService;

    public ConfigAvisos getConfig() {
        return config(persona());
    }

    public ConfigAvisos setConfig(boolean vencimientos, boolean reporte, boolean inactividad) {
        Persona persona = persona();
        persona.setAvisarVencimientos(vencimientos);
        persona.setAvisarReporte(reporte);
        persona.setAvisarInactividad(inactividad);
        return config(personaRepository.save(persona));
    }

    /**
     * Registra este navegador para la persona logueada. Si ya estaba a nombre de otra
     * (comparten el dispositivo) pasa a esta: los avisos son de quien lo esta usando.
     */
    public void suscribir(String endpoint, String p256dh, String auth) {
        if (!PushService.endpointValido(endpoint)) {
            throw new ValidacionException("Este navegador no permite recibir notificaciones.");
        }
        var existente = suscripcionRepository.findByEndpoint(endpoint);
        SuscripcionPush s = existente.orElseGet(SuscripcionPush::new);
        s.setEndpoint(endpoint);
        s.setP256dh(p256dh);
        s.setAuth(auth);
        s.setPersona(persona());
        s = suscripcionRepository.save(s);

        // El primer aviso confirma que el envio anda; si no, es mejor saberlo ahora que esperar un vencimiento.
        if (existente.isEmpty()
                && !pushService.enviar(s, new Aviso("Notificaciones activadas", "Las de Expns van a llegar a este dispositivo.", "/notificaciones"))) {
            suscripcionRepository.deleteById(s.getId());
            throw new ValidacionException("No se pudo enviar la notificación de prueba a este dispositivo.");
        }
    }

    /**
     * Arma los avisos del dia y anota a cada persona como avisada, asi se puede llamar
     * varias veces por dia. Si despues falla el envio se pierde: peor seria repetirlo cada hora.
     */
    @Transactional
    public List<EnvioAviso> prepararDelDia(LocalDate hoy) {
        List<EnvioAviso> envios = new ArrayList<>();
        Map<Persona, List<SuscripcionPush>> porPersona = suscripcionRepository.findAll().stream()
                .collect(groupingBy(SuscripcionPush::getPersona));

        porPersona.forEach((persona, dispositivos) -> {
            if (hoy.equals(persona.getAvisadoEl())) return;
            persona.setAvisadoEl(hoy);
            for (Aviso aviso : avisosDe(persona, hoy)) {
                dispositivos.forEach(d -> envios.add(new EnvioAviso(d, aviso)));
            }
        });
        return envios;
    }

    private List<Aviso> avisosDe(Persona persona, LocalDate hoy) {
        List<Aviso> avisos = new ArrayList<>();
        List<Gasto> gastos = gastoRepository.findByHogar(persona.getHogar());

        if (activo(persona.getAvisarVencimientos())) {
            agregarVencimientos(avisos, gastos, hoy, "Vence hoy");
            agregarVencimientos(avisos, gastos, hoy.plusDays(DIAS_DE_ANTICIPACION), "Vence en " + DIAS_DE_ANTICIPACION + " días");
        }

        int diaInicio = PeriodoService.diaInicio(persona.getHogar());
        if (activo(persona.getAvisarReporte()) && hoy.getDayOfMonth() == diaInicio) {
            YearMonth terminado = PeriodoService.periodoDe(hoy, diaInicio).minusMonths(1);
            boolean huboGastos = gastos.stream().anyMatch(g -> g.getDate() != null
                    && PeriodoService.periodoDe(g.getDate(), diaInicio).equals(terminado));
            if (huboGastos) {
                String mes = terminado.getMonth().getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es"));
                avisos.add(new Aviso("Reporte de " + mes + " disponible",
                        "Elegí " + mes + " en Balance para descargarlo.", "/dashboard"));
            }
        }

        // Igual y no mayor: un solo aviso por ausencia, no uno por dia.
        if (activo(persona.getAvisarInactividad())
                && hoy.minusDays(DIAS_DE_INACTIVIDAD).equals(persona.getUltimoIngreso())) {
            avisos.add(new Aviso("¿Cargaste tus gastos?",
                    "Hace " + DIAS_DE_INACTIVIDAD + " días que no entrás a Expns.", "/gastos"));
        }
        return avisos;
    }

    private void agregarVencimientos(List<Aviso> avisos, List<Gasto> gastos, LocalDate dia, String titulo) {
        String nombres = gastos.stream()
                .filter(g -> Boolean.TRUE.equals(g.getRecurrent()) && !Boolean.TRUE.equals(g.getPagado())
                        && dia.equals(g.getFechaVencimiento()))
                .map(this::nombre)
                .collect(joining(", "));
        if (!nombres.isEmpty()) {
            avisos.add(new Aviso(titulo, nombres, "/pagos"));
        }
    }

    private String nombre(Gasto g) {
        if (g.getDescription() != null && !g.getDescription().isBlank()) return g.getDescription();
        return g.getCategoria() != null ? g.getCategoria().getNombre() : "Gasto fijo";
    }

    /** Null es que nunca lo toco: activado. Igual no llega nada hasta suscribir un dispositivo. */
    private static boolean activo(Boolean preferencia) {
        return !Boolean.FALSE.equals(preferencia);
    }

    /** Recien leida: la del token puede estar desactualizada. */
    private Persona persona() {
        return personaRepository.findById(HogarActual.persona().getId())
                .orElseThrow(() -> new ValidacionException("La persona no existe."));
    }

    private ConfigAvisos config(Persona p) {
        return new ConfigAvisos(pushService.clavePublica(), activo(p.getAvisarVencimientos()),
                activo(p.getAvisarReporte()), activo(p.getAvisarInactividad()));
    }
}
