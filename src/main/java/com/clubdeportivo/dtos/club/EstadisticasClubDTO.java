package com.clubdeportivo.dtos.club;

import java.util.List;

import com.clubdeportivo.dtos.common.ConteoMesDTO;

public record EstadisticasClubDTO(
    Long total, Long activos, Long inactivos,
    List<ConteoMesDTO> porMesCreacion
) {}
