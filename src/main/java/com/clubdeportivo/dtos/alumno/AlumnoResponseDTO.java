package com.clubdeportivo.dtos.alumno;

import java.time.LocalDate;
import java.util.Set;

public record AlumnoResponseDTO(
    Long id,
    String nombre,
    String apellido,
    String rut,
    LocalDate fechNacimiento,
    LocalDate fechInscripcion,
    String saludObservaciones,
    Boolean activo,
    Long idUsuario,
    Set<Long> apoderadosIds
) {}
