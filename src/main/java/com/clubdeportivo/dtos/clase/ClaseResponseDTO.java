package com.clubdeportivo.dtos.clase;

import java.time.LocalDate;
import java.time.LocalTime;

public record ClaseResponseDTO(
    Long id, 
    LocalDate fechClase, 
    LocalTime horaInicio, 
    LocalTime horaFin,
    String estado, 
    Boolean activo, 
    Long grupoId
) {
    
}
