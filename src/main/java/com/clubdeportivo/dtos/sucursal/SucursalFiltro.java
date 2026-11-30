package com.clubdeportivo.dtos.sucursal;

public record SucursalFiltro(
    Long clubId, 
    Boolean activo, 
    String nombre, 
    String direccion, 
    String telefono
) {}
