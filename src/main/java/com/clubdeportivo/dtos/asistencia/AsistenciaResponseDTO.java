package com.clubdeportivo.dtos.asistencia;

import java.time.LocalDate;
import java.time.LocalTime;

public record AsistenciaResponseDTO(
    Long id, 
    Boolean asistio, 
    LocalTime horaLlegada, 
    String observaciones,
    LocalDate fechRegistro, 
    Long claseId, 
    Long pagoId
) {}
