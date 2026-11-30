package com.clubdeportivo.dtos.deporte;

public record DeporteResponseDTO(
    Long id, 
    String nombre, 
    String descripcion, 
    Boolean activo
) {}
