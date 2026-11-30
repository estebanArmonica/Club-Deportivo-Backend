package com.clubdeportivo.dtos.asistencia;

import java.util.List;

import com.clubdeportivo.dtos.common.ConteoMesDTO;

public record EstadisticasAsistenciaDTO( 
    Long total, Long presentes, Long ausentes,
    List<ConteoAsistenciaDTO> porClase,
    List<ConteoAsistenciaDTO> porGrupo,
    List<ConteoMesDTO> porMes,
    List<PorcentajeAsistenciaDTO> porcentajePorClase,
    List<PorcentajeAsistenciaDTO> porcentajePorGrupo
){}
