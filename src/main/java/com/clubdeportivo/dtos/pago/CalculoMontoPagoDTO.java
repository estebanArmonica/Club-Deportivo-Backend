package com.clubdeportivo.dtos.pago;

public record CalculoMontoPagoDTO(
    Long inscripcionId,
    Long apoderadoId,
    int precioPorClase,
    int cantidadClases,
    int montoBase,
    int cantidadCargasActivas,
    boolean comparteDeporte,
    int porcentajeDescuento,
    int montoFinal,
    String detalleRegla
) {}
