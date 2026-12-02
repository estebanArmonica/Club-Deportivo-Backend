package com.clubdeportivo.dtos.alumno;

import java.time.LocalDate;
import java.util.Set;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;

public record AlumnoRequestDTO(
    @NotBlank (message = "El RUT es obligatorio")
    String rut,
    
    @Past (message = "La fecha de nacimiento debe ser pasada")
    LocalDate fechNacimiento,
    String saludObservaciones,
    Boolean activo,
    LocalDate fechInscripcion,
    
    @NotEmpty (message = "Debe indicar al menos un apoderado")
    Set<Long> apoderadosIds,

    @NotNull(message = "El ID de usuario es obligatorio")
    Long idUsuario
){};
