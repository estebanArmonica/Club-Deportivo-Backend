package com.clubdeportivo.dtos.sucursal;

import java.util.List;

import com.clubdeportivo.dtos.common.ConteoDTO;

public record EstadisticasSucursalDTO(
    Long total, Long activas, Long inactivas,
    List<ConteoDTO> porClub,
    List<ConteoDTO> activasPorClub
) {}