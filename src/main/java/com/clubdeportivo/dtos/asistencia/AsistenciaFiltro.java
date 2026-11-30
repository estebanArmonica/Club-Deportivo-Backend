package com.clubdeportivo.dtos.asistencia;

import java.time.LocalDate;

public record AsistenciaFiltro(
    Long claseId, 
    Long grupoId, 
    Long pagoId, 
    Long alumnoId,
    Boolean asistio, 
    LocalDate fecha, 
    LocalDate desde, 
    LocalDate hasta
) {}
