package com.clubdeportivo.dtos.pago;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.clubdeportivo.enums.pago.TipoPago;

public record PagoFiltro(
    Long inscripcionId, Long alumnoId, String estado, String metodoPago,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
    Integer montoMin, Integer montoMax,
    TipoPago tipo
) {}
