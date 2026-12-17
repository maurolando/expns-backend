package com.appgastos.backend.services;

import com.appgastos.backend.SesionDePrueba;
import com.appgastos.backend.config.HogarActual;
import com.appgastos.backend.dto.EnvioAviso;
import com.appgastos.backend.models.Gasto;
import com.appgastos.backend.models.Persona;
import com.appgastos.backend.models.SuscripcionPush;
import com.appgastos.backend.repositories.GastoRepository;
import com.appgastos.backend.repositories.HogarRepository;
import com.appgastos.backend.repositories.PersonaRepository;
import com.appgastos.backend.repositories.SuscripcionPushRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AvisosServiceTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 17);

    @Autowired private AvisosService service;
    @Autowired private SuscripcionPushRepository suscripciones;
    @Autowired private GastoRepository gastos;
    @Autowired private HogarRepository hogares;
    @Autowired private PersonaRepository personas;

    private Persona persona;

    @BeforeEach
    void preparar() {
        SesionDePrueba.iniciar(hogares, personas);
        persona = HogarActual.persona();
        suscribir("a");
    }

    private void suscribir(String id) {
        SuscripcionPush s = new SuscripcionPush();
        s.setEndpoint("https://fcm.googleapis.com/" + id);
        s.setP256dh("x");
        s.setAuth("x");
        s.setPersona(persona);
        suscripciones.save(s);
    }

    private void gasto(String descripcion, LocalDate fecha, LocalDate vence, boolean pagado) {
        Gasto g = new Gasto();
        g.setDescription(descripcion);
        g.setDate(fecha);
        g.setFechaVencimiento(vence);
        g.setRecurrent(true);
        g.setPagado(pagado);
        g.setHogar(persona.getHogar());
        gastos.save(g);
    }

    private List<String> titulos(LocalDate hoy) {
        return service.prepararDelDia(hoy).stream().map(EnvioAviso::aviso)
                .map(a -> a.titulo() + ": " + a.cuerpo()).toList();
    }

    @Test
    @DisplayName("avisa los fijos sin pagar que vencen hoy o en 3 dias, juntos, y no los otros")
    void vencimientos() {
        gasto("Luz", HOY, HOY, false);
        gasto("Agua", HOY, HOY, false);
        gasto("Alquiler", HOY, HOY.plusDays(3), false);
        gasto("Pagado", HOY, HOY, true);
        gasto("Lejano", HOY, HOY.plusDays(5), false);

        assertThat(titulos(HOY)).containsExactly("Vence hoy: LUZ, AGUA", "Vence en 3 días: ALQUILER");
    }

    @Test
    @DisplayName("la segunda pasada del dia no repite; llega a todos los dispositivos")
    void unaVezPorDia() {
        suscribir("b");
        gasto("Luz", HOY, HOY, false);

        assertThat(titulos(HOY)).hasSize(2);
        assertThat(titulos(HOY)).isEmpty();
    }

    @Test
    @DisplayName("el reporte se avisa el dia que arranca el mes del hogar, si hubo gastos")
    void reporte() {
        persona.getHogar().setDiaInicioMes(4);
        gasto("Super", LocalDate.of(2026, 12, 3), null, true); // con inicio 4 todavia es noviembre

        assertThat(titulos(LocalDate.of(2026, 12, 1))).isEmpty();
        assertThat(titulos(LocalDate.of(2026, 12, 4))).singleElement().asString().startsWith("Reporte de noviembre");
        assertThat(titulos(LocalDate.of(2027, 2, 4))).isEmpty();
    }

    @Test
    @DisplayName("inactividad: un solo aviso, al tercer dia")
    void inactividad() {
        persona.setUltimoIngreso(HOY);

        assertThat(titulos(HOY.plusDays(2))).isEmpty();
        assertThat(titulos(HOY.plusDays(3))).singleElement().asString().contains("3 días");
        assertThat(titulos(HOY.plusDays(4))).isEmpty();
    }

    @Test
    @DisplayName("respeta lo que la persona desactivo")
    void preferencias() {
        assertThat(service.getConfig().vencimientos()).isTrue();
        service.setConfig(false, true, false);
        gasto("Luz", HOY, HOY, false);
        persona.setUltimoIngreso(HOY.minusDays(3));

        assertThat(titulos(HOY)).isEmpty();
    }

    @Test
    @DisplayName("rechaza un endpoint que no es de un servicio push")
    void endpointAjeno() {
        assertThatThrownBy(() -> service.suscribir("https://interno.local/x", "x", "x"))
                .isInstanceOf(ValidacionException.class);
    }
}
