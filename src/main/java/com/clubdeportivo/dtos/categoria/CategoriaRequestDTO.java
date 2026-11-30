package com.clubdeportivo.dtos.categoria;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CategoriaRequestDTO(
    @NotBlank @Size(max = 50) String nombre,
    @NotNull @PositiveOrZero Integer edadMinima,
    @NotNull @PositiveOrZero Integer edadMaxima,
    Boolean activo,                              // opcional: por defecto true / se conserva
    @NotNull(message = "El deporte es obligatorio") Long deporteId
){}