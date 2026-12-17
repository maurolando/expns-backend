package com.appgastos.backend.services;

import com.appgastos.backend.config.HogarActual;
import com.appgastos.backend.dto.ProgresoMeta;
import com.appgastos.backend.models.Ahorro;
import com.appgastos.backend.models.MetaAhorro;
import com.appgastos.backend.repositories.AhorroRepository;
import com.appgastos.backend.repositories.MetaAhorroRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.summingDouble;

@Service
@RequiredArgsConstructor
public class MetaAhorroService {

    private final MetaAhorroRepository metaRepository;
    private final AhorroRepository ahorroRepository;

    /** La que vence antes primero; las que no tienen fecha, al final. */
    public List<ProgresoMeta> getMetas() {
        Map<Long, Double> ahorrado = ahorroRepository.findByHogar(HogarActual.get()).stream()
                .filter(a -> a.getMeta() != null)
                .collect(groupingBy(a -> a.getMeta().getId(), summingDouble(Ahorro::getMonto)));

        return metaRepository.findByHogar(HogarActual.get()).stream()
                .sorted(Comparator.comparing(MetaAhorro::getFechaLimite, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(m -> new ProgresoMeta(m, ahorrado.getOrDefault(m.getId(), 0.0)))
                .toList();
    }

    /** Sin id crea la meta; con id reemplaza sus tres datos, y fechaLimite en null la quita. */
    public void guardar(Long id, String nombre, Double monto, LocalDate fechaLimite) {
        if (nombre == null || nombre.isBlank()) {
            throw new ValidacionException("La meta necesita un nombre.");
        }
        if (monto == null || !Double.isFinite(monto) || monto <= 0) {
            throw new ValidacionException("El monto de la meta tiene que ser mayor a cero.");
        }
        MetaAhorro meta = id != null ? buscar(id) : new MetaAhorro();
        meta.setNombre(nombre.trim());
        meta.setMonto(monto);
        meta.setFechaLimite(fechaLimite);
        meta.setHogar(HogarActual.get());
        metaRepository.save(meta);
    }

    /** Borra la meta pero no la plata: sus ahorros quedan sin meta asignada. */
    @Transactional
    public void borrar(Long id) {
        MetaAhorro meta = buscar(id);
        ahorroRepository.findByMeta(meta).forEach(a -> a.setMeta(null));
        metaRepository.delete(meta);
    }

    public MetaAhorro buscar(Long id) {
        return metaRepository.findByIdAndHogar(id, HogarActual.get())
                .orElseThrow(() -> new ValidacionException("La meta no existe o ya fue borrada."));
    }
}
