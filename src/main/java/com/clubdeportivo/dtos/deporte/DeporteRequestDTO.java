package com.clubdeportivo.dtos.deporte;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DeporteRequestDTO(
    @NotBlank @Size(max = 50) String nombre,
    @NotBlank @Size(max = 100) String descripcion,
    Boolean activo
) {}
