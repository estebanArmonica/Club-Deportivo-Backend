package com.clubdeportivo.dtos.grupo;

import java.util.List;

import com.clubdeportivo.dtos.common.ConteoDTO;

public record EstadisticasGrupoDTO(
    Long total, Long activos, Long inactivos,
    List<ConteoDTO> porCategoria,
    List<ConteoDTO> activosPorCategoria,
    List<ConteoDTO> porSucursal,
    List<ConteoDTO> activosPorSucursal,
    Double precioPromedio,
    Long capacidadTotal
) {}
