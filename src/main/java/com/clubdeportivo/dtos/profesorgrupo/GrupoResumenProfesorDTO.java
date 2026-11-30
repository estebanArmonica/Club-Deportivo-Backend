package com.clubdeportivo.dtos.profesorgrupo;

public record GrupoResumenProfesorDTO(
    Long idGrupo, 
    String nombreGrupo, 
    String horaInicio, 
    String horaFin,
    String diasSemana, 
    long alumnosInscritos, 
    int capacidadMaxima
) {}
