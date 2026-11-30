package com.clubdeportivo.dtos.sucursal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SucursalRequestDTO(
    @NotBlank @Size(max = 100) String nombre,
    @NotBlank @Size(max = 200) String direccion,
    @NotBlank @Size(max = 20) @Pattern (regexp = "^[0-9\\-\\s+]+$",
            message = "El teléfono solo puede contener números, guiones, espacios y +") String telefono,
    Boolean activo,                                  // opcional: por defecto true / se conserva
    @NotNull (message = "El club es obligatorio") Long clubId
) {}
