package com.clubdeportivo.dtos.encargadosucursal;

public record EncargadoSucursalFiltro(
    Long sucursalId, 
    Long usuarioId, 
    Long clubId, 
    String turno, 
    Boolean activo
) {}
