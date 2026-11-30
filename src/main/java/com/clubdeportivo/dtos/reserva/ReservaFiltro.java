package com.clubdeportivo.dtos.reserva;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

public record ReservaFiltro(
    Long equipoId, Long canchaId, Long sucursalId, Long clubId, String estado,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
) {}
