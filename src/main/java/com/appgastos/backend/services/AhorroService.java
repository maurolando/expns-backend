package com.appgastos.backend.services;

import com.appgastos.backend.config.HogarActual;
import com.appgastos.backend.models.Ahorro;
import com.appgastos.backend.models.Persona;
import com.appgastos.backend.repositories.AhorroRepository;
import com.appgastos.backend.repositories.PersonaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.ArgumentValue;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AhorroService {
    private final PeriodoService periodoService;

    private final AhorroRepository ahorroRepository;
    private final PersonaRepository personaRepository;
    private final MetaAhorroService metaService;

    public List<Ahorro> getAllAhorros(Integer mes, Integer anio) {
        List<Ahorro> all = ahorroRepository.findByHogar(HogarActual.get());
        if (mes == null && anio == null) return all;
        
        var filtro = periodoService.filtro(mes, anio);

        return all.stream()
                .filter(a -> filtro.test(a.getFecha()))
                .toList();
    }

    public Ahorro createAhorro(Double monto, LocalDate fecha, Long personaId, String descripcion, String formaPago, Long metaId) {
        Persona persona = personaId != null ? personaRepository.findByIdAndHogar(personaId, HogarActual.get()).orElse(null) : null;

        Ahorro ahorro = new Ahorro();
        ahorro.setMonto(monto);
        ahorro.setFecha(fecha != null ? fecha : LocalDate.now());
        ahorro.setPersona(persona);
        ahorro.setDescripcion(descripcion);
        ahorro.setFormaPago(formaPago);
        ahorro.setMeta(metaId != null ? metaService.buscar(metaId) : null);
        ahorro.setHogar(HogarActual.get());

        return ahorroRepository.save(ahorro);
    }

    /** Edicion parcial, como en ingresos: lo que viene en null se deja como estaba. La meta se puede quitar: null explicito la borra. */
    public Ahorro updateAhorro(Long id, Double monto, LocalDate fecha, Long personaId,
            String descripcion, String formaPago, ArgumentValue<Long> metaId) {
        Ahorro ahorro = ahorroRepository.findByIdAndHogar(id, HogarActual.get())
                .orElseThrow(() -> new ValidacionException("El ahorro no existe o ya fue borrado."));

        if (monto != null) ahorro.setMonto(monto);
        if (fecha != null) ahorro.setFecha(fecha);
        if (personaId != null) personaRepository.findByIdAndHogar(personaId, HogarActual.get()).ifPresent(ahorro::setPersona);
        if (descripcion != null) ahorro.setDescripcion(descripcion);
        if (formaPago != null) ahorro.setFormaPago(formaPago);
        if (!metaId.isOmitted()) ahorro.setMeta(metaId.value() != null ? metaService.buscar(metaId.value()) : null);

        return ahorroRepository.save(ahorro);
    }

    public void deleteAhorro(Long id) {
        ahorroRepository.findByIdAndHogar(id, HogarActual.get()).ifPresent(ahorroRepository::delete);
    }

    public Double getTotalAhorros(Integer mes, Integer anio) {
        return getAllAhorros(mes, anio).stream()
                .mapToDouble(a -> a.getMonto() != null ? a.getMonto() : 0.0)
                .sum();
    }

    public void deleteAll() {
        ahorroRepository.deleteByHogar(HogarActual.get());
    }
}
