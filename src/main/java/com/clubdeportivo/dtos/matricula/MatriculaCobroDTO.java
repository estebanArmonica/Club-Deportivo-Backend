package com.clubdeportivo.dtos.matricula;

import java.time.LocalDate;

public record MatriculaCobroDTO(
    Long inscripcionId, 
    String alumnoNombre, 
    LocalDate vigenteHasta,
    String estado,                                  // SIN_MATRICULA | EN_REVISION | VIGENTE | POR_VENCER | VENCIDA
    Integer montoSemestral, 
    Integer montoAnual
) {}
