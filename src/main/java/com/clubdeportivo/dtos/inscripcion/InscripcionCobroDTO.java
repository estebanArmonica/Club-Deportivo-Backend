package com.clubdeportivo.dtos.inscripcion;

import com.clubdeportivo.enums.pago.PlazoPago;

public record InscripcionCobroDTO(
    Long inscripcionId, 
    String alumnoNombre, 
    PlazoPago plazo, 
    boolean requierePago,
    Integer monto, 
    String estado
) {}
