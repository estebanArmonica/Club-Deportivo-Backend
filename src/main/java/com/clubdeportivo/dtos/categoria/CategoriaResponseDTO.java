package com.clubdeportivo.dtos.categoria;

public record CategoriaResponseDTO(
    Long id, 
    String nombre, 
    int edadMinima, 
    int edadMaxima, 
    Boolean activo, 
    Long deporteId
) {}
