package com.clubdeportivo.dtos.asistencia;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;

public record AsistenciaUpdateDTO(
    @NotNull Boolean asistio,
    LocalTime horaLlegada,
    String observaciones,
    @NotNull LocalDate fechRegistro
) {}
