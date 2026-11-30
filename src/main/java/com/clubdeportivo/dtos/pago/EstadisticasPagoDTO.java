package com.clubdeportivo.dtos.pago;

import java.util.List;

import com.clubdeportivo.dtos.common.ConteoDTO;
import com.clubdeportivo.dtos.common.ConteoMesDTO;

public record EstadisticasPagoDTO(
    Long total, Long pendientes, Long pagados, Long cancelados, Long reembolsados,
    List<ConteoDTO> porEstado,
    List<ConteoDTO> porMetodoPago,
    List<ConteoMesDTO> porMes,
    List<ConteoDTO> montoPorEstado,        // "total" = suma de montos
    List<ConteoDTO> montoPorMetodoPago,
    Integer montoMaximo, Integer montoMinimo
) {}