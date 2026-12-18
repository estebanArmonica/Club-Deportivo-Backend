package com.clubdeportivo.dtos.inscripcion;

import java.time.LocalDate;

import com.clubdeportivo.enums.pago.PlazoPago;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record InscripcionCreateDTO(
    @NotNull(message = "El alumno es obligatorio") Long alumnoId,
    @NotNull(message = "El grupo es obligatorio") Long grupoId,
    @NotNull(message = "La fecha de inicio es obligatoria") LocalDate fechInicio,
    @NotNull(message = "La fecha de fin es obligatoria") LocalDate fechFin,
    @NotBlank @Size(max = 30) String metodoPago,
    @NotNull PlazoPago plazo,
    Boolean requierePago,                   // solo lo respeta ADMIN
    @PositiveOrZero Integer montoInscripcion
) {}
