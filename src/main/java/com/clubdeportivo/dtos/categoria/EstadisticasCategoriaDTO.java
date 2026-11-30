package com.clubdeportivo.dtos.categoria;

import java.util.List;

import com.clubdeportivo.dtos.common.ConteoDTO;

public record EstadisticasCategoriaDTO(
    Long total, Long activas, Long inactivas,
    List<ConteoDTO> porDeporte,
    List<ConteoDTO> activasPorDeporte
) {}
