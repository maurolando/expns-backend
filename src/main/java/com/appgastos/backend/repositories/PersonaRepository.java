package com.appgastos.backend.repositories;

import com.appgastos.backend.models.Hogar;
import com.appgastos.backend.models.Persona;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface PersonaRepository extends JpaRepository<Persona, Long> {

    /** La persona del token con su hogar, en una sola consulta: se usa en cada pedido. */
    @EntityGraph(attributePaths = "hogar")
    Optional<Persona> findConHogarById(Long id);

    List<Persona> findByHogar(Hogar hogar);
    Optional<Persona> findByIdAndHogar(Long id, Hogar hogar);
    Optional<Persona> findFirstByNombreIgnoreCaseAndHogarIsNotNull(String nombre);
    boolean existsByNombreIgnoreCaseAndHogarIsNotNull(String nombre);

    /** Solo esa columna: guardar la persona entera desde el filtro podria pisar un cambio simultaneo. */
    @Transactional
    @Modifying
    @Query("update Persona p set p.ultimoIngreso = :dia where p.id = :id")
    void anotarIngreso(Long id, LocalDate dia);
}
