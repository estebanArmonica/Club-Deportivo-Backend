package com.clubdeportivo.dtos.clase;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;

public record ClaseRequestDTO(
    @NotNull(message = "La fecha es obligatoria") LocalDate fechClase,
    @NotNull(message = "La hora de inicio es obligatoria") LocalTime horaInicio,
    @NotNull(message = "La hora de fin es obligatoria") LocalTime horaFin,
    Boolean activo,                                  // opcional: por defecto true / se conserva
    @NotNull(message = "El grupo es obligatorio") Long grupoId
) {
    
}
