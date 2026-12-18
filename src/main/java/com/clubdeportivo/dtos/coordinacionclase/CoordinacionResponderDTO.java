package com.clubdeportivo.dtos.coordinacionclase;

import com.clubdeportivo.enums.coordinacion.EstadoCoordinacion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CoordinacionResponderDTO(
    @NotBlank
    @Size(max = 4000)
    String respuestaEncargado,
    
    @NotBlank(message = "El estado es obligatorio")
    EstadoCoordinacion estado
) {}
