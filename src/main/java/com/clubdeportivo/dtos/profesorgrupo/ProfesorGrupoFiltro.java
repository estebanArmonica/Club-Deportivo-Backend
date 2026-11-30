package com.clubdeportivo.dtos.profesorgrupo;

public record ProfesorGrupoFiltro(
    Long profesorId, 
    Long grupoId, 
    Long categoriaId, 
    Long sucursalId, 
    Long clubId, 
    Boolean activo
) {}
