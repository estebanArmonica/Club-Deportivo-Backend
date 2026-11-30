package com.clubdeportivo.dtos.cancha;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CanchaRequestDTO(
    @NotBlank @Size(max = 50) String nombre,
    @NotBlank @Size(max = 20) String tipo,
    @NotNull @Positive Integer capacidad,
    Boolean disponible, // por defecto queda con true
    @NotNull(message = "La sucursal es obligatoria") Long sucursalId
) {}
