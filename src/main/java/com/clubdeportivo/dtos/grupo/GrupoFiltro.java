package com.clubdeportivo.dtos.grupo;

import java.math.BigDecimal;
import java.time.LocalTime;

import org.springframework.format.annotation.DateTimeFormat;

public record GrupoFiltro(
    Long sucursalId, Long categoriaId, Boolean activo, String nombre,
    BigDecimal precioMin, BigDecimal precioMax,
    Integer capacidadMin, Integer capacidadMax,
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaDesde,
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaHasta
) {}
