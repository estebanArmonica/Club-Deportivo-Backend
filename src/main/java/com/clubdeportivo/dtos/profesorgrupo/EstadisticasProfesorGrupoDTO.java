package com.clubdeportivo.dtos.profesorgrupo;

import java.util.List;

import com.clubdeportivo.dtos.common.ConteoDTO;
import com.clubdeportivo.dtos.common.ConteoMesDTO;

public record EstadisticasProfesorGrupoDTO(
    Long total, Long activos, Long inactivos,
    List<ConteoDTO> porGrupo,
    List<ConteoDTO> activasPorGrupo,
    List<ConteoDTO> porProfesor,
    List<ConteoDTO> activasPorProfesor,
    List<ConteoDTO> porCategoria,
    List<ConteoDTO> porSucursal,
    List<ConteoMesDTO> porMes
) {}