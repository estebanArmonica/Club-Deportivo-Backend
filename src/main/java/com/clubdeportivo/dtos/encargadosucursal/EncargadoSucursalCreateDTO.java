package com.clubdeportivo.dtos.encargadosucursal;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record EncargadoSucursalCreateDTO(
    @NotNull(message = "La sucursal es obligatoria") 
    Long sucursalId,
    
    @NotNull(message = "El usuario es obligatorio") 
    Long usuarioId,
    
    @NotBlank 
    @Pattern(regexp = "(?i)diurno|nocturno|completo", 
    message = "Turno no válido. Debe ser: diurno, nocturno o completo"
    ) 
    String turno,
    
    LocalDate fechAsignacion
) {}
