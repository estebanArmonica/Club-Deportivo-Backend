package com.clubdeportivo.dtos.cancha;

public record CanchaFiltro(
    Long sucursalId, 
    String tipo, 
    Boolean disponible, 
    String nombre,
    Integer capacidadMin, 
    Integer capacidadMax
) {}
