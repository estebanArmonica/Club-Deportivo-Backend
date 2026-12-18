package com.clubdeportivo.dtos.club;

import java.time.LocalDate;

public record ClubResponseDTO(
    Long id, 
    String nombre, 
    String rut, 
    String telefono,
    String email, 
    String direccion, 
    Boolean activo, 
    LocalDate fechCreacion
) {}
