package com.clubdeportivo.dtos.clase;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

public record ClaseFiltro(
    Long grupoId, Long categoriaId, Long sucursalId, Long clubId,
    String estado, Boolean activo,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
) {
    
}
