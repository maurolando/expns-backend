package com.appgastos.backend.services;

import com.appgastos.backend.SesionDePrueba;
import com.appgastos.backend.models.Ahorro;
import com.appgastos.backend.repositories.HogarRepository;
import com.appgastos.backend.repositories.PersonaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.data.ArgumentValue;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** expns-frontend#103: metas que se juntan a lo largo de varios meses. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MetaAhorroServiceTest {

    @Autowired private MetaAhorroService metas;
    @Autowired private AhorroService ahorros;
    @Autowired private HogarRepository hogarRepository;
    @Autowired private PersonaRepository personaRepository;

    private Long auto;

    @BeforeEach
    void preparar() {
        SesionDePrueba.iniciar(hogarRepository, personaRepository);
        metas.guardar(null, "Auto", 50_000_000.0, null);
        auto = metas.getMetas().get(0).id();
    }

    private Ahorro ahorrar(double monto, int mes, Long metaId) {
        return ahorros.createAhorro(monto, LocalDate.of(2026, mes, 5), null, null, "Efectivo", metaId);
    }

    @Test
    @DisplayName("suma lo asignado en todos los meses e ignora los ahorros sueltos")
    void acumulaEntreMeses() {
        ahorrar(100_000, 9, auto);
        ahorrar(200_000, 10, auto);
        ahorrar(999_000, 10, null);

        assertThat(metas.getMetas()).singleElement()
                .satisfies(m -> assertThat(m.ahorrado()).isEqualTo(300_000.0));
    }

    @Test
    @DisplayName("primero la que vence antes; sin fecha, al final")
    void orden() {
        metas.guardar(null, "Casa", 1.0, LocalDate.of(2030, 1, 1));
        metas.guardar(null, "Viaje", 1.0, LocalDate.of(2027, 1, 1));

        assertThat(metas.getMetas()).extracting("nombre").containsExactly("VIAJE", "CASA", "AUTO");
    }

    @Test
    @DisplayName("editar un ahorro sin mandar la meta la conserva; en null la quita")
    void quitarMeta() {
        Ahorro a = ahorrar(100_000, 10, auto);

        ahorros.updateAhorro(a.getId(), 150_000.0, null, null, null, null, ArgumentValue.omitted());
        assertThat(a.getMeta().getId()).isEqualTo(auto);

        ahorros.updateAhorro(a.getId(), null, null, null, null, null, ArgumentValue.ofNullable(null));
        assertThat(a.getMeta()).isNull();
    }

    @Test
    @DisplayName("borrar la meta no borra la plata ahorrada")
    void borrarConservaAhorros() {
        ahorrar(100_000, 10, auto);

        metas.borrar(auto);

        assertThat(metas.getMetas()).isEmpty();
        assertThat(ahorros.getAllAhorros(null, null)).singleElement()
                .satisfies(a -> assertThat(a.getMeta()).isNull());
    }

    @Test
    @DisplayName("otro hogar no ve, no edita, no borra ni usa la meta")
    void aisladaPorHogar() {
        SesionDePrueba.iniciar(hogarRepository, personaRepository);

        assertThat(metas.getMetas()).isEmpty();
        assertThatThrownBy(() -> metas.guardar(auto, "Robada", 1.0, null)).isInstanceOf(ValidacionException.class);
        assertThatThrownBy(() -> metas.borrar(auto)).isInstanceOf(ValidacionException.class);
        assertThatThrownBy(() -> ahorrar(1, 10, auto)).isInstanceOf(ValidacionException.class);
    }

    @Test
    @DisplayName("rechaza meta sin nombre o con monto no positivo")
    void validaciones() {
        assertThatThrownBy(() -> metas.guardar(null, " ", 1.0, null)).isInstanceOf(ValidacionException.class);
        assertThatThrownBy(() -> metas.guardar(null, "X", 0.0, null)).isInstanceOf(ValidacionException.class);
    }
}
