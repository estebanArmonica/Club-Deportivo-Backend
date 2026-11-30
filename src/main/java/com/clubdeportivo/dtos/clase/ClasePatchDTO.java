package com.clubdeportivo.dtos.clase;

import jakarta.validation.constraints.NotBlank;

public record ClasePatchDTO(@NotBlank String estado) {
    
}
