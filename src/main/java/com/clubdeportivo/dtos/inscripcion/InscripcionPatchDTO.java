package com.clubdeportivo.dtos.inscripcion;

import jakarta.validation.constraints.NotBlank;

public record InscripcionPatchDTO(@NotBlank String estado) {}
