package com.clubdeportivo.dtos.clase;

import java.util.List;

import com.clubdeportivo.dtos.common.ConteoDTO;
import com.clubdeportivo.dtos.common.ConteoMesDTO;

public record EstadisticasClaseDTO(
    Long total, Long activas, Long inactivas,
    List<ConteoDTO> porEstado,
    List<ConteoDTO> porGrupo,
    List<ConteoDTO> activasPorGrupo,
    List<ConteoDTO> porCategoria,
    List<ConteoDTO> porSucursal,
    List<ConteoMesDTO> porMes,
    List<ConteoDTO> porDiaSemana
) {}
