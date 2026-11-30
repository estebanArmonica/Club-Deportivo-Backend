package com.clubdeportivo.dtos.pago;

import java.time.LocalDate;

public record PagoResponseDTO(
    Long id, 
    int monto, 
    LocalDate fechPago, 
    String metodoPago,
    String estado, 
    String observaciones, 
    Long inscripcionId
) {}
