package com.clubdeportivo.dtos.reserva;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;

public record ReservaCreateDTO(
    @NotNull(message = "El equipo es obligatorio") Long equipoId,
    @NotNull(message = "La cancha es obligatoria") Long canchaId,
    @NotNull(message = "La fecha es obligatoria") LocalDate fechReserva,
    @NotNull(message = "La hora de inicio es obligatoria") LocalTime horaReserva,
    @NotNull(message = "La hora de fin es obligatoria") LocalTime horaFin,
    String observaciones
) {}
