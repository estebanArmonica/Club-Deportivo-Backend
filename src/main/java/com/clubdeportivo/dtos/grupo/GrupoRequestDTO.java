package com.clubdeportivo.dtos.grupo;

import java.math.BigDecimal;
import java.time.LocalTime;

import com.clubdeportivo.enums.pago.ModalidadCobro;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record GrupoRequestDTO(
    @NotBlank 
    @Size(max = 50) 
    String nombre,
    
    @NotBlank
    @Size(max = 60) 
    String diasSemana,
    
    @NotNull(message = "La hora de inicio es obligatoria") 
    LocalTime horaInicio,
    
    @NotNull(message = "La hora de fin es obligatoria") 
    LocalTime horaFin,
    
    @NotNull 
    @Positive 
    Integer capacidadMax,
    
    @NotNull 
    @DecimalMin(value = "0.01", message = "El precio debe ser mayor a 0")
    @Digits(integer = 8, fraction = 2) 
    BigDecimal precioPorClase,
    
    Boolean activo,
    
    @NotNull(message = "La categoría es obligatoria") 
    Long categoriaId,
    
    @NotNull(message = "La sucursal es obligatoria") 
    Long sucursalId,

    ModalidadCobro modalidadCobro,

    @Positive Integer montoMensual
) {
    
}
