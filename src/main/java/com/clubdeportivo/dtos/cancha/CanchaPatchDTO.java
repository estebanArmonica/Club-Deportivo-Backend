package com.clubdeportivo.dtos.cancha;

import jakarta.validation.constraints.NotNull;

public record CanchaPatchDTO(
    @NotNull Boolean disponible
) {}
