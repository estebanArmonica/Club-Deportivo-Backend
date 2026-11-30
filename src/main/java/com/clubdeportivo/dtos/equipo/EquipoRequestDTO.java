package com.clubdeportivo.dtos.equipo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EquipoRequestDTO(
    @NotBlank @Size(max = 50) String nombre,
    @NotNull(message = "El grupo es obligatorio") Long grupoId,
    @NotNull(message = "El capitán es obligatorio") Long capitanId,
    Boolean activo
) {}
