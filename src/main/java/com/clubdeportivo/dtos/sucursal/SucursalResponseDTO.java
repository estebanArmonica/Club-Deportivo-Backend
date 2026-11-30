package com.clubdeportivo.dtos.sucursal;

public record SucursalResponseDTO(
    Long id, 
    String nombre, 
    String direccion, 
    String telefono, 
    Boolean activo,
    Long clubId, 
    String clubNombre
) {}
