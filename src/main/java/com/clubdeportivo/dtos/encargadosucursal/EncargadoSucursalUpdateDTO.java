package com.clubdeportivo.dtos.encargadosucursal;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record EncargadoSucursalUpdateDTO(
    @NotBlank 
    @Pattern(regexp = "(?i)diurno|nocturno|completo",
    message = "Turno no válido. Debe ser: diurno, nocturno o completo") 
    String turno,
    
    LocalDate fechAsignacion,                         // opcional: se conserva
    Boolean activo
) {}
