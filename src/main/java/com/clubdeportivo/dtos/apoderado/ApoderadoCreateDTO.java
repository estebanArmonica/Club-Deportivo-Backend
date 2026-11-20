package com.clubdeportivo.dtos.apoderado;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ApoderadoCreateDTO(
    @NotBlank @Size(max = 50) String nombre,
    @NotBlank @Size(max = 50) String apellido,
    @NotBlank @Size(max = 12) String rut,
    @NotBlank @Size(max = 30) String parentesco,
    @NotBlank @Size(max = 20) String contacto,
    @NotNull(message = "El usuario es obligatorio") Long idUsuario
) {}
