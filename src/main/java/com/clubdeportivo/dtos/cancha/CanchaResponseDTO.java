package com.clubdeportivo.dtos.cancha;

public record CanchaResponseDTO(
    Long id, 
    String nombre, 
    String tipo, 
    int capacidad, 
    Boolean disponible, 
    Long sucursalId
) {}
