package com.clubdeportivo.dtos.inscripcion;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record InscripcionUpdateDTO(
    @NotNull LocalDate fechInicio,
    @NotNull LocalDate fechFin,
    @NotBlank @Size(max = 30) String metodoPago,
    Boolean requierePago,
    Integer montoInscripcion
) {}
