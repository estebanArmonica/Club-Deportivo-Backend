package com.clubdeportivo.dtos.profesorgrupo;

import java.time.LocalDate;

public record ProfesorGrupoResponseDTO(
    Long profesorId, 
    String profesorNombre,
    Long grupoId, 
    String grupoNombre,
    LocalDate fechCreacion, 
    Boolean activo
) {}
