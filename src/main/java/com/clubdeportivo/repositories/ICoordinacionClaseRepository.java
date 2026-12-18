package com.clubdeportivo.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.clubdeportivo.models.CoordinacionClase;

@Repository
public interface ICoordinacionClaseRepository extends JpaRepository<CoordinacionClase, Long>, JpaSpecificationExecutor<CoordinacionClase> {
    @Query("""
        SELECT c FROM CoordinacionClase c
        JOIN FETCH c.grupo g JOIN FETCH g.sucursal
        JOIN FETCH c.profesor
        LEFT JOIN FETCH c.encargado
        LEFT JOIN FETCH c.alumno a LEFT JOIN FETCH a.usuario
        WHERE c.id = :id
        """
    )
    Optional<CoordinacionClase> findConRelaciones(@Param("id") Long id);
}
