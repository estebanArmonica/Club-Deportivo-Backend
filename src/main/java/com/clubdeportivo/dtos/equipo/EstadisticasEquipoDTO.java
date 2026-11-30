package com.clubdeportivo.dtos.equipo;

import java.util.List;

import com.clubdeportivo.dtos.common.ConteoDTO;

public record EstadisticasEquipoDTO(
    Long total, Long activos, Long inactivos,
    List<ConteoDTO> porGrupo,
    List<ConteoDTO> activosPorGrupo,
    List<ConteoDTO> porCapitan,
    List<ConteoDTO> porCategoria,
    List<ConteoDTO> porSucursal
) {}
