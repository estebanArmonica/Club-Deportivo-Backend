package com.clubdeportivo.dtos.coordinacionclase;

import com.clubdeportivo.enums.coordinacion.TipoCoordinacion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CoordinacionCreateDTO(
    @NotNull Long grupoId,
    Long alumnoId,
    
    @NotBlank(message = "El tipo de coordinación es obligatorio")
    TipoCoordinacion tipo,
    
    @NotBlank(message = "El asunto es obligatorio")
    @Size(max = 120, message = "El asunto no puede superar los 120 caracteres")
    String asunto,
    
    @NotBlank(message = "El mensaje es obligatorio")
    @Size(max = 4000)
    String mensaje
) {}
