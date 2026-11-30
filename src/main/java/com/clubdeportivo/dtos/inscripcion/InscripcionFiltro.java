package com.clubdeportivo.dtos.inscripcion;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

public record InscripcionFiltro(
    Long alumnoId, String alumnoRut, Long grupoId, Long categoriaId, Long sucursalId,
    Long apoderadoId, String estado, String metodoPago,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inscritoDesde,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inscritoHasta
) {}
