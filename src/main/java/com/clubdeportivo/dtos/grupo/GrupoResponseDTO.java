package com.clubdeportivo.dtos.grupo;

import java.math.BigDecimal;
import java.time.LocalTime;

public record GrupoResponseDTO(
    Long id, 
    String nombre, 
    String diasSemana, 
    LocalTime horaInicio, 
    LocalTime horaFin,
    int capacidadMax, 
    BigDecimal precioPorClase, 
    Boolean activo,
    Long categoriaId, 
    String categoriaNombre,
    Long sucursalId, 
    String sucursalNombre
) {
    
}
