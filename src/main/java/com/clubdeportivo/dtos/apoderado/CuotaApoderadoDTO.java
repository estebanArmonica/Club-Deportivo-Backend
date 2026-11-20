package com.clubdeportivo.dtos.apoderado;

public record CuotaApoderadoDTO(
    Long idAlumno,
    String nombreAlumno,
    String rutAlumno,
    String nombreGrupo,
    String estadoCuota,
    Integer montoCuota
) {}
