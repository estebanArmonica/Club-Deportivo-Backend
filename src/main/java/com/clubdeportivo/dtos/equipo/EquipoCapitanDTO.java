package com.clubdeportivo.dtos.equipo;

import jakarta.validation.constraints.NotNull;

public record EquipoCapitanDTO(@NotNull(message = "El capitán es obligatorio") Long capitanId) {}
