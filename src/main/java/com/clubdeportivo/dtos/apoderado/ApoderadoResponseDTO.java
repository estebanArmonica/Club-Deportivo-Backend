package com.clubdeportivo.dtos.apoderado;

import java.util.Set;

public record ApoderadoResponseDTO(
    Long id, String nombre, String apellido, String rut,
    String parentesco, String contacto,
    Long idUsuario, Set<Long> alumnosIds
) {}
