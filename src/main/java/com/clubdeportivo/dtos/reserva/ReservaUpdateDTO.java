package com.clubdeportivo.dtos.reserva;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;

public record ReservaUpdateDTO(
    @NotNull Long equipoId,
    @NotNull Long canchaId,
    @NotNull LocalDate fechReserva,
    @NotNull LocalTime horaReserva,
    @NotNull LocalTime horaFin,
    String observaciones
) {}
