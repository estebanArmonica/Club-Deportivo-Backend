package com.clubdeportivo.dtos.asistencia;

import jakarta.validation.constraints.NotNull;

public record AsistenciaPatchDTO(@NotNull Boolean asistio) {}
