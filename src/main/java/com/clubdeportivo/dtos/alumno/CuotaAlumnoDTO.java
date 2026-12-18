package com.clubdeportivo.dtos.alumno;

import com.clubdeportivo.enums.pago.ModalidadCobro;

public record CuotaAlumnoDTO(
    Long alumnoId, 
    String alumnoNombre, 
    Long inscripcionId, 
    String deporte, 
    String grupo,
    ModalidadCobro modalidad, 
    int clasesDelMes, 
    int precioPorClase, 
    int bruto, 
    int descuento, 
    int total,
    int pagado, 
    int enRevision, 
    int pendiente
) {}
