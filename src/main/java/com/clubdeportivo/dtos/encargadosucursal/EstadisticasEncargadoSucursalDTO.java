package com.clubdeportivo.dtos.encargadosucursal;

import java.util.List;

import com.clubdeportivo.dtos.common.ConteoDTO;
import com.clubdeportivo.dtos.common.ConteoMesDTO;

public record EstadisticasEncargadoSucursalDTO(
    Long total, Long activos, Long inactivos,
    List<ConteoDTO> porTurno,
    List<ConteoDTO> activasPorTurno,
    List<ConteoDTO> porSucursal,
    List<ConteoDTO> activasPorSucursal,
    List<ConteoDTO> porUsuario,
    List<ConteoMesDTO> porMes
) {}
