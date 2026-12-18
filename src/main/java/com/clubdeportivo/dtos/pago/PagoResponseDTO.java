package com.clubdeportivo.dtos.pago;

import java.time.LocalDate;

import com.clubdeportivo.enums.pago.TipoPago;

public record PagoResponseDTO(
    Long id, 
    int monto, 
    LocalDate fechPago, 
    String metodoPago,
    String estado, 
    String observaciones, 
    Long inscripcionId,
    LocalDate periodoDesde,
    LocalDate periodoHasta,
    TipoPago tipo
) {}
