package com.appgastos.backend.services;

import com.appgastos.backend.SesionDePrueba;
import com.appgastos.backend.models.Ahorro;
import com.appgastos.backend.repositories.HogarRepository;
import com.appgastos.backend.repositories.PersonaRepository;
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

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AhorroServiceTest {

    @Autowired private AhorroService service;
    @Autowired private PersonaRepository personaRepository;
    @Autowired private HogarRepository hogarRepository;

    @Test
    @DisplayName("editar un ahorro viejo le asigna billetera sin tocar el resto")
    void asignarBilletera() {
        SesionDePrueba.iniciar(hogarRepository, personaRepository);
        Ahorro viejo = service.createAhorro(100_000.0, LocalDate.of(2026, 10, 3), null, "Vacaciones", null, null);

        Ahorro editado = service.updateAhorro(viejo.getId(), null, null, null, null, "Transferencia", ArgumentValue.omitted());

        assertThat(editado.getFormaPago()).isEqualTo("Transferencia");
        assertThat(editado.getMonto()).isEqualTo(100_000.0);
        assertThat(editado.getFecha()).isEqualTo(LocalDate.of(2026, 10, 3));
        assertThat(editado.getDescripcion()).isEqualTo("Vacaciones");
    }

    @Test
    @DisplayName("editar un ahorro que no existe avisa con un mensaje mostrable")
    void edicionDeInexistente() {
        SesionDePrueba.iniciar(hogarRepository, personaRepository);
        assertThatThrownBy(() -> service.updateAhorro(999_999L, 1.0, null, null, null, null, ArgumentValue.omitted()))
                .hasMessageContaining("no existe");
    }
}
