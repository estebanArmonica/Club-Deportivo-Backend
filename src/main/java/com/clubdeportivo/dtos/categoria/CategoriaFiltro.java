package com.clubdeportivo.dtos.categoria;

public record CategoriaFiltro(
    Long deporteId, Boolean activo, String nombre, Integer edad
) {
    
}
