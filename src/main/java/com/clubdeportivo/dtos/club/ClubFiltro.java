package com.clubdeportivo.dtos.club;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

public record ClubFiltro(
    Boolean activo, String nombre, String direccion, String cuit, String email,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate creadoDesde,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate creadoHasta
) {}
