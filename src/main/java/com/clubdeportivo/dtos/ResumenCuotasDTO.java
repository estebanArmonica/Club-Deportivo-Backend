package com.clubdeportivo.dtos;

import java.util.List;

import com.clubdeportivo.dtos.alumno.CuotaAlumnoDTO;
import com.clubdeportivo.dtos.inscripcion.InscripcionCobroDTO;
import com.clubdeportivo.dtos.matricula.MatriculaCobroDTO;

public record ResumenCuotasDTO(
    String periodo, 
    List<CuotaAlumnoDTO> detalle,
    List<InscripcionCobroDTO> inscripciones, 
    List<MatriculaCobroDTO> matriculas,
    int totalBruto, 
    int totalDescuento, 
    int totalAPagar, 
    int totalPagado, 
    int totalPendiente
) {}
