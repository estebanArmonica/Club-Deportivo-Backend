package com.clubdeportivo.dtos.reserva;

import java.util.List;

import com.clubdeportivo.dtos.common.ConteoDTO;
import com.clubdeportivo.dtos.common.ConteoMesDTO;

public record EstadisticasReservaDTO(
    Long total,
    List<ConteoDTO> porEstado,
    List<ConteoDTO> porCancha,
    List<ConteoDTO> porEquipo,
    List<ConteoMesDTO> porMes
) {}