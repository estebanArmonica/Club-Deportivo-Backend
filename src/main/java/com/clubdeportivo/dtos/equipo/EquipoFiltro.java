package com.clubdeportivo.dtos.equipo;

public record EquipoFiltro(
    Long grupoId, 
    Long categoriaId, 
    Long sucursalId, 
    Long capitanId,
    Boolean activo, 
    String nombre
) {}
