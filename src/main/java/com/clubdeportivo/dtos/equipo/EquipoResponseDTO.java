package com.clubdeportivo.dtos.equipo;

import java.time.LocalDate;

public record EquipoResponseDTO(
    Long id, 
    String nombre, 
    Boolean activo, 
    LocalDate fechCreacion,
    Long grupoId, 
    String grupoNombre,
    Long capitanId, 
    String capitanNombre
) {}
