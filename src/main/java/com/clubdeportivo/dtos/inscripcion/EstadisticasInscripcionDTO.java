package com.clubdeportivo.dtos.inscripcion;

import java.util.List;

import com.clubdeportivo.dtos.common.ConteoDTO;
import com.clubdeportivo.dtos.common.ConteoMesDTO;

public record EstadisticasInscripcionDTO(
    Long total, Long activas, Long inactivas, Long suspendidas, Long finalizadas,
    List<ConteoDTO> porEstado,
    List<ConteoDTO> porMetodoPago,
    List<ConteoMesDTO> porMes,
    List<ConteoDTO> porAlumno,
    List<ConteoDTO> porGrupo,
    List<ConteoDTO> activasPorGrupo,
    List<ConteoDTO> porCategoria,
    List<ConteoDTO> porSucursal
) {}
