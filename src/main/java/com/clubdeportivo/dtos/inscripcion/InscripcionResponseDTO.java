package com.clubdeportivo.dtos.inscripcion;

import java.time.LocalDate;

public record InscripcionResponseDTO(
    Long id, 
    LocalDate fechInscripcion, 
    LocalDate fechInicio, 
    LocalDate fechFin,
    String estado,
    String metodoPago,
    Long alumnoId, 
    String alumnoRut,
    Long grupoId, 
    String grupoNombre
) {}
