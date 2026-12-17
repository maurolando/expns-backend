package com.appgastos.backend.repositories;

import com.appgastos.backend.models.Hogar;
import com.appgastos.backend.models.Ahorro;
import com.appgastos.backend.models.MetaAhorro;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AhorroRepository extends JpaRepository<Ahorro, Long> {

    /** Trae las relaciones en la misma consulta: cada una aparte cuesta un viaje de ~150 ms a Supabase. */
    @EntityGraph(attributePaths = {"persona", "meta"})
    List<Ahorro> findByHogar(Hogar hogar);
    Optional<Ahorro> findByIdAndHogar(Long id, Hogar hogar);
    List<Ahorro> findByMeta(MetaAhorro meta);
    void deleteByHogar(Hogar hogar);
}
