package com.clubdeportivo.dtos.asistencia;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;

public record AsistenciaCreateDTO(
    @NotNull(message = "La clase es obligatoria") 
    Long claseId,
    
    @NotNull(message = "El pago es obligatorio") 
    Long pagoId,
    
    @NotNull(message = "Debe indicar si asistió") 
    Boolean asistio,
    
    LocalTime horaLlegada,
    String observaciones,
    LocalDate fechRegistro
) {}
