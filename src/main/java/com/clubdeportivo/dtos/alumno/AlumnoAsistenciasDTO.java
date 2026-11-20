package com.clubdeportivo.dtos.alumno;

public record AlumnoAsistenciasDTO(
    Long alumnoId, 
    String nombreCompleto, 
    Long totalAsistencias
) {}
